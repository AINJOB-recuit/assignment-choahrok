package com.ainjob.approval.domain.transition;

import com.ainjob.approval.domain.code.DocumentStatus;
import com.ainjob.approval.domain.code.StepResult;

/**
 * 전이 결정 결과
 *
 * @param nextStatus 다음 문서 상태
 * @param nextStep   다음 결재 단계
 * @param lineResult 현재 단계 결재선에 기록할 결과 (회수는 결재선을 바꾸지 않으므로 null)
 */
public record Transition(DocumentStatus nextStatus, short nextStep, StepResult lineResult) {

    public boolean changesLine() {
        return lineResult != null;
    }
}
