package com.ainjob.approval.api;

import com.ainjob.approval.service.ApprovalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/approvals")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;

    @PatchMapping("/{id}/status")
    public ChangeStatusResponse changeStatus(@PathVariable Long id,
                                             @Valid @RequestBody ChangeStatusRequest request) {
        return ChangeStatusResponse.from(approvalService.changeStatus(id, request.toCommand()));
    }
}
