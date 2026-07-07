package com.banking.controllers;

import com.banking.advice.ApiResponse;
import com.banking.models.dto.TransferRequest;
import com.banking.models.services.TransferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    /**
     * Khởi tạo lệnh chuyển khoản quốc tế (Cross-border Transfer).
     * Yêu cầu KYC = VERIFIED nếu số tiền quy đổi > 1000 USD.
     */
    @PostMapping("/international")
    public ResponseEntity<ApiResponse<String>> transferInternational(@Valid @RequestBody TransferRequest request) {
        String result = transferService.transferInternational(request);
        return ResponseEntity.ok(ApiResponse.success(result, "Giao dịch chuyển khoản quốc tế thành công"));
    }
}
