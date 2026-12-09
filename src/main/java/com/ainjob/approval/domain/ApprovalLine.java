package com.ainjob.approval.domain;

import com.ainjob.approval.domain.code.StepResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 결재선의 한 단계 (문서별 step_order 는 유일)
 */
@Entity
@Table(name = "approval_line")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApprovalLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "document_id", nullable = false)
    private Long documentId;

    @Column(name = "step_order", nullable = false)
    private Short stepOrder;

    @Column(name = "approver_id", nullable = false)
    private Long approverId;

    @Column(nullable = false)
    private StepResult result;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    /** 결재선 생성 시 모든 단계는 대기 상태 */
    public static ApprovalLine of(Long documentId, short stepOrder, Long approverId) {
        ApprovalLine line = new ApprovalLine();
        line.documentId = documentId;
        line.stepOrder = stepOrder;
        line.approverId = approverId;
        line.result = StepResult.PENDING;
        return line;
    }
}
