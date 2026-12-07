package com.example.sitetoday.staffing.domain.enums;

import com.example.sitetoday.common.exception.ErrorCode;

public enum StaffingErrorCode implements ErrorCode {
    LABOR_REQUEST_NOT_FOUND(Category.NOT_FOUND, "인력 요청을 찾을 수 없습니다."),
    LABOR_REQUEST_ADDRESS_REQUIRED(Category.CONFLICT, "현장 주소가 있는 인력 요청이 필요합니다."),
    JOB_POSTING_CONFLICT(Category.CONFLICT, "이미 공고가 게시된 인력 요청입니다."),
    JOB_POSTING_NOT_FOUND(Category.NOT_FOUND, "공고를 찾을 수 없습니다."),
    JOB_POSTING_APPLICATION_CLOSED(Category.CONFLICT, "지원 마감 시각이 지났습니다."),
    JOB_POSTING_PICKUP_UNAVAILABLE(Category.CONFLICT, "픽업을 제공하지 않는 공고입니다."),
    JOB_APPLICATION_CONFLICT(Category.CONFLICT, "이미 지원한 공고입니다."),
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
