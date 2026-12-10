package com.ainjob.approval.repository;

import com.ainjob.approval.domain.ApprovalLine;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApprovalLineRepository extends JpaRepository<ApprovalLine, Long> {

    @Query(nativeQuery = true, value = """
            SELECT *
              FROM approval_line
             WHERE document_id = :documentId
               AND step_order  = :step
            """)
    Optional<ApprovalLine> findLine(@Param("documentId") Long documentId, @Param("step") short step);

    /** 결재선의 마지막 단계 (승인 시 승인완료 여부 판단) */
    @Query(nativeQuery = true, value = """
            SELECT MAX(step_order)
              FROM approval_line
             WHERE document_id = :documentId
            """)
    Optional<Short> findLastStep(@Param("documentId") Long documentId);

    /** 보류해제로 대기(0)가 되면 처리 시각을 비움 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            UPDATE approval_line
               SET result       = :result,
                   processed_at = CASE WHEN :result = 0 THEN NULL ELSE now() END
             WHERE document_id = :documentId
               AND step_order  = :step
            """)
    int updateResult(@Param("documentId") Long documentId,
                     @Param("step") short step,
                     @Param("result") short result);
}
