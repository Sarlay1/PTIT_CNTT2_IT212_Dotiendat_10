package com.banking.models.constant;

/**
 * Trạng thái xác minh danh tính (KYC) của khách hàng.
 * UNVERIFIED: Chưa xác minh
 * PENDING: Đang chờ xác minh (đã nộp hồ sơ nhưng chưa được duyệt)
 * VERIFIED: Đã xác minh thành công (eKYC hoàn tất)
 */
public enum KycStatus {
    UNVERIFIED, PENDING, VERIFIED
}
