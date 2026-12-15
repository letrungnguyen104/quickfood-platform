# Luồng nghiệp vụ backend QuickFood

## Module đang có

| Module | Cổng local | Điểm vào và dữ liệu sở hữu |
| --- | --- | --- |
| `api-gateway` | 8099 | Route công khai trong `api-gateway/src/main/resources/application.yml` |
| `auth-service` | 8081 | `/api/auth`, tài khoản, vai trò, JWT, OTP và refresh token |
| `user-service` | 8082 | `/api/users`, hồ sơ và địa chỉ theo email |
| `restaurant-service` | 8083 | `/api/restaurants`, nhà hàng, tag và trạng thái |
| `menu-service` | 8084 | `/api/menus`, danh mục theo nhà hàng và món theo danh mục |
| `media-service` | 8085 | `/api/media/upload`, tải ảnh lên Cloudinary |
| `order-service` | 8086 | `/api/orders`, đơn hàng và các dòng món. Gateway chuyển nguyên đường dẫn này. |

## Tài khoản và hồ sơ

- `AuthController` → `AuthService` đăng ký tài khoản local với `ROLE_CUSTOMER`, mã hóa mật khẩu và gửi OTP qua `OtpService`. `verify-otp` cập nhật cờ xác minh. `forgot-password` gửi OTP và `reset-password` dùng OTP để đặt mật khẩu mới. Khi sửa điều kiện đăng nhập, đọc trực tiếp `AuthService.login`; luồng xác minh và điều kiện đăng nhập là hai phần cần đối chiếu riêng.
- Đăng nhập local hoặc Google trả `AuthResponse` với `token`, `refreshToken` và `user`. Refresh kiểm tra token trong Redis, thu hồi token cũ và trả cặp token mới. Khi đổi mô hình vai trò, đối chiếu `Role`, `JwtTokenProvider`, cấu hình Spring Security và dữ liệu phiên frontend. Enum hiện có `ROLE_CUSTOMER`, `ROLE_VENDOR`, `ROLE_ADMIN`.
- `UserProfileController` → `UserProfileService` quản lý hồ sơ và địa chỉ theo email. `POST /api/users/ensure` trả hồ sơ đã có hoặc chèn nếu thiếu qua `UserProfileRepository.insertProfileIfAbsent` với `ON CONFLICT (email) DO NOTHING`, sau đó đọc lại. Giữ ngữ nghĩa gọi lặp và bảo toàn hồ sơ đã có. `POST /api/users` là luồng tạo mới có kiểm tra trùng riêng.

## Nhà hàng, menu và ảnh

- `RestaurantController` → `RestaurantService` → `RestaurantMapper` tạo hồ sơ nhà hàng với trạng thái `PENDING`, xử lý tag nếu có và hỗ trợ tra theo `ownerEmail`. Trang admin thực hiện hai request độc lập để đặt `ACTIVE` ở Restaurant và đổi vai trò chủ quán qua `PUT /api/auth/upgrade-vendor/{email}`. Khi thay luồng này, xét trạng thái trung gian và khả năng gọi lại từng bước.
- `MenuController` dùng `CategoryService` và `MenuItemService` để quản lý danh mục và món. Menu theo nhà hàng lấy qua `GET /api/menus/restaurant/{restaurantId}`. Giữ endpoint `GET /api/menus/items/{id}` tương thích với `MenuServiceClient` trong Order khi sửa response món.
- `MediaController` nhận multipart `file` và `folder`; `MediaService` tải ảnh lên Cloudinary và trả URL trong `ApiResponse<String>`. Nhà hàng và món ăn dùng URL này khi ghi dữ liệu. Khi đổi upload, kiểm tra cả bước lưu thực thể sau upload.

## Tạo đơn hàng

1. `OrderController.createOrder` nhận `POST /api/orders` với `OrderRequest`. DTO yêu cầu thông tin khách, `restaurantId`, địa chỉ, điện thoại và danh sách món có `menuItemId`, `quantity`. `notes` là tùy chọn.
2. `OrderService` đặt trạng thái `PENDING` và gọi `MenuServiceClient` để lấy từng món. Service kiểm tra `available` và chụp tên cùng giá món vào `OrderItem`.
3. Service nhân giá với số lượng bằng `BigDecimal`, cộng phí giao hàng hiện tại `1.50`, lưu đơn và map sang `OrderResponse` trong cùng transaction dữ liệu của Order.

DTO kiểm tra email, ID và số lượng dương, danh sách món và từng phần tử. Order trả `409 ORDER_ITEM_UNAVAILABLE` khi món hết và `422 ORDER_ITEM_NOT_FOUND` khi Menu không còn món. Đối chiếu quan hệ món–nhà hàng nếu sửa quy tắc giỏ hoặc tạo đơn.

Kiểm tra `POST /api/orders` qua Gateway và dùng `X-Trace-Id` để đối chiếu lỗi Gateway, Order và Menu.
