package com.banking.models.services;

import com.banking.exceptions.BusinessException;
import com.banking.models.constant.KycStatus;
import com.banking.models.dto.TransferRequest;
import com.banking.models.entities.Customer;
import com.banking.models.repositories.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class TransferService {

    // Quy ước tạm: 1 USD = 25.000 VND (dùng để quy đổi khi kiểm tra ngưỡng)
    private static final BigDecimal USD_TO_VND_RATE = new BigDecimal("25000");
    // Ngưỡng bắt buộc phải xác minh KYC (đơn vị: USD)
    private static final BigDecimal KYC_REQUIRED_THRESHOLD_USD = new BigDecimal("1000");

    private final CustomerRepository customerRepository;

    public String transferInternational(TransferRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND.value(),
                        "Không tìm thấy khách hàng với id: " + request.getCustomerId()));

        BigDecimal amountInUsd = convertToUsd(request.getAmount(), request.getCurrency());

        // Logic bắt buộc: chỉ cho phép chuyển > $1000 khi KYC đã VERIFIED
        if (amountInUsd.compareTo(KYC_REQUIRED_THRESHOLD_USD) > 0
                && customer.getKycStatus() != KycStatus.VERIFIED) {
            throw new BusinessException(HttpStatus.FORBIDDEN.value(),
                    "Giao dịch bị từ chối do tài khoản chưa hoàn tất xác minh danh tính eKYC");
        }

        // Dưới hoặc bằng ngưỡng, hoặc đã VERIFIED -> cho qua bình thường
        return String.format(
                "Lệnh chuyển khoản quốc tế cho khách hàng '%s' với số tiền %s %s (~ %s USD) đã được khởi tạo thành công.",
                customer.getFullName(), request.getAmount(), request.getCurrency(), amountInUsd);
    }

    private BigDecimal convertToUsd(BigDecimal amount, String currency) {
        if (currency == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST.value(), "currency không được để trống");
        }
        return switch (currency.toUpperCase()) {
            case "USD" -> amount;
            case "VND" -> amount.divide(USD_TO_VND_RATE, 4, RoundingMode.HALF_UP);
            default -> throw new BusinessException(HttpStatus.BAD_REQUEST.value(),
                    "Đơn vị tiền tệ không được hỗ trợ: " + currency);
        };
    }
}
