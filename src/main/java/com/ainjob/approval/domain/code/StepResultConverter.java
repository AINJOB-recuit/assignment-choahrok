package com.ainjob.approval.domain.code;

import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class StepResultConverter extends AbstractCodeConverter<StepResult> {

    public StepResultConverter() {
        super(StepResult.class);
    }
}
