package com.ainjob.approval.domain.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 결재선 단계별 처리 결과 (approval_line.result)
 */
@Getter
@RequiredArgsConstructor
public enum StepResult implements CodeEnum {

    PENDING((short) 0, "대기"),
    APPROVED((short) 1, "승인"),
    REJECTED((short) 2, "반려"),
    ON_HOLD((short) 3, "보류");

    private final short code;
    private final String description;
}
