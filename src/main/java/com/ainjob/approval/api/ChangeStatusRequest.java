package com.ainjob.approval.api;

import com.ainjob.approval.domain.code.ApprovalAction;
import com.ainjob.approval.service.ChangeStatusCommand;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * @param actorId 처리자. 인증은 과제 범위 밖이므로 요청으로 받음
 * @param version 요청자가 조회한 문서 version
 */
public record ChangeStatusRequest(
        @NotNull ApprovalAction action,
        @NotNull Long actorId,
        @NotNull @PositiveOrZero Long version,
        @Size(max = 500) String comment) {

    public ChangeStatusCommand toCommand() {
        return new ChangeStatusCommand(action, actorId, version, comment);
    }
}
