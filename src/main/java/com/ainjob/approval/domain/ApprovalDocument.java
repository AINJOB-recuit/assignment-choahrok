package com.ainjob.approval.domain;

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
 * 결재 문서. 상태·단계·버전 변경은 엔티티 수정(dirty checking)이 아니라
 * version 조건부 native UPDATE 로만 수행하기 위해 변경 메서드를 두지 않음
 */
@Entity
@Table(name = "approval_document")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApprovalDocument {

    private static final short FIRST_STEP = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "drafter_id", nullable = false)
    private Long drafterId;

    @Column(nullable = false)
    private DocumentStatus status;

    @Column(name = "current_step", nullable = false)
    private Short currentStep;

    /** @Version 아님: 버전 비교·증가는 native 조건부 UPDATE 가 담당 */
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** 상신: 진행 상태, 1단계, version 0 으로 시작 */
    public static ApprovalDocument submit(String title, Long drafterId) {
        ApprovalDocument document = new ApprovalDocument();
        document.title = title;
        document.drafterId = drafterId;
        document.status = DocumentStatus.IN_PROGRESS;
        document.currentStep = FIRST_STEP;
        document.version = 0L;
        return document;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }
}
