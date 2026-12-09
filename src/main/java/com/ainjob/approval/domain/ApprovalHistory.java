package com.ainjob.approval.domain;

import com.ainjob.approval.domain.code.ApprovalAction;
import com.ainjob.approval.domain.code.DocumentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 처리 이력. 추가만 하고 수정하지 않음
 */
@Entity
@Table(name = "approval_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApprovalHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "document_id", nullable = false, updatable = false)
    private Long documentId;

    @Column(name = "step_order", nullable = false, updatable = false)
    private Short stepOrder;

    @Column(name = "actor_id", nullable = false, updatable = false)
    private Long actorId;

    @Column(nullable = false, updatable = false)
    private ApprovalAction action;

    /** 상신 이력은 이전 상태가 없으므로 null */
    @Column(name = "from_status", updatable = false)
    private DocumentStatus fromStatus;

    @Column(name = "to_status", nullable = false, updatable = false)
    private DocumentStatus toStatus;

    @Column(length = 500, updatable = false)
    private String comment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static ApprovalHistory of(Long documentId, short stepOrder, Long actorId, ApprovalAction action,
                                     DocumentStatus fromStatus, DocumentStatus toStatus, String comment) {
        ApprovalHistory history = new ApprovalHistory();
        history.documentId = documentId;
        history.stepOrder = stepOrder;
        history.actorId = actorId;
        history.action = action;
        history.fromStatus = fromStatus;
        history.toStatus = toStatus;
        history.comment = comment;
        return history;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
