package com.banking.models.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO nhận yêu cầu khởi tạo lệnh chuyển khoản quốc tế (Cross-border Transfer).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferRequest {

    @NotNull(message = "customerId không được để trống")
    private Long customerId;

    @NotNull(message = "amount không được để trống")
    @DecimalMin(value = "0.01", message = "amount phải lớn hơn 0")
    private BigDecimal amount;

    @NotNull(message = "currency không được để trống")
    private String currency; // VD: VND, USD

    // Thông tin bổ sung cho lệnh chuyển tiền quốc tế (không bắt buộc)
    private String beneficiaryAccount;
    private String beneficiaryBank;
}
