package com.moit.server.common.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 기획서 10장 에러 코드. 응답 형식은 {code, message, data}. */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    VALIDATION_FAILED(400, "요청 형식이 올바르지 않아요"),
    WRONG_ANSWER(400, "답이 맞지 않아요"),
    UNAUTHORIZED(401, "로그인이 필요해요"),
    LOGIN_FAILED(401, "아이디 또는 비밀번호가 맞지 않아요"),
    FORBIDDEN(403, "볼 수 없는 캡슐이에요"),
    NOT_FOUND(404, "찾을 수 없어요"),
    DUPLICATE_LOGIN_ID(409, "이미 사용 중인 아이디예요"),
    TOO_FAR(422, "캡슐에 더 가까이 가야 열 수 있어요"),
    LOCKED_OUT(423, "잠시 후 다시 시도해 주세요"),
    NOT_YET(423, "아직 열 수 있는 시간이 아니에요"),
    INTERNAL_ERROR(500, "서버에 문제가 생겼어요");

    private final int status;
    private final String message;

    /** 응답 JSON의 code 값. LOGIN_FAILED는 기획서대로 UNAUTHORIZED로 내보낸다. */
    public String code() {
        return this == LOGIN_FAILED ? UNAUTHORIZED.name() : name();
    }
}
