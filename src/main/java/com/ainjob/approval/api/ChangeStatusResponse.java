package com.ainjob.approval.api;

import com.ainjob.approval.domain.code.DocumentStatus;
import com.ainjob.approval.service.ChangeStatusResult;

/**
 * @param version 다음 요청에 그대로 보낼 version
 */
public record ChangeStatusResponse(Long documentId, DocumentStatus status, short currentStep, long version) {

    public static ChangeStatusResponse from(ChangeStatusResult result) {
        return new ChangeStatusResponse(result.documentId(), result.status(), result.currentStep(), result.version());
    }
}
