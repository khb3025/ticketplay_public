package portfolio.ticketplay.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import portfolio.ticketplay.dto.response.ApiResponse;
import portfolio.ticketplay.service.WorkException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(WorkException.class)
    public ResponseEntity<ApiResponse<Void>> handleException(WorkException e) {
        log.error("Unhandled exception", e);
        return ResponseEntity
                .internalServerError()
                .body(ApiResponse.fail(e.getStatus(), e.getMessage()));
    }


    @ExceptionHandler(QueueNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleQueueNotFoundException(QueueNotFoundException e) {
        log.warn("Queue not found: {}", e.getMessage());
        return ResponseEntity
                .badRequest()
                .body(ApiResponse.fail(400, e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgumentException(
            IllegalArgumentException e
    ) {
        log.error("Unhandled exception", e);
        return ResponseEntity
                .badRequest()
                .body(ApiResponse.fail(400, e.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalStateException(IllegalStateException e) {
        log.warn("잘못된 상태 요청: {}", e.getMessage());
        return ResponseEntity
                .badRequest()
                .body(ApiResponse.fail(400, e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception e) {
        log.error("Unhandled exception", e);
        return ResponseEntity
                .internalServerError()
                .body(ApiResponse.fail(500, "서버 오류가 발생했습니다."));
    }
}
