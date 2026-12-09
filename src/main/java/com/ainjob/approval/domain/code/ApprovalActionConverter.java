package com.ainjob.approval.domain.code;

import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class ApprovalActionConverter extends AbstractCodeConverter<ApprovalAction> {

    public ApprovalActionConverter() {
        super(ApprovalAction.class);
    }
}
