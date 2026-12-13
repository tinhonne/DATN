# GoalGuard Backend Java

Backend Spring Boot, Java 17 và Maven cho GoalGuard. API vẫn dùng tiền tố `/api` để Admin và Client gọi các đường dẫn hiện có. Bản Java dùng MySQL và phục vụ tệp media từ thư mục Node.js cũ cùng thư mục upload mới.

## Chạy với MySQL

Dùng một cơ sở dữ liệu thử nghiệm có schema từ `Database/goalguard.sql` hoặc bản sao database hiện tại. Nếu dùng dump, chạy thêm `database/01-notification-role.sql` trong database đó để bổ sung cột `notifications.role`. Script kiểm tra cột trước khi thay đổi.

Mở PowerShell tại `GoalGuard-Backend-Java` rồi thiết lập biến môi trường với giá trị của môi trường thử nghiệm.

```powershell
$env:GOALGUARD_DB_URL = 'jdbc:mysql://localhost:3306/goalguard'
$env:GOALGUARD_DB_USER = 'goalguard'
$env:GOALGUARD_DB_PASSWORD = '<mật khẩu MySQL>'
$env:GOALGUARD_JWT_SECRET = '<khóa JWT>'
$env:PORT = '8080'
mvn spring-boot:run
```

Đặt `REACT_APP_API_URL=http://localhost:8080/api` cho cả Admin và Client rồi khởi động lại frontend. Đặt `GOALGUARD_ALLOWED_ORIGINS` thành danh sách origin của hai frontend, cách nhau bằng dấu phẩy, khi triển khai ngoài localhost.

## Tích hợp

| Chức năng | Biến môi trường |
| --- | --- |
| Media | `GOALGUARD_UPLOAD_ROOT` mặc định là `./uploads`. `GOALGUARD_LEGACY_PUBLIC_ROOT` mặc định là `../GoalGuard-Backend/public`. Khi chạy từ thư mục khác, dùng đường dẫn tuyệt đối đến hai thư mục lưu trữ. |
| SMTP | `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH`, `SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE` và `GOALGUARD_MAIL_FROM`. |
| Đặt lại mật khẩu | `GOALGUARD_RESET_ADMIN_URL` và `GOALGUARD_RESET_CLIENT_URL` là địa chỉ gốc của frontend. Backend thêm đường dẫn đặt lại mật khẩu và token vào liên kết. |
| VNPay | `VNP_TMN_CODE`, `VNP_HASH_SECRET`, `VNP_URL`, `VNP_RETURN_URL`, `VNP_SERVICE_RETURN_URL` và `GOALGUARD_CLIENT_URL`. Đăng ký các đường dẫn IPN `/api/vnpay/vnpay-ipn` và `/api/service-payment/vnpay-ipn` tại VNPay. |
| PayPal | `PAYPAL_CLIENT_ID`, `PAYPAL_CLIENT_SECRET`, `PAYPAL_BASE_URL` và `GOALGUARD_CLIENT_URL`. Giá trị mặc định của API PayPal trỏ đến sandbox. |
| Gemini | `GEMINI_API_KEY`, `GEMINI_MODEL` và `GOALGUARD_CLIENT_URL`. |

## Kiểm thử và chuyển đổi

Chạy `mvn verify` để build và chạy test. GitHub Actions tạo MySQL thử nghiệm, nạp schema và chạy thêm test tích hợp. Có thể chạy các test MySQL cục bộ bằng cách đặt `GOALGUARD_INTEGRATION_DB_URL` cùng thông tin đăng nhập MySQL đã cấu hình.

Đối chiếu Admin và Client trên database thử nghiệm, sau đó chạy một luồng đặt sân và một luồng thanh toán dịch vụ trên sandbox. Kiểm tra media cũ, đăng nhập tài khoản đã tồn tại, gửi thư và chatbot bằng cấu hình thử nghiệm.

Khi chuyển lưu lượng, sao lưu MySQL và thư mục media, áp dụng SQL bổ sung và thực hiện chuyển đồng thời cả hai frontend. Dừng ghi đặt sân ở Node.js trước khi Java nhận yêu cầu đặt sân trên cùng database vì khóa chống trùng lịch nằm ở luồng Java. Giữ cấu hình kết nối Node.js cũ để có thể chuyển định tuyến lại nếu cần.
