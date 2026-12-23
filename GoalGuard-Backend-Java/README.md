# GoalGuard Backend Java

Backend Spring Boot, Java 17 và Maven cho GoalGuard. API vẫn dùng tiền tố `/api` để Admin và Client gọi các đường dẫn hiện có. Bản Java dùng MySQL và phục vụ tệp media từ thư mục Node.js cũ cùng thư mục upload mới.

## Package dùng chung

- `base.request.BasePageRequest`: giới hạn page/size, mặc định và tính offset.
- `base.response.BaseResponse<T>`: code/message/result, factory success/error; all application JSON APIs use the common envelope.
- `base.response.BasePageResponse<T>`: items/total cho danh sách phân trang.
- `projection`: query projections separated from repositories and grouped by domain (order, content, chat). Interface projections retain getter aliases; record projections represent JDBC/JPQL result rows.
- `base.entity.BaseEntity<ID>`: ID do database sinh, không có setter ID; `BaseAuditedEntity<ID>` dùng cho bảng có cặp timestamp do DB quản lý.
- Lombok được quản lý version qua Spring Boot BOM và bật annotation processor trong Maven.

MySQL AUTO_INCREMENT / IDENTITY remain in use. Sequence migration is only a future proposal in `database/SEQUENCE-MIGRATION-PLAN.md`.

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

## Upload ảnh qua Java và Firebase Storage

Client và Admin cùng gửi multipart field `file` đến `POST /api/upload/image` (cần đăng nhập). Java kiểm tra dung lượng, đuôi tệp, MIME, nội dung ảnh và gọi Firebase Storage Emulator. URL trả về được lưu vào các trường ảnh hiện có; không cần sửa database. Hỗ trợ JPG/JPEG, PNG, GIF và WebP. Backend kiểm tra hình ảnh có tối đa 25 triệu pixel; JPEG, PNG và GIF được đọc qua ImageIO (frame đầu), WebP kiểm tra cấu trúc RIFF và frame header vì Java 17 không có decoder WebP mặc định. Trình duyệt kiểm tra khả năng giải mã ảnh trước khi gửi.

Cấu hình trong `.env` cạnh `pom.xml`:

```properties
GOALGUARD_UPLOAD_TIMEOUT_MS=30000
GOALGUARD_MAX_FILE_SIZE=10MB
GOALGUARD_FIREBASE_STORAGE_ENDPOINT=http://127.0.0.1:9199
GOALGUARD_FIREBASE_STORAGE_BUCKET=demo-goalguard.appspot.com
```

`application.properties` liên kết các giá trị vào `UploadProperties`. Timeout dùng chung cho xử lý tại `UploadService` và truyền ảnh tới Firebase (sau khi Spring nhận xong multipart, giới hạn gửi file từ trình duyệt không phải timeout này). Khi Firebase quá thời gian, API trả HTTP 504 và mã `UPLOAD_TIMEOUT`. Restart backend sau khi thay đổi `.env`.

Khởi động Firebase Emulator từ thư mục gốc dự án:

```powershell
.\scripts\start-firebase-storage.ps1
```

Ảnh cục bộ được lưu trong `.firebase-local-data/storage_export` khi emulator xuất dữ liệu. Quy tắc Storage Emulator chặn ghi trực tiếp từ SDK trình duyệt; URL có token vẫn tải được. Chỉ dùng cấu hình emulator cho local (endpoint loopback); Firebase Cloud cần triển khai xác thực server riêng với service account.

## Hộp thư thông báo

Database mới dùng `Database/goalguard.sql`. Đối với database đang sử dụng, chạy lần lượt
`database/03-court-removal.sql`, `database/04-notification-center.sql` và `database/05-notification-custom-type.sql` trên đúng schema trước khi khởi động Java.
Có thể chạy lại hai script. Chỉ những lịch đã hủy do sân ngừng hoạt động có người nhận xác định mới được đưa vào hộp thư cũ.
Lịch sử gửi không xác định được người nhận vẫn được giữ cho Admin.

Cấu hình tùy chọn trong `.env`: `GOALGUARD_NOTIFICATION_POLL_MS=60000` (chu kỳ quét lịch của Java)
và `GOALGUARD_REMINDER_MINUTES=60` (khoảng thời gian trước giờ chơi). Lịch approved/final được nhắc một lần.
Chuông trên web kiểm tra số chưa đọc mỗi 30 giây khi tab hiển thị. Trang cá nhân của Client ở
`/notifications`, của Seller và Admin ở `/my-notifications`. Admin gửi thông báo tại `/notifications`.

## API response contract

All application JSON endpoints return `BaseResponse<T>`:

```json
{"code":"SUCCESS","message":"OK","result":{"id":1}}
```

The result may also be an array, number, string, or null. Errors retain the
business error code, HTTP status, message, and optional validation/details
under `result`. Notification read/read-all now return HTTP 200 with a null
result. VNPay IPN and redirect callbacks retain the provider protocol.

Client and Admin use the same Axios interceptor contract: resolve `result`
on success, reject errors (with the error envelope preserved), and reject
malformed responses. Restart the backend and both frontends together.
MySQL AUTO_INCREMENT / GenerationType.IDENTITY remain unchanged.


## Chatbot Spring AI

Chatbot duy nhất nằm ở giao diện nổi của Client. Backend dùng Spring AI 1.1.8 + Google GenAI (Java 17, Spring Boot 3.5), không huấn luyện lại mô hình.

### Khởi chạy

1. Database mới: import `Database/goalguard.sql`. Database đang dùng: chọn đúng schema trong DBeaver, chạy toàn bộ `database/06-chat-history.sql` (Alt+X). Script có thể chạy lại, không xóa dữ liệu.
2. Mở `GoalGuard-Backend-Java/.env` (cạnh pom.xml). Mẫu đầy đủ: `.env.chat.example`. Giữ các biến DB/JWT/Firebase hiện tại.
3. Đặt `GOALGUARD_AI_PROVIDER=google-genai` và nhập Gemini API key của bạn vào `GEMINI_API_KEY`. Có thể đổi model bằng `GEMINI_MODEL`. Không commit API key.
4. Reload Maven trong IntelliJ, restart Backend và refresh Client.

Nếu chưa cấu hình key, giữ `GOALGUARD_AI_PROVIDER=none` để các module khác vẫn chạy; API gửi chat trả CHAT_UNAVAILABLE. Các tham số được liên kết từ .env qua application.properties.

### Giới hạn và dữ liệu

- Timeout mỗi lần gọi Gemini: `GOALGUARD_AI_TIMEOUT_MS` (mặc định 30000); số vòng tool tối đa: `GOALGUARD_CHAT_MAX_TOOL_ROUNDS`. Mỗi lượt hội thoại có thể cần nhiều lần gọi mô hình. Spring AI chịu trách nhiệm retry, SDK không retry chồng.
- `GOALGUARD_CHAT_SEARCH_LIMIT` giới hạn kết quả mỗi tool; `GOALGUARD_CHAT_MEMORY_LIMIT` là số tin gần nhất gửi vào mô hình; `GOALGUARD_CHAT_HISTORY_LIMIT` là số tin lưu mỗi session (cả hai phải là số chẵn, memory <= history).
- `GOALGUARD_CHAT_RATE_MAX_MESSAGES` / `GOALGUARD_CHAT_RATE_WINDOW_SECONDS` giới hạn lượt gửi theo tài khoản hoặc IP khách. Rate limit hiện lưu theo instance JVM.
- `GOALGUARD_CHAT_RETENTION_DAYS` và `GOALGUARD_CHAT_CLEANUP_MS` cấu hình lưu giữ/lịch dọn lịch sử. Xóa hội thoại từ FE xóa dữ liệu của session đó, không mở khóa giới hạn gửi.
- Tool chỉ đọc các dữ liệu công khai, hoặc lịch/đơn của chính tài khoản đăng nhập. Giá là giá cơ bản, lịch trống phải kiểm tra lại khi đặt. Chưa hỗ trợ tự động đặt/hủy/thanh toán.
- RAG nhẹ: readPolicy lấy quy định hiện hành từ bảng residence_rules bằng tìm kiếm từ khóa, giới hạn đoạn trích. Không cần Vector DB. Nếu chưa có quy định trong DB, chatbot cần thông báo không tìm thấy.
- Nội dung hội thoại và dữ liệu cần thiết cho yêu cầu (sân, điều khoản hoặc thông tin đơn của chính người dùng) được gửi tới Gemini khi bật tích hợp. Không gửi mật khẩu/OTP hoặc toàn bộ bảng dữ liệu; cần thông báo chính sách riêng tư phù hợp trước khi triển khai production.

Các API chat giữ nguyên đường dẫn và BaseResponse; reply/history có thêm courts để FE hiển thị thẻ sân có ID thật. Gemini không tạo trực tiếp đường dẫn đặt sân.

### Tư vấn cá nhân hóa và tiết kiệm lượt AI

- `Gợi ý sân cho tôi`: Backend xếp hạng theo lịch đặt đã qua, giá theo giờ từ tổng tiền lịch đặt, môn/khu vực thường chơi và đánh giá của chính khách. Sân từng bị đánh giá thấp xếp sau. Khách mới được gợi ý theo đánh giá công khai và giá; không giả định sở thích.
- Với câu hỏi nhiều điều kiện, Spring AI trích xuất tiêu chí qua tool `adviseCourts`. Backend lọc bắt buộc theo yêu cầu hiện tại, xếp hạng, ước tính tiền sân theo giá cơ bản và bổ sung `recommendationReasons`/`estimatedCourtCost` cho thẻ sân. Tool trả lời trực tiếp kết quả, không cần gọi Gemini thêm một lần để diễn giải. Không tự nới ngân sách hoặc khung giờ.
- `courtResults` vẫn sử dụng JSON hiện có; lịch sử cũ không có lý do gợi ý vẫn đọc được. Không cần chạy SQL mới.
- `GOALGUARD_AI_MAX_CALLS_PER_TURN` (mặc định 3) chặn vòng lặp AI quá dài. `GOALGUARD_AI_MAX_REQUESTS_PER_MINUTE`/`GOALGUARD_AI_MAX_REQUESTS_PER_DAY` lấy hạn mức thực tế của project trong AI Studio; 0 = không đặt thêm giới hạn cục bộ. `GOALGUARD_AI_QUOTA_COOLDOWN_SECONDS` (mặc định 60) tạm ngừng gọi Gemini sau lỗi 429; `GOALGUARD_AI_QUOTA_TIMEZONE` là múi giờ reset ngân sách ngày (mặc định America/Los_Angeles). Giữ retry của Spring AI ở 1 để tránh các lần thử lại nằm ngoài thống kê.
- API thống kê chat dành cho Admin trả thêm `aiUsage` (số lần gọi model, lỗi, lượt bị chặn, token được provider báo cáo, số lượt theo phút/ngày và cooldown). Bộ đếm/cooldown hiện ở bộ nhớ JVM, reset khi khởi động lại; nếu triển khai nhiều instance cần một bộ đếm chia sẻ.
- Database chưa có sức chứa sân hoặc tọa độ địa lý: không khẳng định sân đủ cho số người hoặc gần nhất chỉ từ tên/địa chỉ. Tiền sân ước tính không phải giá chốt, không bao gồm dịch vụ hay phụ phí.
