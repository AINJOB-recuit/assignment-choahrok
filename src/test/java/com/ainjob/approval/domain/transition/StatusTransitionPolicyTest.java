package com.ainjob.approval.domain.transition;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ainjob.approval.domain.code.ApprovalAction;
import com.ainjob.approval.domain.code.DocumentStatus;
import com.ainjob.approval.domain.code.StepResult;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StatusTransitionPolicyTest {

    private static final short STEP = 2;

    @ParameterizedTest(name = "{0} + {1} → {2}")
    @CsvSource(nullValues = "NULL", value = {
            "IN_PROGRESS, REJECT,   REJECTED,    REJECTED",
            "IN_PROGRESS, HOLD,     ON_HOLD,     ON_HOLD",
            "IN_PROGRESS, WITHDRAW, WITHDRAWN,   NULL",
            "ON_HOLD,     RESUME,   IN_PROGRESS, PENDING",
            "ON_HOLD,     WITHDRAW, WITHDRAWN,   NULL",
    })
    void 가능한_전이는_단계를_유지한다(DocumentStatus current, ApprovalAction action,
                                DocumentStatus expectedStatus, StepResult expectedLineResult) {
        Transition transition = StatusTransitionPolicy.decide(current, action, STEP, false);

        assertThat(transition.nextStatus()).isEqualTo(expectedStatus);
        assertThat(transition.nextStep()).isEqualTo(STEP);
        assertThat(transition.lineResult()).isEqualTo(expectedLineResult);
    }

    @Test
    void 중간_단계_승인은_진행_상태로_다음_단계에_넘어간다() {
        Transition transition = StatusTransitionPolicy.decide(DocumentStatus.IN_PROGRESS, ApprovalAction.APPROVE, STEP, false);

        assertThat(transition.nextStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
        assertThat(transition.nextStep()).isEqualTo((short) (STEP + 1));
        assertThat(transition.lineResult()).isEqualTo(StepResult.APPROVED);
    }

    @Test
    void 마지막_단계_승인은_승인완료가_된다() {
        Transition transition = StatusTransitionPolicy.decide(DocumentStatus.IN_PROGRESS, ApprovalAction.APPROVE, STEP, true);

        assertThat(transition.nextStatus()).isEqualTo(DocumentStatus.APPROVED);
        assertThat(transition.nextStep()).isEqualTo(STEP);
        assertThat(transition.lineResult()).isEqualTo(StepResult.APPROVED);
    }

    @Test
    void 허용_목록_외의_모든_조합은_불가능하다() {
        Set<String> allowed = Set.of(
                "IN_PROGRESS:APPROVE", "IN_PROGRESS:REJECT", "IN_PROGRESS:HOLD", "IN_PROGRESS:WITHDRAW",
                "ON_HOLD:RESUME", "ON_HOLD:WITHDRAW");
        int rejected = 0;

        for (DocumentStatus current : DocumentStatus.values()) {
            for (ApprovalAction action : ApprovalAction.values()) {
                if (allowed.contains(current + ":" + action)) {
                    continue;
                }
                assertThatThrownBy(() -> StatusTransitionPolicy.decide(current, action, STEP, false))
                        .isInstanceOf(InvalidStatusTransitionException.class);
                rejected++;
            }
        }
        assertThat(rejected).isEqualTo(24);  // 상태 5 × 요청 6 - 허용 6
    }

    @Test
    void 종료_상태는_회수도_불가능하다() {
        for (DocumentStatus current : DocumentStatus.values()) {
            if (current.isTerminal()) {
                assertThat(StatusTransitionPolicy.isAllowed(current, ApprovalAction.WITHDRAW)).isFalse();
            }
        }
    }

    @Test
    void 예외_메시지에_현재_상태와_요청이_담긴다() {
        assertThatThrownBy(() -> StatusTransitionPolicy.decide(DocumentStatus.ON_HOLD, ApprovalAction.APPROVE, STEP, false))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessage("보류 상태에서는 승인 요청을 처리할 수 없음");
    }
}
