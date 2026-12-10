package com.ainjob.approval.service.exception;

/**
 * 요청자가 본 version 이후 다른 요청이 먼저 처리함 (API 에서는 409 로 응답)
 */
public class VersionConflictException extends RuntimeException {

    public VersionConflictException(Long documentId) {
        super("다른 요청이 먼저 처리되어 변경할 수 없음. 문서를 다시 조회한 뒤 요청: " + documentId);
    }
}
