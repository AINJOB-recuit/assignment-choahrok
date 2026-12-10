package com.ainjob.approval.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ainjob.approval.TestcontainersConfiguration;
import com.ainjob.approval.domain.ApprovalDocument;
import com.ainjob.approval.domain.Employee;
import com.ainjob.approval.domain.code.DocumentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class ApprovalDocumentRepositoryTest {

    @Autowired
    EmployeeRepository employeeRepository;

    @Autowired
    ApprovalDocumentRepository documentRepository;

    Long documentId;

    @BeforeEach
    void setUp() {
        Employee drafter = employeeRepository.save(Employee.of("기안자"));
        documentId = documentRepository.save(ApprovalDocument.submit("휴가 신청", drafter.getId())).getId();
    }

    @Test
    void 본_version_과_같으면_상태를_바꾸고_version_을_올린다() {
        int updated = documentRepository.updateStatusIfVersionMatches(
                documentId, 0L, DocumentStatus.ON_HOLD.getCode(), (short) 1);

        assertThat(updated).isEqualTo(1);
        ApprovalDocument document = documentRepository.findDocument(documentId).orElseThrow();
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.ON_HOLD);
        assertThat(document.getVersion()).isEqualTo(1L);
    }

    @Test
    void 오래된_version_이면_아무것도_바꾸지_않는다() {
        documentRepository.updateStatusIfVersionMatches(documentId, 0L, DocumentStatus.ON_HOLD.getCode(), (short) 1);

        // 같은 version 0 을 본 두 번째 요청
        int updated = documentRepository.updateStatusIfVersionMatches(
                documentId, 0L, DocumentStatus.WITHDRAWN.getCode(), (short) 1);

        assertThat(updated).isZero();
        ApprovalDocument document = documentRepository.findDocument(documentId).orElseThrow();
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.ON_HOLD);
        assertThat(document.getVersion()).isEqualTo(1L);
    }

    @Test
    void 없는_문서는_빈_값을_돌려준다() {
        assertThat(documentRepository.findDocument(-1L)).isEmpty();
    }
}
