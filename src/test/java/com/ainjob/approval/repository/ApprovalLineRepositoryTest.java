package com.ainjob.approval.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ainjob.approval.TestcontainersConfiguration;
import com.ainjob.approval.domain.ApprovalDocument;
import com.ainjob.approval.domain.ApprovalLine;
import com.ainjob.approval.domain.Employee;
import com.ainjob.approval.domain.code.StepResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class ApprovalLineRepositoryTest {

    @Autowired
    EmployeeRepository employeeRepository;

    @Autowired
    ApprovalDocumentRepository documentRepository;

    @Autowired
    ApprovalLineRepository lineRepository;

    Long documentId;

    @BeforeEach
    void setUp() {
        Employee drafter = employeeRepository.save(Employee.of("기안자"));
        Employee first = employeeRepository.save(Employee.of("팀장"));
        Employee second = employeeRepository.save(Employee.of("부장"));
        documentId = documentRepository.save(ApprovalDocument.submit("휴가 신청", drafter.getId())).getId();
        lineRepository.save(ApprovalLine.of(documentId, (short) 1, first.getId()));
        lineRepository.save(ApprovalLine.of(documentId, (short) 2, second.getId()));
    }

    @Test
    void 결재선의_마지막_단계를_조회한다() {
        assertThat(lineRepository.findLastStep(documentId)).contains((short) 2);
    }

    @Test
    void 단계별_결재선을_조회한다() {
        ApprovalLine line = lineRepository.findLine(documentId, (short) 2).orElseThrow();

        assertThat(line.getStepOrder()).isEqualTo((short) 2);
        assertThat(line.getResult()).isEqualTo(StepResult.PENDING);
    }

    @Test
    void 결과를_기록하면_처리_시각이_남는다() {
        lineRepository.updateResult(documentId, (short) 1, StepResult.ON_HOLD.getCode());

        ApprovalLine line = lineRepository.findLine(documentId, (short) 1).orElseThrow();
        assertThat(line.getResult()).isEqualTo(StepResult.ON_HOLD);
        assertThat(line.getProcessedAt()).isNotNull();
    }

    @Test
    void 대기로_되돌리면_처리_시각을_비운다() {
        lineRepository.updateResult(documentId, (short) 1, StepResult.ON_HOLD.getCode());
        lineRepository.updateResult(documentId, (short) 1, StepResult.PENDING.getCode());

        ApprovalLine line = lineRepository.findLine(documentId, (short) 1).orElseThrow();
        assertThat(line.getResult()).isEqualTo(StepResult.PENDING);
        assertThat(line.getProcessedAt()).isNull();
    }
}
