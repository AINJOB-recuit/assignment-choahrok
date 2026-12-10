package com.ainjob.approval.repository;

import com.ainjob.approval.domain.ApprovalDocument;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApprovalDocumentRepository extends JpaRepository<ApprovalDocument, Long> {

    @Query(nativeQuery = true, value = """
            SELECT *
              FROM approval_document
             WHERE id = :id
            """)
    Optional<ApprovalDocument> findDocument(@Param("id") Long id);

    /**
     * 요청자가 본 version 과 같을 때만 상태·단계를 바꾸고 version 을 올림
     * 반환값 0 = 그 사이 다른 요청이 먼저 변경함 (동시 요청 중 하나만 성공)
     * native UPDATE 는 영속성 컨텍스트를 거치지 않으므로 전후로 flush·clear
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            UPDATE approval_document
               SET status       = :nextStatus,
                   current_step = :nextStep,
                   version      = version + 1,
                   updated_at   = now()
             WHERE id      = :id
               AND version = :version
            """)
    int updateStatusIfVersionMatches(@Param("id") Long id,
                                     @Param("version") long version,
                                     @Param("nextStatus") short nextStatus,
                                     @Param("nextStep") short nextStep);
}
