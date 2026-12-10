package com.ainjob.approval.service;

import com.ainjob.approval.domain.ApprovalDocument;
import com.ainjob.approval.domain.ApprovalHistory;
import com.ainjob.approval.domain.ApprovalLine;
import com.ainjob.approval.domain.code.ApprovalAction;
import com.ainjob.approval.domain.code.DocumentStatus;
import com.ainjob.approval.domain.transition.StatusTransitionPolicy;
import com.ainjob.approval.domain.transition.Transition;
import com.ainjob.approval.repository.ApprovalDocumentRepository;
import com.ainjob.approval.repository.ApprovalHistoryRepository;
import com.ainjob.approval.repository.ApprovalLineRepository;
import com.ainjob.approval.service.exception.ApprovalForbiddenException;
import com.ainjob.approval.service.exception.DocumentNotFoundException;
import com.ainjob.approval.service.exception.VersionConflictException;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ApprovalService {

    private final ApprovalDocumentRepository documentRepository;
    private final ApprovalLineRepository lineRepository;
    private final ApprovalHistoryRepository historyRepository;

    /**
     * 조회 → 검증 → version 조건부 UPDATE → 결재선 기록 → 이력 INSERT 를 하나의 트랜잭션으로 처리
     * 동시 요청은 조건부 UPDATE 에서 먼저 커밋한 하나만 반영되고 나머지는 0건이 되어 409
     */
    @Transactional
    public ChangeStatusResult changeStatus(Long documentId, ChangeStatusCommand command) {
        ApprovalDocument document = documentRepository.findDocument(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(documentId));

        // 요청자가 본 화면이 이미 지난 상태면 판단할 필요 없이 충돌 (빠른 실패)
        if (document.getVersion() != command.version()) {
            throw new VersionConflictException(documentId);
        }

        DocumentStatus fromStatus = document.getStatus();
        short currentStep = document.getCurrentStep();
        short lastStep = lineRepository.findLastStep(documentId)
                .orElseThrow(() -> new IllegalStateException("결재선이 없는 문서: " + documentId));

        Transition transition = StatusTransitionPolicy.decide(
                fromStatus, command.action(), currentStep, currentStep == lastStep);

        ApprovalLine line = lineRepository.findLine(documentId, currentStep)
                .orElseThrow(() -> new IllegalStateException("현재 단계 결재선 없음: " + documentId));
        checkActor(command, document, line);

        // 실제 동시성 보장 지점: 다른 요청이 먼저 version 을 올렸으면 0건
        int updated = documentRepository.updateStatusIfVersionMatches(
                documentId, command.version(), transition.nextStatus().getCode(), transition.nextStep());
        if (updated == 0) {
            throw new VersionConflictException(documentId);
        }

        if (transition.changesLine()) {
            lineRepository.updateResult(documentId, currentStep, transition.lineResult().getCode());
        }

        historyRepository.save(ApprovalHistory.of(documentId, currentStep, command.actorId(),
                command.action(), fromStatus, transition.nextStatus(), command.comment()));

        return new ChangeStatusResult(documentId, transition.nextStatus(), transition.nextStep(),
                command.version() + 1);
    }

    /** 회수는 기안자, 그 외 요청은 현재 단계 결재자만 가능 */
    private void checkActor(ChangeStatusCommand command, ApprovalDocument document, ApprovalLine line) {
        if (command.action() == ApprovalAction.WITHDRAW) {
            if (!Objects.equals(command.actorId(), document.getDrafterId())) {
                throw new ApprovalForbiddenException("기안자만 회수할 수 있음");
            }
            return;
        }
        if (!Objects.equals(command.actorId(), line.getApproverId())) {
            throw new ApprovalForbiddenException("현재 단계 결재자만 처리할 수 있음");
        }
    }
}
