package com.ainjob.approval.service.exception;

/**
 * 문서 없음 (API 에서는 404 로 응답)
 */
public class DocumentNotFoundException extends RuntimeException {

    public DocumentNotFoundException(Long documentId) {
        super("문서를 찾을 수 없음: " + documentId);
    }
}
