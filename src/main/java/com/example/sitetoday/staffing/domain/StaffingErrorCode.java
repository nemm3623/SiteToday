package com.example.sitetoday.staffing.domain;

import com.example.sitetoday.common.exception.ErrorCode;

public enum StaffingErrorCode implements ErrorCode {
    OFFICE_NOT_FOUND(Category.NOT_FOUND, "사무소를 찾을 수 없습니다."),
    APPLICATION_NOT_FOUND(Category.NOT_FOUND, "신청을 찾을 수 없습니다."),
    APPLICATION_CONFLICT(Category.CONFLICT, "이미 처리되었거나 중복된 신청입니다.");

    private final Category category;
    private final String message;

    StaffingErrorCode(Category category, String message) {
        this.category = category;
        this.message = message;
    }

    public Category category() { return category; }
    public String message() { return message; }
}
