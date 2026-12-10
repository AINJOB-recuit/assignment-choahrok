package com.ainjob.approval.service;

import static com.ainjob.approval.domain.code.ApprovalAction.APPROVE;
import static com.ainjob.approval.domain.code.ApprovalAction.HOLD;
import static com.ainjob.approval.domain.code.ApprovalAction.RESUME;
import static com.ainjob.approval.domain.code.ApprovalAction.WITHDRAW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ainjob.approval.TestcontainersConfiguration;
import com.ainjob.approval.domain.ApprovalDocument;
import com.ainjob.approval.domain.ApprovalHistory;
import com.ainjob.approval.domain.ApprovalLine;
import com.ainjob.approval.domain.Employee;
import com.ainjob.approval.domain.code.ApprovalAction;
import com.ainjob.approval.domain.code.DocumentStatus;
import com.ainjob.approval.domain.code.StepResult;
import com.ainjob.approval.domain.transition.InvalidStatusTransitionException;
import com.ainjob.approval.repository.ApprovalDocumentRepository;
import com.ainjob.approval.repository.ApprovalHistoryRepository;
import com.ainjob.approval.repository.ApprovalLineRepository;
import com.ainjob.approval.repository.EmployeeRepository;
import com.ainjob.approval.service.exception.ApprovalForbiddenException;
import com.ainjob.approval.service.exception.DocumentNotFoundException;
import com.ainjob.approval.service.exception.VersionConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/**
 * 결재선 2단계 문서 (기안자 → 팀장 → 부장) 기준 시나리오
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class ApprovalServiceTest {

    @Autowired ApprovalService approvalService;
    @Autowired EmployeeRepository employeeRepository;
    @Autowired ApprovalDocumentRepository documentRepository;
    @Autowired ApprovalLineRepository lineRepository;
    @Autowired ApprovalHistoryRepository historyRepository;

    Long drafterId;
    Long leaderId;
    Long managerId;
    Long outsiderId;
    Long documentId;

    @BeforeEach
    void setUp() {
        drafterId = employeeRepository.save(Employee.of("기안자")).getId();
        leaderId = employeeRepository.save(Employee.of("팀장")).getId();
        managerId = employeeRepository.save(Employee.of("부장")).getId();
        outsiderId = employeeRepository.save(Employee.of("다른 직원")).getId();
        documentId = documentRepository.save(ApprovalDocument.submit("휴가 신청", drafterId)).getId();
        lineRepository.save(ApprovalLine.of(documentId, (short) 1, leaderId));
        lineRepository.save(ApprovalLine.of(documentId, (short) 2, managerId));
    }

    private ChangeStatusResult request(ApprovalAction action, Long actorId, long version) {
        return approvalService.changeStatus(documentId, new ChangeStatusCommand(action, actorId, version, null));
    }

    private ApprovalDocument document() {
        return documentRepository.findDocument(documentId).orElseThrow();
    }

    private ApprovalLine line(int step) {
        return lineRepository.findLine(documentId, (short) step).orElseThrow();
    }

    @Test
    void 중간_단계_승인은_다음_단계로_넘어가고_이력을_남긴다() {
        ChangeStatusResult result = request(APPROVE, leaderId, 0);

        assertThat(result.status()).isEqualTo(DocumentStatus.IN_PROGRESS);
        assertThat(result.currentStep()).isEqualTo((short) 2);
        assertThat(result.version()).isEqualTo(1L);
        assertThat(document().getCurrentStep()).isEqualTo((short) 2);
        assertThat(line(1).getResult()).isEqualTo(StepResult.APPROVED);

        ApprovalHistory history = historyRepository.findHistories(documentId).get(0);
        assertThat(history.getActorId()).isEqualTo(leaderId);
        assertThat(history.getAction()).isEqualTo(APPROVE);
        assertThat(history.getStepOrder()).isEqualTo((short) 1);
        assertThat(history.getFromStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
        assertThat(history.getToStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
    }

    @Test
    void 마지막_단계_승인은_승인완료가_된다() {
        request(APPROVE, leaderId, 0);
        ChangeStatusResult result = request(APPROVE, managerId, 1);

        assertThat(result.status()).isEqualTo(DocumentStatus.APPROVED);
        assertThat(document().getStatus()).isEqualTo(DocumentStatus.APPROVED);
        assertThat(document().getVersion()).isEqualTo(2L);
        assertThat(historyRepository.findHistories(documentId)).hasSize(2);
    }

    @Test
    void 보류_후_보류해제하면_같은_단계의_진행으로_돌아간다() {
        request(HOLD, leaderId, 0);
        assertThat(document().getStatus()).isEqualTo(DocumentStatus.ON_HOLD);
        assertThat(line(1).getResult()).isEqualTo(StepResult.ON_HOLD);

        ChangeStatusResult result = request(RESUME, leaderId, 1);

        assertThat(result.status()).isEqualTo(DocumentStatus.IN_PROGRESS);
        assertThat(result.currentStep()).isEqualTo((short) 1);
        assertThat(line(1).getResult()).isEqualTo(StepResult.PENDING);
        assertThat(line(1).getProcessedAt()).isNull();
    }

    @Test
    void 기안자는_회수할_수_있고_결재선은_바뀌지_않는다() {
        ChangeStatusResult result = request(WITHDRAW, drafterId, 0);

        assertThat(result.status()).isEqualTo(DocumentStatus.WITHDRAWN);
        assertThat(line(1).getResult()).isEqualTo(StepResult.PENDING);
        assertThat(historyRepository.findHistories(documentId).get(0).getActorId()).isEqualTo(drafterId);
    }

    @Test
    void 현재_단계_결재자가_아니면_처리할_수_없다() {
        assertThatThrownBy(() -> request(APPROVE, outsiderId, 0))
                .isInstanceOf(ApprovalForbiddenException.class);
        // 다음 단계 결재자도 현재 단계는 처리할 수 없음
        assertThatThrownBy(() -> request(APPROVE, managerId, 0))
                .isInstanceOf(ApprovalForbiddenException.class);

        assertThat(document().getStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
        assertThat(document().getVersion()).isZero();
        assertThat(historyRepository.findHistories(documentId)).isEmpty();
    }

    @Test
    void 기안자가_아니면_회수할_수_없다() {
        assertThatThrownBy(() -> request(WITHDRAW, leaderId, 0))
                .isInstanceOf(ApprovalForbiddenException.class);
    }

    @Test
    void 이미_지난_version_으로_요청하면_충돌이다() {
        request(HOLD, leaderId, 0);

        // version 0 을 보고 있던 기안자의 회수
        assertThatThrownBy(() -> request(WITHDRAW, drafterId, 0))
                .isInstanceOf(VersionConflictException.class);
        assertThat(document().getStatus()).isEqualTo(DocumentStatus.ON_HOLD);
    }

    @Test
    void 종료된_문서는_어떤_요청도_처리할_수_없다() {
        request(WITHDRAW, drafterId, 0);

        assertThatThrownBy(() -> request(APPROVE, leaderId, 1))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessage("회수 상태에서는 승인 요청을 처리할 수 없음");
    }

    @Test
    void 없는_문서는_찾을_수_없다() {
        assertThatThrownBy(() -> approvalService.changeStatus(-1L,
                new ChangeStatusCommand(APPROVE, leaderId, 0, null)))
                .isInstanceOf(DocumentNotFoundException.class);
    }
}
