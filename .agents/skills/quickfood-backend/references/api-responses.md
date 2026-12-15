# Exception và response API QuickFood

Đọc đặc tả ở `docs/openapi.yaml` khi thêm hoặc sửa API. Tái sử dụng `dto/common/ApiResponse` và `dto/common/ApiProblem` của service đang sửa. Giữ `BusinessException`, `ErrorCode` và `GlobalExceptionHandler` trong package `exception` của service đó.

## Contract

- `ApiResponse<T>` dùng `success: true`, `code: "SUCCESS"`, `message`, `timestamp` và `data` khi có dữ liệu. Dùng `201` khi tạo tài nguyên và thêm `Location` nếu có URI tương ứng. Dùng `204` khi caller đã hỗ trợ contract body rỗng.
- Lỗi dùng `application/problem+json` với `type`, `title`, `status`, `detail`, `code`, `traceId` khi có ngữ cảnh truy vết và mảng `errors`. Dùng `errors: []` cho lỗi không gắn với trường. Client xử lý theo `code` và dùng `detail` để hiển thị.
- Mỗi lỗi trường là một mục `{ field, code, message }`. Giữ các vi phạm trên cùng field và đường dẫn như `items[0].quantity`. Dùng `_request` cho lỗi toàn request. Nếu JSON không đọc được, trả lỗi đọc JSON và đường dẫn Jackson xác định được, nếu có.
- `X-Trace-Id` dùng để đối chiếu lỗi. Gateway và servlet filter giữ cùng trace ID từ `traceparent` hợp lệ, và Feign của Order chuyển tiếp trace sang Menu.

## Mã lỗi và trách nhiệm

| Mã | HTTP | Khi dùng |
| --- | --- | --- |
| `SYS_400` | 400 | Request sai định dạng, binding hoặc Jakarta Validation |
| `AUTH_004`, `AUTH_005`, `AUTH_006`, `AUTH_007`, `AUTH_008` | 401 | Đăng nhập sai, chưa xác thực, access token hết hạn, token sai, refresh token hết hiệu lực. Frontend chỉ refresh cho `AUTH_006`. |
| `AUTH_010` | 403 | Danh tính đã xác thực nhưng bị từ chối quyền |
| `SYS_404`, `SYS_405`, `SYS_413`, `SYS_415` | 404, 405, 413, 415 | Lỗi framework tương ứng. Giữ header như `Allow` của `405`. |
| `ORDER_ITEM_UNAVAILABLE` | 409 | Món có trong menu nhưng hết hàng |
| `ORDER_ITEM_NOT_FOUND` | 422 | Món được gửi trong đơn đã mất khỏi menu |
| `MENU_INVALID_RESPONSE`, `MENU_UNAVAILABLE`, `MENU_TIMEOUT` | 502, 503, 504 | Order nhận phản hồi upstream lỗi, dependency không khả dụng hoặc quá hạn |
| `SYS_500` | 500 | Lỗi bất ngờ ở phía hệ thống |

- Service giữ mã của nghiệp vụ và ném `BusinessException`. Xử lý lỗi của dependency tại biên tích hợp, giữ nguyên nhân và mô tả công khai an toàn. `GlobalExceptionHandler` chọn status và header, `ValidationErrorMapper` chuyển lỗi validation thành lỗi theo trường. Spring Security và Gateway dùng cùng schema cho lỗi do chúng sinh ra. Gateway chuyển tiếp response downstream.
- Khi thêm API, cập nhật OpenAPI, rồi kiểm tra status, content type, header có ý nghĩa và JSON. Dùng `OrderApiContractTest` và `GatewayApiContractTest` làm mẫu. Nếu endpoint có DTO lồng nhau, thêm case nhiều trường sai trong cùng một request.
