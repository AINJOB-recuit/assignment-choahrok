package com.ainjob.approval.domain.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 결재 문서 상태 (approval_document.status)
 */
@Getter
@RequiredArgsConstructor
public enum DocumentStatus implements CodeEnum {

    IN_PROGRESS((short) 1, "진행"),
    ON_HOLD((short) 2, "보류"),
    APPROVED((short) 3, "승인완료"),
    REJECTED((short) 4, "반려"),
    WITHDRAWN((short) 5, "회수");

    private final short code;
    private final String description;

    /** 승인완료·반려·회수는 더 이상 전이할 수 없는 종료 상태 */
    public boolean isTerminal() {
        return this == APPROVED || this == REJECTED || this == WITHDRAWN;
    }
}
