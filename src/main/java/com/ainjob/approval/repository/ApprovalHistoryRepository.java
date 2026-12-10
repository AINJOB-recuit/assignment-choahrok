package com.ainjob.approval.repository;

import com.ainjob.approval.domain.ApprovalHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApprovalHistoryRepository extends JpaRepository<ApprovalHistory, Long> {

    /** 문서별 처리 이력 시간순 조회 (idx_history_document 사용) */
    @Query(nativeQuery = true, value = """
            SELECT *
              FROM approval_history
             WHERE document_id = :documentId
             ORDER BY created_at, id
            """)
    List<ApprovalHistory> findHistories(@Param("documentId") Long documentId);
}
