package vn.simmen.api.v1.common;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import vn.simmen.service.FileStorageService.InvalidUploadException;
import vn.simmen.service.OrderService.EmptyCartException;
import vn.simmen.service.OrderService.OrderBusinessException;
import vn.simmen.service.OrderService.OrderCannotCancelException;
import vn.simmen.service.OrderService.OrderNotFoundException;
import vn.simmen.service.OrderService.OutOfStockException;
import vn.simmen.service.RegistrationOtpService.OtpCooldownException;
import vn.simmen.service.RegistrationOtpService.OtpRequiredException;
import vn.simmen.service.UserService.UserNotFoundException;

@RestControllerAdvice(basePackages = "vn.simmen.api.v1")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class V1ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(V1ApiExceptionHandler.class);

    public static ProblemDetail buildProblem(HttpStatus status,
                                             String title,
                                             String detail,
                                             String errorCode,
                                             HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("urn:simmen:problem:" + errorCode.toLowerCase(Locale.ROOT)));
        problem.setTitle(title);
        if (request != null && request.getRequestURI() != null) {
            try {
                problem.setInstance(URI.create(request.getRequestURI()));
            } catch (IllegalArgumentException ignored) {
                // Keep default instance when URI contains invalid chars
            }
        }
        problem.setProperty("error", errorCode);
        problem.setProperty("timestamp", Instant.now().toString());
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex,
                                                          HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(err.getField(),
                    err.getDefaultMessage() != null ? err.getDefaultMessage() : "Giá trị không hợp lệ.");
        }
        String firstMsg = fieldErrors.values().stream().findFirst()
                .orElse("Dữ liệu gửi lên chưa hợp lệ.");
        ProblemDetail problem = buildProblem(
                HttpStatus.BAD_REQUEST,
                "Validation Failed",
                firstMsg,
                "VALIDATION_ERROR",
                request);
        problem.setProperty("fieldErrors", fieldErrors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleMalformedJson(HttpMessageNotReadableException ex,
                                                             HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "Malformed JSON",
                "Định dạng JSON không hợp lệ.", "INVALID_JSON", request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleBadRequest(IllegalArgumentException ex,
                                                          HttpServletRequest request) {
        String msg = (ex.getMessage() != null && !ex.getMessage().isBlank())
                ? ex.getMessage()
                : "Yêu cầu không hợp lệ.";
        return respond(HttpStatus.BAD_REQUEST, "Bad Request", msg, "BAD_REQUEST", request);
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            ConstraintViolationException.class
    })
    public ResponseEntity<ProblemDetail> handleInvalidParam(Exception ex, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "Invalid Parameter",
                "Tham số yêu cầu không hợp lệ.", "INVALID_PARAMETER", request);
    }

    @ExceptionHandler({ ApiResourceNotFoundException.class, OrderNotFoundException.class, UserNotFoundException.class })
    public ResponseEntity<ProblemDetail> handleNotFound(RuntimeException ex,
                                                        HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, "Resource Not Found",
                ex.getMessage(), "NOT_FOUND", request);
    }

    @ExceptionHandler(OtpRequiredException.class)
    public ResponseEntity<ProblemDetail> handleOtpRequired(OtpRequiredException ex,
                                                           HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "Email Verification Required",
                ex.getMessage(), "OTP_REQUIRED", request);
    }

    @ExceptionHandler(OtpCooldownException.class)
    public ResponseEntity<ProblemDetail> handleOtpCooldown(OtpCooldownException ex,
                                                           HttpServletRequest request) {
        ProblemDetail problem = buildProblem(
                HttpStatus.TOO_MANY_REQUESTS,
                "OTP Cooldown Active",
                ex.getMessage(),
                "OTP_COOLDOWN",
                request);
        problem.setProperty("retryAfterSeconds", ex.getRetryAfterSeconds());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    @ExceptionHandler(OutOfStockException.class)
    public ResponseEntity<ProblemDetail> handleOutOfStock(OutOfStockException ex,
                                                          HttpServletRequest request) {
        return respond(HttpStatus.CONFLICT, "Out of Stock",
                ex.getMessage(), "OUT_OF_STOCK", request);
    }

    @ExceptionHandler(OrderCannotCancelException.class)
    public ResponseEntity<ProblemDetail> handleOrderCannotCancel(OrderCannotCancelException ex,
                                                                 HttpServletRequest request) {
        return respond(HttpStatus.CONFLICT, "Order Cannot Cancel",
                ex.getMessage(), "ORDER_CANNOT_CANCEL", request);
    }

    @ExceptionHandler(EmptyCartException.class)
    public ResponseEntity<ProblemDetail> handleEmptyCart(EmptyCartException ex,
                                                         HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "Empty Cart",
                ex.getMessage(), "EMPTY_CART", request);
    }

    @ExceptionHandler(OrderBusinessException.class)
    public ResponseEntity<ProblemDetail> handleOrderBusiness(OrderBusinessException ex,
                                                             HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "Order Error",
                ex.getMessage(), "ORDER_ERROR", request);
    }

    @ExceptionHandler({ ApiConflictException.class, IllegalStateException.class })
    public ResponseEntity<ProblemDetail> handleConflict(RuntimeException ex,
                                                        HttpServletRequest request) {
        String msg = (ex.getMessage() != null && !ex.getMessage().isBlank())
                ? ex.getMessage()
                : "Xung đột trạng thái dữ liệu.";
        return respond(HttpStatus.CONFLICT, "Conflict", msg, "CONFLICT", request);
    }

    @ExceptionHandler({ ApiForbiddenException.class, AccessDeniedException.class })
    public ResponseEntity<ProblemDetail> handleForbidden(Exception ex, HttpServletRequest request) {
        return respond(HttpStatus.FORBIDDEN, "Forbidden",
                "Bạn không có quyền thực hiện thao tác này.", "FORBIDDEN", request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleUnauthorized(AuthenticationException ex,
                                                            HttpServletRequest request) {
        return respond(HttpStatus.UNAUTHORIZED, "Unauthorized",
                "Thông tin đăng nhập không hợp lệ hoặc phiên đã hết hạn.", "UNAUTHORIZED", request);
    }

    @ExceptionHandler(InvalidUploadException.class)
    public ResponseEntity<ProblemDetail> handleInvalidUpload(InvalidUploadException ex,
                                                             HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "Invalid Upload",
                ex.getMessage(), "INVALID_UPLOAD", request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> handleMaxUploadSize(MaxUploadSizeExceededException ex,
                                                             HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "File Too Large",
                "Kích thước tệp tải lên vượt quá giới hạn cho phép (tối đa 5MB).", "FILE_TOO_LARGE", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnhandled(Exception ex, HttpServletRequest request) {
        log.error("Unhandled v1 API exception", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                "Hệ thống đang bận, vui lòng thử lại sau.", "INTERNAL_ERROR", request);
    }

    private ResponseEntity<ProblemDetail> respond(HttpStatus status,
                                                  String title,
                                                  String detail,
                                                  String errorCode,
                                                  HttpServletRequest request) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(buildProblem(status, title, detail, errorCode, request));
    }
}
