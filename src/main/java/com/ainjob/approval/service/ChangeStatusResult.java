package com.ainjob.approval.service;

import com.ainjob.approval.domain.code.DocumentStatus;

public record ChangeStatusResult(Long documentId, DocumentStatus status, short currentStep, long version) {
}
