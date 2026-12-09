package com.ainjob.approval.domain.transition;

import com.ainjob.approval.domain.code.ApprovalAction;
import com.ainjob.approval.domain.code.DocumentStatus;
import lombok.Getter;

/**
 * 전이 규칙상 허용되지 않는 요청 (API 에서는 409 로 응답)
 */
@Getter
public class InvalidStatusTransitionException extends RuntimeException {

    private final DocumentStatus current;
    private final ApprovalAction action;

    public InvalidStatusTransitionException(DocumentStatus current, ApprovalAction action) {
        super("%s 상태에서는 %s 요청을 처리할 수 없음".formatted(current.getDescription(), action.getDescription()));
        this.current = current;
        this.action = action;
    }
}
