package com.ainjob.approval.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.ainjob.approval.TestcontainersConfiguration;
import com.ainjob.approval.domain.code.ApprovalAction;
import com.ainjob.approval.domain.code.DocumentStatus;
import com.ainjob.approval.domain.code.StepResult;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/**
 * ddl-auto: none 이라 기동 시 매핑 오류가 드러나지 않으므로
 * schema.sql 테이블에 저장 후 다시 읽어 컬럼·코드 변환을 확인
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class EntityMappingTest {

    @PersistenceContext
    EntityManager em;

    @Test
    void 엔티티_4개를_저장하고_다시_읽는다() {
        Employee drafter = Employee.of("기안자");
        Employee approver = Employee.of("결재자");
        em.persist(drafter);
        em.persist(approver);

        ApprovalDocument document = ApprovalDocument.submit("휴가 신청", drafter.getId());
        em.persist(document);

        ApprovalLine line = ApprovalLine.of(document.getId(), (short) 1, approver.getId());
        em.persist(line);

        ApprovalHistory history = ApprovalHistory.of(document.getId(), (short) 1, drafter.getId(),
                ApprovalAction.SUBMIT, null, DocumentStatus.IN_PROGRESS, null);
        em.persist(history);

        em.flush();
        em.clear();

        ApprovalDocument foundDocument = em.find(ApprovalDocument.class, document.getId());
        assertThat(foundDocument.getStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
        assertThat(foundDocument.getCurrentStep()).isEqualTo((short) 1);
        assertThat(foundDocument.getVersion()).isZero();
        assertThat(foundDocument.getCreatedAt()).isNotNull();

        ApprovalLine foundLine = em.find(ApprovalLine.class, line.getId());
        assertThat(foundLine.getResult()).isEqualTo(StepResult.PENDING);
        assertThat(foundLine.getProcessedAt()).isNull();

        ApprovalHistory foundHistory = em.find(ApprovalHistory.class, history.getId());
        assertThat(foundHistory.getAction()).isEqualTo(ApprovalAction.SUBMIT);
        assertThat(foundHistory.getFromStatus()).isNull();
        assertThat(foundHistory.getToStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
    }
}
