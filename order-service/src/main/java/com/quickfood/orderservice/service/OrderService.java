package com.quickfood.orderservice.service;

import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quickfood.orderservice.client.MenuServiceClient;
import com.quickfood.orderservice.dto.common.ApiResponse;
import com.quickfood.orderservice.dto.request.OrderItemRequest;
import com.quickfood.orderservice.dto.request.OrderRequest;
import com.quickfood.orderservice.dto.response.MenuItemResponse;
import com.quickfood.orderservice.dto.response.OrderResponse;
import com.quickfood.orderservice.entity.Order;
import com.quickfood.orderservice.entity.OrderItem;
import com.quickfood.orderservice.enums.OrderStatus;
import com.quickfood.orderservice.exception.BusinessException;
import com.quickfood.orderservice.exception.ErrorCode;
import com.quickfood.orderservice.mapper.OrderMapper;
import com.quickfood.orderservice.repository.OrderRepository;

import lombok.RequiredArgsConstructor;
import feign.FeignException;
import feign.RetryableException;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final MenuServiceClient menuServiceClient;

    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        Order order = orderMapper.toOrder(request);
        order.setStatus(OrderStatus.PENDING);

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.getItems()) {
            MenuItemResponse item = getMenuItem(itemRequest.getMenuItemId());
            if (!item.getAvailable()) {
                throw new BusinessException(ErrorCode.ORDER_ITEM_UNAVAILABLE);
            }
            OrderItem orderItem = orderMapper.toOrderItem(itemRequest);
            orderItem.setItemName(item.getName());
            orderItem.setPrice(item.getPrice());
            BigDecimal itemTotal = orderItem.getPrice().multiply(BigDecimal.valueOf(orderItem.getQuantity()));
            totalAmount = totalAmount.add(itemTotal);
            order.addOrderItem(orderItem);
        }

        totalAmount = totalAmount.add(new BigDecimal("1.50"));
        order.setTotalAmount(totalAmount);
        Order savedOrder = orderRepository.save(order);
        return orderMapper.tOrderResponse(savedOrder);
    }

    private MenuItemResponse getMenuItem(Long menuItemId) {
        ApiResponse<MenuItemResponse> response;
        try {
            response = menuServiceClient.getMenuItemById(menuItemId);
        } catch (FeignException.NotFound ex) {
            throw new BusinessException(ErrorCode.ORDER_ITEM_NOT_FOUND, ex);
        } catch (FeignException ex) {
            throw new BusinessException(menuFailure(ex), ex);
        }

        MenuItemResponse item = response == null ? null : response.getData();
        if (item == null || !response.isSuccess() || !menuItemId.equals(item.getId())
                || item.getName() == null || item.getPrice() == null || item.getPrice().signum() < 0
                || item.getAvailable() == null) {
            throw new BusinessException(ErrorCode.MENU_INVALID_RESPONSE);
        }
        return item;
    }

    private ErrorCode menuFailure(FeignException ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
                return ErrorCode.MENU_TIMEOUT;
            }
        }
        return switch (ex.status()) {
            case 504 -> ErrorCode.MENU_TIMEOUT;
            case 503 -> ErrorCode.MENU_UNAVAILABLE;
            default -> ex instanceof RetryableException && ex.status() < 0
                    ? ErrorCode.MENU_UNAVAILABLE : ErrorCode.MENU_INVALID_RESPONSE;
        };
    }
}
