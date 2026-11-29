package com.example.sitetoday.account.domain;

import com.example.sitetoday.common.exception.ErrorCode;

public enum AccountErrorCode implements ErrorCode {
    KAKAO_AUTH_FAILED(Category.UNAUTHENTICATED, "카카오 인증을 다시 시작해 주세요."),
    KAKAO_ACCOUNT_CONFLICT(Category.CONFLICT, "이미 연결된 계정입니다."),
    SOCIAL_AUTH_FAILED(Category.UNAUTHENTICATED, "소셜 인증을 다시 시작해 주세요."),
    SOCIAL_ACCOUNT_CONFLICT(Category.CONFLICT, "이미 연결된 계정입니다."),
    EMAIL_ALREADY_REGISTERED(Category.CONFLICT, "이미 가입된 이메일입니다."),
    OFFICE_REGISTRATION_RESTRICTED(Category.FORBIDDEN, "사무소 담당자는 공개 가입할 수 없습니다.");

    public static AccountErrorCode socialAuthFailed(String provider) {
        return "kakao".equals(provider) ? KAKAO_AUTH_FAILED : SOCIAL_AUTH_FAILED;
    }

    public static AccountErrorCode socialAccountConflict(String provider) {
        return "kakao".equals(provider) ? KAKAO_ACCOUNT_CONFLICT : SOCIAL_ACCOUNT_CONFLICT;
    }

    private final Category category;
    private final String message;

    AccountErrorCode(Category category, String message) {
        this.category = category;
        this.message = message;
    }

    @Override
    public Category category() {
        return category;
    }

    @Override
    public String message() {
        return message;
    }
}
