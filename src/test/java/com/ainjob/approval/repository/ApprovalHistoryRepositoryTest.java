package com.ainjob.approval.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ainjob.approval.TestcontainersConfiguration;
import com.ainjob.approval.domain.ApprovalDocument;
import com.ainjob.approval.domain.ApprovalHistory;
import com.ainjob.approval.domain.Employee;
import com.ainjob.approval.domain.code.ApprovalAction;
import com.ainjob.approval.domain.code.DocumentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class ApprovalHistoryRepositoryTest {

    @Autowired
    EmployeeRepository employeeRepository;

    @Autowired
    ApprovalDocumentRepository documentRepository;

    @Autowired
    ApprovalHistoryRepository historyRepository;

    @Test
    void 문서별_이력을_처리_순서대로_조회한다() {
        Employee drafter = employeeRepository.save(Employee.of("기안자"));
        Employee approver = employeeRepository.save(Employee.of("결재자"));
        Long documentId = documentRepository.save(ApprovalDocument.submit("휴가 신청", drafter.getId())).getId();

        historyRepository.save(ApprovalHistory.of(documentId, (short) 1, drafter.getId(),
                ApprovalAction.SUBMIT, null, DocumentStatus.IN_PROGRESS, null));
        historyRepository.save(ApprovalHistory.of(documentId, (short) 1, approver.getId(),
                ApprovalAction.HOLD, DocumentStatus.IN_PROGRESS, DocumentStatus.ON_HOLD, "자료 보완 필요"));

        assertThat(historyRepository.findHistories(documentId))
                .extracting(ApprovalHistory::getAction)
                .containsExactly(ApprovalAction.SUBMIT, ApprovalAction.HOLD);
    }
}
