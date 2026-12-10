package com.ainjob.approval.service.exception;

/**
 * 처리 권한 없음 (API 에서는 403 으로 응답)
 */
public class ApprovalForbiddenException extends RuntimeException {

    public ApprovalForbiddenException(String message) {
        super(message);
    }
}
