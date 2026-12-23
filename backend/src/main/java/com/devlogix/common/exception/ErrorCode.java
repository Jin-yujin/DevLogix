
package com.devlogix.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통 오류
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "잘못된 입력값입니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 데이터를 찾을 수 없습니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다."),

    // 회원 관련 오류
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 일치하지 않습니다."),
    INVALID_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "현재 비밀번호가 올바르지 않습니다."),
    PASSWORD_UNCHANGED(HttpStatus.BAD_REQUEST, "새 비밀번호는 기존 비밀번호와 달라야 합니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다."),
    EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED, "만료된 토큰입니다."),

    // 에러 기록 관련 오류
    ERROR_RECORD_NOT_FOUND(HttpStatus.NOT_FOUND, "에러 기록을 찾을 수 없습니다."),

    // 트러블슈팅 관련 오류
    TROUBLESHOOTING_NOT_FOUND(HttpStatus.NOT_FOUND, "트러블슈팅 기록을 찾을 수 없습니다."),

    // AI 관련 오류
    AI_SENSITIVE_INPUT(HttpStatus.BAD_REQUEST, "비밀번호나 API Key 등 민감정보를 제거해 주세요."),
    AI_CODE_REQUIRED(HttpStatus.BAD_REQUEST, "Before와 After 코드를 모두 입력해 주세요."),
    AI_CODE_UNCHANGED(HttpStatus.BAD_REQUEST, "Before와 After 코드가 동일해 분석할 변경 사항이 없습니다."),
    AI_CODE_NOISE(HttpStatus.BAD_REQUEST, "Before와 After에 실제 코드나 설정, 명령어의 변경 내용을 입력해 주세요."),
    AI_WHY_REQUIRED(HttpStatus.BAD_REQUEST, "AI 분석을 하려면 WHY에 변경을 선택한 이유를 구체적으로 입력해 주세요."),
    AI_ANALYSIS_STALE(HttpStatus.CONFLICT, "분석 대상이 변경되었습니다. 다시 분석하거나 분석 없이 저장해 주세요."),
    AI_ANALYSIS_FAILED(HttpStatus.BAD_GATEWAY, "AI 분석에 실패했습니다."),
    GROWTH_REPORT_CHANGED(HttpStatus.CONFLICT, "기록 또는 리포트가 변경되었습니다. 새로 조회한 뒤 다시 시도해 주세요."),
    GROWTH_REPORT_IN_PROGRESS(HttpStatus.CONFLICT, "이 주의 성장 리포트를 생성 중입니다."),
    AI_ANALYSIS_NOT_FOUND(HttpStatus.NOT_FOUND, "AI 분석 결과를 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String message;
}
