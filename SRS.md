# SRS - Tính năng Kiểm soát Chuyển khoản Quốc tế theo trạng thái KYC

## 1. Bối cảnh
Theo yêu cầu của Giám đốc Tuân thủ (Compliance), hệ thống cần siết chặt luồng
**Chuyển tiền Quốc tế (Cross-border Transfer)** nhằm tuân thủ quy định phòng
chống rửa tiền quốc tế (AML).

## 2. Thiết kế lưu trữ KYC_Status

### 2.1. Enum `KycStatus`
Gói: `com.banking.models.constant`

```java
public enum KycStatus {
    UNVERIFIED, PENDING, VERIFIED
}
```

| Giá trị      | Ý nghĩa                                            |
|--------------|-----------------------------------------------------|
| UNVERIFIED   | Khách hàng chưa xác minh danh tính                  |
| PENDING      | Đã nộp hồ sơ, đang chờ duyệt                        |
| VERIFIED     | Đã xác minh danh tính thành công (eKYC hoàn tất)     |

### 2.2. Gắn với Entity `Customer`
Thêm cột `kyc_status` (kiểu STRING, lưu qua `@Enumerated(EnumType.STRING)`),
mặc định là `UNVERIFIED` khi khách hàng mới được tạo:

```java
@Enumerated(EnumType.STRING)
@Column(name = "kyc_status", nullable = false, length = 20)
@Builder.Default
private KycStatus kycStatus = KycStatus.UNVERIFIED;
```

Lý do chọn gắn trực tiếp vào `Customer` thay vì tách bảng riêng: trạng thái
KYC là thuộc tính 1-1 của khách hàng, không có lịch sử nhiều bản ghi cần
truy vết trong phạm vi bài toán này, nên không cần thiết kế bảng con.
(Nếu cần lưu lịch sử xác minh/audit trail, có thể tách thành bảng
`kyc_verifications` quan hệ 1-N với `Customer`.)

## 3. Luồng kiểm tra điều kiện (Flowchart dạng chữ)

```
BẮT ĐẦU
  │
  ▼
[Khách hàng gửi lệnh Chuyển khoản Quốc tế]
  │   Input: customerId, amount, currency
  ▼
[Tìm Customer theo customerId]
  │
  ├── Không tồn tại ─────────────► Trả lỗi 404 "Không tìm thấy khách hàng" ─► KẾT THÚC
  │
  ▼ Tồn tại
[Quy đổi amount sang USD]
  │   (1 USD = 25.000 VND, tạm định nghĩa)
  ▼
[amount (USD) > 1000 ?]
  │
  ├── KHÔNG (≤ 1000 USD) ────────► Cho qua bình thường, tạo lệnh chuyển tiền ─► KẾT THÚC (200 OK)
  │
  ▼ CÓ (> 1000 USD)
[Kiểm tra Customer.kycStatus]
  │
  ├── kycStatus == VERIFIED ─────► Cho qua bình thường, tạo lệnh chuyển tiền ─► KẾT THÚC (200 OK)
  │
  └── kycStatus == UNVERIFIED
      hoặc PENDING ───────────────► Chặn giao dịch, ném BusinessException(403)
                                     "Giao dịch bị từ chối do tài khoản chưa
                                      hoàn tất xác minh danh tính eKYC"
                                     ─► KẾT THÚC (403 Forbidden)
```

## 4. API

### POST `/api/v1/transfers/international`

**Request body:**
```json
{
  "customerId": 1,
  "amount": 2000000,
  "currency": "VND"
}
```

**Response (thành công - 200):**
```json
{
  "data": "Lệnh chuyển khoản quốc tế cho khách hàng '...' với số tiền ... đã được khởi tạo thành công.",
  "message": "Giao dịch chuyển khoản quốc tế thành công",
  "code": 200
}
```

**Response (bị chặn do chưa KYC - 403):**
```json
{
  "data": null,
  "message": "Giao dịch bị từ chối do tài khoản chưa hoàn tất xác minh danh tính eKYC",
  "code": 403
}
```

## 5. Xử lý ngoại lệ
- Sử dụng `GlobalExceptionHandler` (đã có sẵn trong dự án) để bắt
  `BusinessException` và trả về đúng HTTP status + message theo yêu cầu,
  không để lộ stack-trace ra console/response.
- Class liên quan: `TransferService`, `TransferController`,
  `TransferRequest` (DTO), `KycStatus` (enum).

## 6. Giả định / Quy ước
- Tỷ giá quy đổi tạm thời: **1 USD = 25.000 VND** (chỉ dùng để so sánh
  ngưỡng $1.000, không phải tỷ giá giao dịch thực tế).
- Nếu `currency` là `USD`, không cần quy đổi.
- Ngưỡng $1.000 được hiểu là "chuyển trên 1.000 USD" (strictly greater than),
  giao dịch bằng đúng 1.000 USD vẫn được cho qua bình thường theo mô tả
  "chuyển dưới mức $1.000 thì vẫn cho qua bình thường" của yêu cầu gốc.
