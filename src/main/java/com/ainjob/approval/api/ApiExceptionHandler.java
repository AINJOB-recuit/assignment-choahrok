package com.ainjob.approval.api;

import com.ainjob.approval.domain.transition.InvalidStatusTransitionException;
import com.ainjob.approval.service.exception.ApprovalForbiddenException;
import com.ainjob.approval.service.exception.DocumentNotFoundException;
import com.ainjob.approval.service.exception.VersionConflictException;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 예외 → HTTP 상태 변환. 현재 문서 상태와 맞지 않는 요청(전이 불가, version 충돌)은 409
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InvalidStatusTransitionException.class)
    ResponseEntity<ErrorResponse> invalidTransition(InvalidStatusTransitionException e) {
        return error(HttpStatus.CONFLICT, "INVALID_TRANSITION", e.getMessage());
    }

    @ExceptionHandler(VersionConflictException.class)
    ResponseEntity<ErrorResponse> versionConflict(VersionConflictException e) {
        return error(HttpStatus.CONFLICT, "VERSION_CONFLICT", e.getMessage());
    }

    @ExceptionHandler(ApprovalForbiddenException.class)
    ResponseEntity<ErrorResponse> forbidden(ApprovalForbiddenException e) {
        return error(HttpStatus.FORBIDDEN, "FORBIDDEN", e.getMessage());
    }

    @ExceptionHandler(DocumentNotFoundException.class)
    ResponseEntity<ErrorResponse> notFound(DocumentNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, "DOCUMENT_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> invalidArgument(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", message);
    }

    /** JSON 형식 오류, 알 수 없는 action 값 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorResponse> unreadable(HttpMessageNotReadableException e) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "요청 본문을 읽을 수 없음");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ErrorResponse> typeMismatch(MethodArgumentTypeMismatchException e) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", e.getName() + " 값이 올바르지 않음");
    }

    private ResponseEntity<ErrorResponse> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(code, message));
    }
}
