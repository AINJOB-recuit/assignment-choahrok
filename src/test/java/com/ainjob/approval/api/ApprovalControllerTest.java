package com.ainjob.approval.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ainjob.approval.TestcontainersConfiguration;
import com.ainjob.approval.domain.ApprovalDocument;
import com.ainjob.approval.domain.ApprovalLine;
import com.ainjob.approval.domain.Employee;
import com.ainjob.approval.repository.ApprovalDocumentRepository;
import com.ainjob.approval.repository.ApprovalLineRepository;
import com.ainjob.approval.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApprovalControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired EmployeeRepository employeeRepository;
    @Autowired ApprovalDocumentRepository documentRepository;
    @Autowired ApprovalLineRepository lineRepository;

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

    private ResultActions patchStatus(Object id, String body) throws Exception {
        return mockMvc.perform(patch("/approvals/{id}/status", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String body(String action, Long actorId, long version) {
        return """
                {"action": "%s", "actorId": %d, "version": %d, "comment": "확인"}
                """.formatted(action, actorId, version);
    }

    @Test
    void 승인하면_200_과_다음_상태를_돌려준다() throws Exception {
        patchStatus(documentId, body("APPROVE", leaderId, 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(documentId))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.currentStep").value(2))
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void 보류_상태에서_승인하면_409_INVALID_TRANSITION() throws Exception {
        patchStatus(documentId, body("HOLD", leaderId, 0)).andExpect(status().isOk());

        patchStatus(documentId, body("APPROVE", leaderId, 1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"))
                .andExpect(jsonPath("$.message").value("보류 상태에서는 승인 요청을 처리할 수 없음"));
    }

    @Test
    void 지난_version_으로_요청하면_409_VERSION_CONFLICT() throws Exception {
        patchStatus(documentId, body("HOLD", leaderId, 0)).andExpect(status().isOk());

        patchStatus(documentId, body("WITHDRAW", drafterId, 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
    }

    @Test
    void 현재_단계_결재자가_아니면_403() throws Exception {
        patchStatus(documentId, body("APPROVE", managerId, 0))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void 없는_문서면_404() throws Exception {
        patchStatus(-1L, body("APPROVE", leaderId, 0))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    void 필수값이_없으면_400() throws Exception {
        patchStatus(documentId, """
                {"actorId": %d, "version": 0}
                """.formatted(leaderId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void 알_수_없는_action_이면_400() throws Exception {
        patchStatus(documentId, body("DELETE", leaderId, 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
