---
name: quickfood-backend
description: Phát triển và review backend QuickFood trong quickfood-platform. Dùng khi sửa Java/Spring Boot, Gateway, REST API, DTO, dữ liệu hoặc luồng xác thực, hồ sơ, nhà hàng, menu, tải ảnh và đặt đơn.
---

# QuickFood Backend

Các đường dẫn bên dưới tính từ gốc repo `quickfood-platform`. Xác nhận cách hệ thống đang chạy từ `pom.xml`, controller, service và `src/main/resources/application*.yml` của từng module. `README.md` và `quickfood-microservice-architecture.md` có cả thiết kế tương lai cho Kafka, Saga, thanh toán và theo dõi giao hàng. Kiểm tra mã nguồn trước khi dựa vào các phần đó.

## Kiến trúc và công nghệ

- Backend dùng Java 21 và Spring Boot 3.2.5. Mỗi service có POM và Maven Wrapper riêng. POM ở gốc repo chạy build hoặc test cho nhiều module. `api-gateway` nhận request ở cổng `8099` và giữ nguyên tiền tố `/api`.
- Các service có JPA dùng PostgreSQL. `docker-compose.yml` khởi tạo PostgreSQL và Redis cho môi trường local. Auth dùng Spring Security, JWT, Google ID token và Redis cho OTP/refresh token. Order gọi Menu đồng bộ qua OpenFeign. Media tải ảnh lên Cloudinary.
- Xem bảng module, cổng, điểm vào và các luồng liên service trong [luồng nghiệp vụ backend](references/business-flows.md) khi thay API hoặc quy tắc nghiệp vụ.

## Tổ chức các tầng

- Trong `src/main/java/com/quickfood/<module>/`, `controller/` nhận request, áp dụng Jakarta Validation cho DTO và trả `ResponseEntity<ApiResponse<T>>`. Đặt input ở `dto/request/`, output ở `dto/response/` và các kiểu envelope của service ở `dto/common/`.
- `service/` thực thi nghiệp vụ, kiểm tra điều kiện và quản lý transaction của dữ liệu do module sở hữu. Theo mẫu module với `@Transactional` cho thao tác ghi và `@Transactional(readOnly = true)` cho truy vấn phù hợp. `repository/` chịu trách nhiệm truy vấn và lưu `entity/` của module. Dùng ID của nghiệp vụ để tham chiếu qua biên service.
- Dùng mapper MapStruct trong module đã có `mapper/` để chuyển Entity và DTO. Giữ quy tắc chuyển trạng thái, tính tiền và điều phối ghi dữ liệu ở service. Đặt client HTTP liên service trong `client/`, theo mẫu `MenuServiceClient`.

## Exception và response API

- Service ném `BusinessException` với `ErrorCode` cụ thể. `GlobalExceptionHandler` của chính service chuyển exception thành HTTP status và JSON. Bắt exception tại biên tích hợp khi cần đổi lỗi dependency sang nghĩa của nghiệp vụ.
- Dùng `ApiResponse.success(...)` cho thành công và `application/problem+json` cho lỗi. `ValidationErrorMapper` của service chuyển từng vi phạm thành `field`, `code` và `message`, kể cả nhiều lỗi cùng trường và trường lồng nhau.
- Đọc [quy ước exception và response API](references/api-responses.md) khi thêm hoặc sửa endpoint, handler, tích hợp liên service hay định dạng lỗi. Kiểm tra đồng thời HTTP status, header liên quan và JSON mà frontend thực tế nhận.

## Quy chuẩn viết code và kiểm tra

- Lớp, interface, enum và tên tệp Java dùng `PascalCase`, ví dụ `OrderService`, `OrderRequest`. Package viết thường. Hàm và biến dùng `camelCase`, ví dụ `createOrder`, `restaurantId`; tên enum và hằng số dùng `UPPER_SNAKE_CASE`.
- Dùng tên theo hành động và đối tượng, như `getRestaurantByOwnerEmail`, `updateCategory`, `menuItemId`, `totalAmount`. Đặt tên DTO mới theo `Create...Request`, `Update...Request`, `...Response` khi phù hợp với nghiệp vụ. Giữ tên JSON, kiểu dữ liệu và giá trị enum mà caller đang dùng khi thay đổi cấu trúc nội bộ.
- Theo mẫu constructor injection với trường `private final` và Lombok `@RequiredArgsConstructor` tại module đã dùng. Dùng `BigDecimal` cho tiền, theo mẫu giá món và tổng tiền ở `OrderService`.
- Khi sửa API, lần theo controller, request/response DTO, service, route Gateway và `src/services/*Service.js` ở repo frontend. Với endpoint làm thay đổi dữ liệu hoặc vai trò, kiểm tra danh tính và quyền ở backend. Rà lại hành vi khi retry hoặc một request liên service thất bại giữa luồng.
- Từ gốc repo, chạy `mvn -pl <module> -am test` bằng Java 21. CI dùng `*ContractTest` với dependency giả lập. Khi đổi contract liên service, kiểm tra đường gọi qua Gateway và đường gọi trực tiếp của service.
