package com.ainjob.approval.service;

import com.ainjob.approval.domain.code.ApprovalAction;

/**
 * 상태 변경 요청
 *
 * @param version 요청자가 조회했던 문서 version (동시 요청 판단 기준)
 */
public record ChangeStatusCommand(ApprovalAction action, Long actorId, long version, String comment) {
}
