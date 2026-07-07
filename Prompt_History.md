# Prompt History

## Project: Core Banking – Tính năng kiểm soát Chuyển khoản Quốc tế theo KYC

Tài liệu này ghi lại lịch sử các prompt đã sử dụng trong quá trình phân
tích, thiết kế và lập trình tính năng kiểm soát KYC cho luồng chuyển khoản
quốc tế trên hệ thống Core Banking bằng AI.

---

## Prompt 1 – Phân tích cấu trúc dự án

**Prompt**

Phân tích project Spring Boot Core Banking hiện có (Controller, Service,
Repository, Entity, DTO, Config) và cho biết cần bổ sung những gì để hỗ trợ
nghiệp vụ kiểm soát KYC khi chuyển khoản quốc tế.

**Kết quả**

AI khảo sát các package hiện có (`controllers`, `models.entities`,
`models.repositories`, `models.services`, `models.dto`, `advice`,
`exceptions`, `security`) và xác định: entity `Customer` chưa có trường lưu
trạng thái xác minh danh tính; chưa có DTO/Service/Controller nào phục vụ
nghiệp vụ chuyển tiền quốc tế; cơ chế `ApiResponse` và
`GlobalExceptionHandler` đã sẵn sàng để tái sử dụng cho tính năng mới.

---

## Prompt 2 – Thiết kế enum và mô hình dữ liệu KYC

**Prompt**

Thiết kế enum `KycStatus` gồm các trạng thái UNVERIFIED, PENDING, VERIFIED
và gắn vào entity `Customer` sao cho khi tạo mới khách hàng mặc định ở
trạng thái chưa xác minh.

**Kết quả**

AI tạo enum `KycStatus` trong package `com.banking.models.constant`, đồng
thời bổ sung field `kycStatus` (kiểu `@Enumerated(EnumType.STRING)`, cột
`kyc_status`, mặc định `UNVERIFIED` thông qua `@Builder.Default`) vào entity
`Customer`.

---

## Prompt 3 – Thiết kế luồng nghiệp vụ (SRS)

**Prompt**

Viết đặc tả yêu cầu (SRS) cho luồng kiểm tra điều kiện KYC khi khách hàng
thực hiện chuyển khoản quốc tế, bao gồm sơ đồ luồng dạng chữ (flowchart) mô
tả các bước kiểm tra từ lúc nhận yêu cầu đến khi chấp nhận hoặc từ chối
giao dịch.

**Kết quả**

AI soạn `SRS.md` mô tả: bối cảnh nghiệp vụ, thiết kế enum/cột `kyc_status`,
flowchart dạng chữ (tìm khách hàng → quy đổi số tiền sang USD → so sánh với
ngưỡng $1.000 → kiểm tra `kycStatus` → cho qua hoặc chặn với lỗi 403), đặc
tả API request/response mẫu và các giả định (tỷ giá quy đổi, cách hiểu
ngưỡng $1.000).

---

## Prompt 4 – Thiết kế DTO cho lệnh chuyển khoản quốc tế

**Prompt**

Tạo DTO nhận dữ liệu cho API khởi tạo lệnh chuyển khoản quốc tế, tối thiểu
gồm khách hàng thực hiện giao dịch, số tiền và loại tiền tệ, có validate
đầu vào.

**Kết quả**

AI tạo `TransferRequest` (package `models.dto`) với các trường `customerId`,
`amount`, `currency`, cùng thông tin thụ hưởng tuỳ chọn (`beneficiaryAccount`,
`beneficiaryBank`), sử dụng `@NotNull` và `@DecimalMin` từ Jakarta Validation
để đảm bảo dữ liệu đầu vào hợp lệ trước khi vào tầng Service.

---

## Prompt 5 – Lập trình logic kiểm tra KYC trong Service

**Prompt**

Viết Service xử lý lệnh chuyển khoản quốc tế: quy đổi số tiền sang USD theo
tỷ giá tạm 1 USD = 25.000 VND, sau đó áp dụng logic — nếu số tiền quy đổi
lớn hơn 1.000 USD mà khách hàng chưa có trạng thái KYC là VERIFIED thì phải
chặn giao dịch lại; ngược lại cho phép giao dịch tiếp tục.

**Kết quả**

AI tạo `TransferService` với phương thức `transferInternational`:
- Tra cứu `Customer` theo `customerId`, nếu không tồn tại thì ném lỗi 404.
- Quy đổi `amount` sang USD tuỳ theo `currency` (`VND` hoặc `USD`).
- Nếu số tiền quy đổi > 1.000 USD và `kycStatus != VERIFIED` → ném
  `BusinessException` với mã 403.
- Nếu không vi phạm điều kiện trên → trả về thông báo khởi tạo lệnh chuyển
  tiền thành công.

---

## Prompt 6 – Xử lý ngoại lệ tập trung, không lộ stack-trace

**Prompt**

Tận dụng Global Exception Handler đã có trong project để bắt lỗi khi vi
phạm điều kiện KYC, trả về đúng HTTP Status 403 kèm thông báo cụ thể, và
đảm bảo không có stack-trace bị in ra console.

**Kết quả**

AI xác nhận `GlobalExceptionHandler` (dùng `@RestControllerAdvice`) đã có
sẵn `@ExceptionHandler(BusinessException.class)` trả về đúng
`code`/`message` qua `ApiResponse`, nên không cần chỉnh sửa thêm — chỉ cần
đảm bảo `TransferService` ném đúng `BusinessException(403, "Giao dịch bị từ
chối do tài khoản chưa hoàn tất xác minh danh tính eKYC")`. Vì exception
được xử lý bằng `@ExceptionHandler` thay vì để văng ra ngoài, console không
in stack-trace rác.

---

## Prompt 7 – Xây dựng API endpoint

**Prompt**

Tạo Controller expose API POST để khởi tạo lệnh chuyển khoản quốc tế, dùng
lại định dạng phản hồi `ApiResponse` thống nhất của toàn hệ thống.

**Kết quả**

AI tạo `TransferController` với endpoint `POST
/api/v1/transfers/international`, nhận `TransferRequest` (có `@Valid`), gọi
`TransferService.transferInternational(...)` và trả về `ApiResponse<String>`
theo đúng format các API khác trong dự án (`AuthController`,
`BankAccountController`).

---

## Prompt 8 – Cấu hình bảo mật cho endpoint mới

**Prompt**

Kiểm tra `SecurityConfig` xem endpoint chuyển khoản quốc tế mới tạo có bị
chặn bởi yêu cầu xác thực JWT không, và điều chỉnh nếu cần để tiện kiểm thử
nhanh.

**Kết quả**

AI phát hiện `SecurityConfig` mặc định yêu cầu authenticate với mọi request
ngoài `/api/v1/auth/**`, nên bổ sung
`requestMatchers("/api/v1/transfers/**").permitAll()` để endpoint mới có
thể test trực tiếp bằng Postman mà không cần đăng nhập lấy JWT trước.

---

## Prompt 9 – Rà soát lại toàn bộ logic và tài liệu

**Prompt**

Rà soát lại toàn bộ enum, entity, DTO, Service, Controller, cấu hình bảo
mật và tài liệu SRS đã tạo, đảm bảo khớp với yêu cầu nghiệp vụ ban đầu:
KYC gồm 3 trạng thái, ngưỡng $1.000, thông báo lỗi 403 đúng nội dung yêu
cầu, và không có stack-trace rác trong console.

**Kết quả**

AI xác nhận: enum `KycStatus` đúng 3 giá trị yêu cầu; `Customer` có
`kycStatus` mặc định `UNVERIFIED`; `TransferService` áp dụng đúng ngưỡng
$1.000 (strictly greater than) và tỷ giá 1 USD = 25.000 VND; thông báo lỗi
403 đúng nguyên văn "Giao dịch bị từ chối do tài khoản chưa hoàn tất xác
minh danh tính eKYC"; `GlobalExceptionHandler` xử lý gọn không in
stack-trace; `SRS.md` phản ánh đúng thiết kế và luồng đã lập trình.

---

## Giả định đã áp dụng trong quá trình lập trình
- Tỷ giá quy đổi 1 USD = 25.000 VND chỉ dùng để so sánh ngưỡng, không phải
  tỷ giá giao dịch thực tế.
- Ngưỡng "$1.000" hiểu là so sánh strictly greater than (>); giao dịch bằng
  đúng $1.000 vẫn được cho qua bình thường, đúng theo mô tả gốc "chuyển
  dưới mức $1.000 thì vẫn cho qua bình thường".
- Không triển khai đầy đủ luồng số dư tài khoản/ghi sổ kế toán vì đề bài chỉ
  yêu cầu tập trung vào logic kiểm tra điều kiện KYC.
