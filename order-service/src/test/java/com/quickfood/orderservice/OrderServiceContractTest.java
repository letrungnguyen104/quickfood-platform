package com.quickfood.orderservice;

import com.quickfood.orderservice.client.MenuServiceClient;
import com.quickfood.orderservice.dto.common.ApiResponse;
import com.quickfood.orderservice.dto.request.OrderItemRequest;
import com.quickfood.orderservice.dto.request.OrderRequest;
import com.quickfood.orderservice.dto.response.MenuItemResponse;
import com.quickfood.orderservice.entity.Order;
import com.quickfood.orderservice.exception.BusinessException;
import com.quickfood.orderservice.mapper.OrderMapper;
import com.quickfood.orderservice.repository.OrderRepository;
import com.quickfood.orderservice.service.OrderService;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OrderServiceContractTest {
    private final OrderRepository repository = mock(OrderRepository.class);
    private final MenuServiceClient menu = mock(MenuServiceClient.class);
    private final OrderService service = new OrderService(repository, Mappers.getMapper(OrderMapper.class), menu);

    @Test
    void createOrder_availableItem_shouldSnapshotPriceAndSave() {
        when(menu.getMenuItemById(7L)).thenReturn(ApiResponse.success(menuItem(true)));
        when(repository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var order = service.createOrder(request());
        assertThat(order.getTotalAmount()).isEqualByComparingTo("9.90");
        assertThat(order.getOrderItems()).hasSize(1);
        verify(repository).save(any(Order.class));
    }

    @Test
    void createOrder_soldOutItem_shouldReturnConflictWithoutSave() {
        when(menu.getMenuItemById(7L)).thenReturn(ApiResponse.success(menuItem(false)));
        assertFailure("ORDER_ITEM_UNAVAILABLE", 409);
    }

    @Test
    void createOrder_menuItemGone_shouldReturnUnprocessableEntityWithoutSave() {
        when(menu.getMenuItemById(7L)).thenThrow(menuError(404));
        assertFailure("ORDER_ITEM_NOT_FOUND", 422);
    }

    @Test
    void createOrder_menuTimeout_shouldReturnGatewayTimeoutWithoutSave() {
        when(menu.getMenuItemById(7L)).thenThrow(menuError(504));
        assertFailure("MENU_TIMEOUT", 504);
    }

    @Test
    void createOrder_missingMenuResult_shouldReturnBadGatewayWithoutSave() {
        when(menu.getMenuItemById(7L)).thenReturn(ApiResponse.success((MenuItemResponse) null));
        assertFailure("MENU_INVALID_RESPONSE", 502);
    }

    private void assertFailure(String code, int status) {
        var error = catchThrowableOfType(() -> service.createOrder(request()), BusinessException.class);
        assertThat(error.getErrorCode().getCode()).isEqualTo(code);
        assertThat(error.getErrorCode().getHttpStatus().value()).isEqualTo(status);
        verifyNoInteractions(repository);
    }

    private FeignException menuError(int status) {
        var request = Request.create(Request.HttpMethod.GET, "http://menu/api/menus/items/7",
                Map.of(), new byte[0], null, null);
        return FeignException.errorStatus("getMenuItem", Response.builder()
                .request(request).status(status).reason("Menu request failed").build());
    }

    private MenuItemResponse menuItem(boolean available) {
        var item = new MenuItemResponse();
        item.setId(7L);
        item.setName("Soup");
        item.setPrice(new BigDecimal("4.20"));
        item.setAvailable(available);
        return item;
    }

    private OrderRequest request() {
        var item = new OrderItemRequest();
        item.setMenuItemId(7L);
        item.setQuantity(2);
        var request = new OrderRequest();
        request.setRestaurantId(2L);
        request.setItems(List.of(item));
        return request;
    }
}
