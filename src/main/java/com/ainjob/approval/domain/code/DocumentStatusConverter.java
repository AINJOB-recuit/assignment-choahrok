package com.ainjob.approval.domain.code;

import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class DocumentStatusConverter extends AbstractCodeConverter<DocumentStatus> {

    public DocumentStatusConverter() {
        super(DocumentStatus.class);
    }
}
