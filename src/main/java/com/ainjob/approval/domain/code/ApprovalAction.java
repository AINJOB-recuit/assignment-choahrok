package com.ainjob.approval.domain.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 처리 종류 (approval_history.action)
 */
@Getter
@RequiredArgsConstructor
public enum ApprovalAction implements CodeEnum {

    SUBMIT((short) 0, "상신"),
    APPROVE((short) 1, "승인"),
    REJECT((short) 2, "반려"),
    HOLD((short) 3, "보류"),
    RESUME((short) 4, "보류해제"),
    WITHDRAW((short) 5, "회수");

    private final short code;
    private final String description;
}
