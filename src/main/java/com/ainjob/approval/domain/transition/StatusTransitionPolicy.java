package com.ainjob.approval.domain.transition;

import static com.ainjob.approval.domain.code.ApprovalAction.APPROVE;
import static com.ainjob.approval.domain.code.ApprovalAction.HOLD;
import static com.ainjob.approval.domain.code.ApprovalAction.REJECT;
import static com.ainjob.approval.domain.code.ApprovalAction.RESUME;
import static com.ainjob.approval.domain.code.ApprovalAction.WITHDRAW;

import com.ainjob.approval.domain.code.ApprovalAction;
import com.ainjob.approval.domain.code.DocumentStatus;
import com.ainjob.approval.domain.code.StepResult;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 문서 상태 전이 규칙 (B-2 표와 1:1 대응)
 * 처리자 권한은 전이 규칙과 별개이므로 여기서 판단하지 않음
 */
public final class StatusTransitionPolicy {

    /** 상태별 허용 요청. 종료 상태(승인완료·반려·회수)는 키가 없으므로 모든 요청 불가 */
    private static final Map<DocumentStatus, Set<ApprovalAction>> ALLOWED = Map.of(
            DocumentStatus.IN_PROGRESS, EnumSet.of(APPROVE, REJECT, HOLD, WITHDRAW),
            DocumentStatus.ON_HOLD, EnumSet.of(RESUME, WITHDRAW));

    private StatusTransitionPolicy() {
    }

    public static boolean isAllowed(DocumentStatus current, ApprovalAction action) {
        return ALLOWED.getOrDefault(current, Set.of()).contains(action);
    }

    /**
     * @param lastStep 현재 단계가 결재선의 마지막 단계인지 (승인 시 승인완료 여부 판단)
     * @throws InvalidStatusTransitionException 허용되지 않는 전이
     */
    public static Transition decide(DocumentStatus current, ApprovalAction action,
                                    short currentStep, boolean lastStep) {
        if (!isAllowed(current, action)) {
            throw new InvalidStatusTransitionException(current, action);
        }
        return switch (action) {
            case APPROVE -> lastStep
                    ? new Transition(DocumentStatus.APPROVED, currentStep, StepResult.APPROVED)
                    : new Transition(DocumentStatus.IN_PROGRESS, (short) (currentStep + 1), StepResult.APPROVED);
            case REJECT -> new Transition(DocumentStatus.REJECTED, currentStep, StepResult.REJECTED);
            case HOLD -> new Transition(DocumentStatus.ON_HOLD, currentStep, StepResult.ON_HOLD);
            case RESUME -> new Transition(DocumentStatus.IN_PROGRESS, currentStep, StepResult.PENDING);
            case WITHDRAW -> new Transition(DocumentStatus.WITHDRAWN, currentStep, null);
            case SUBMIT -> throw new IllegalStateException("상신은 상태 변경 요청으로 처리하지 않음");
        };
    }
}
