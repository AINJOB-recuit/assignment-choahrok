package com.ainjob.approval.service;

import static com.ainjob.approval.domain.code.ApprovalAction.APPROVE;
import static com.ainjob.approval.domain.code.ApprovalAction.WITHDRAW;
import static org.assertj.core.api.Assertions.assertThat;

import com.ainjob.approval.TestcontainersConfiguration;
import com.ainjob.approval.domain.ApprovalDocument;
import com.ainjob.approval.domain.ApprovalLine;
import com.ainjob.approval.domain.Employee;
import com.ainjob.approval.domain.code.ApprovalAction;
import com.ainjob.approval.domain.code.DocumentStatus;
import com.ainjob.approval.repository.ApprovalDocumentRepository;
import com.ainjob.approval.repository.ApprovalHistoryRepository;
import com.ainjob.approval.repository.ApprovalLineRepository;
import com.ainjob.approval.repository.EmployeeRepository;
import com.ainjob.approval.service.exception.VersionConflictException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 각 스레드가 자기 트랜잭션을 커밋해야 실제 경합이 생기므로 @Transactional 을 붙이지 않음
 * 준비 데이터는 커밋하고 @AfterEach 에서 직접 정리
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ApprovalConcurrencyTest {

    enum Outcome { SUCCESS, CONFLICT }

    @Autowired ApprovalService approvalService;
    @Autowired EmployeeRepository employeeRepository;
    @Autowired ApprovalDocumentRepository documentRepository;
    @Autowired ApprovalLineRepository lineRepository;
    @Autowired ApprovalHistoryRepository historyRepository;
    @Autowired JdbcTemplate jdbcTemplate;

    Long drafterId;
    Long leaderId;
    Long managerId;
    Long documentId;

    @BeforeEach
    void setUp() {
        drafterId = employeeRepository.save(Employee.of("기안자")).getId();
        leaderId = employeeRepository.save(Employee.of("팀장")).getId();
        managerId = employeeRepository.save(Employee.of("부장")).getId();
        documentId = documentRepository.save(ApprovalDocument.submit("휴가 신청", drafterId)).getId();
        lineRepository.save(ApprovalLine.of(documentId, (short) 1, leaderId));
        lineRepository.save(ApprovalLine.of(documentId, (short) 2, managerId));
    }

    @AfterEach
    void tearDown() {
        jdbcTemplate.update("DELETE FROM approval_history WHERE document_id = ?", documentId);
        jdbcTemplate.update("DELETE FROM approval_line WHERE document_id = ?", documentId);
        jdbcTemplate.update("DELETE FROM approval_document WHERE id = ?", documentId);
        jdbcTemplate.update("DELETE FROM employee WHERE id IN (?, ?, ?)", drafterId, leaderId, managerId);
    }

    /**
     * 1단계 승인(진행 유지)과 회수는 각각 단독으로는 허용되는 요청이라
     * 동시성 제어가 없으면 둘 다 성공할 수 있는 조합
     */
    @RepeatedTest(5)
    void 승인과_회수가_동시에_들어오면_하나만_성공한다() throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Outcome> approve = executor.submit(() -> request(ready, start, APPROVE, leaderId));
            Future<Outcome> withdraw = executor.submit(() -> request(ready, start, WITHDRAW, drafterId));

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            Outcome approveOutcome = approve.get(10, TimeUnit.SECONDS);
            Outcome withdrawOutcome = withdraw.get(10, TimeUnit.SECONDS);
            assertThat(List.of(approveOutcome, withdrawOutcome))
                    .containsExactlyInAnyOrder(Outcome.SUCCESS, Outcome.CONFLICT);

            ApprovalDocument document = documentRepository.findDocument(documentId).orElseThrow();
            assertThat(document.getVersion()).isEqualTo(1L);
            assertThat(historyRepository.findHistories(documentId)).hasSize(1);
            assertThat(document.getStatus()).isEqualTo(
                    approveOutcome == Outcome.SUCCESS ? DocumentStatus.IN_PROGRESS : DocumentStatus.WITHDRAWN);
        } finally {
            executor.shutdownNow();
        }
    }

    /** 두 요청 모두 version 0 을 보고 보낸 요청 */
    private Outcome request(CountDownLatch ready, CountDownLatch start,
                            ApprovalAction action, Long actorId) throws InterruptedException {
        ready.countDown();
        start.await();
        try {
            approvalService.changeStatus(documentId, new ChangeStatusCommand(action, actorId, 0L, null));
            return Outcome.SUCCESS;
        } catch (VersionConflictException e) {
            return Outcome.CONFLICT;
        }
    }
}
