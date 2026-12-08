package vn.simmen.controller;

import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vn.simmen.controller.api.ApiExceptionHandler.ApiError;

@ControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final Pattern ADMIN_GALLERY_UPLOAD_PATH = Pattern.compile("^/admin/products/(\\d+)/images/add$");

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleMaxUploadSize(HttpServletRequest request,
                                      MaxUploadSizeExceededException ex,
                                      RedirectAttributes redirectAttributes) {
        log.warn("Rejected oversized file upload on {}: {}", request.getRequestURI(), ex.getMessage());
        redirectAttributes.addFlashAttribute("errorMessage", "Dung lượng tệp tải lên vượt quá giới hạn 5MB.");
        String path = stripContextPath(request);
        Matcher galleryMatcher = ADMIN_GALLERY_UPLOAD_PATH.matcher(path);
        if (galleryMatcher.matches()) {
            return "redirect:/admin/products/" + galleryMatcher.group(1) + "/edit?error=file_too_large#gallery-section";
        }
        if (path.startsWith("/admin/products")) {
            return "redirect:/admin/products?error=file_too_large";
        }
        return "redirect:/home?error=file_too_large";
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleTypeMismatch(HttpServletRequest request, MethodArgumentTypeMismatchException ex) {
        String path = stripContextPath(request);
        log.debug("Invalid path/query parameter on {}: {}", path, ex.getMessage());
        if (path.startsWith("/admin/orders")) {
            return "redirect:/admin/orders?error=not_found";
        }
        if (path.startsWith("/admin/products")) {
            return "redirect:/admin/products?error=not_found";
        }
        if (path.startsWith("/admin/users")) {
            return "redirect:/admin/users?error=not_found";
        }
        if (path.startsWith("/admin/categories")) {
            return "redirect:/admin/categories?error=not_found";
        }
        if (path.startsWith("/admin/vouchers")) {
            return "redirect:/admin/vouchers?error=not_found";
        }
        if (path.startsWith("/orders") || path.startsWith("/payment")) {
            return "redirect:/orders?error=not_found";
        }
        if (path.startsWith("/wishlist")) {
            return "redirect:/wishlist?error=not_found";
        }
        if (path.startsWith("/notifications")) {
            return "redirect:/notifications?error=not_found";
        }
        if (path.startsWith("/product-detail") || path.startsWith("/products")) {
            return "redirect:/products?error=not_found";
        }
        return "redirect:/home?error=not_found";
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleNoResourceFound(HttpServletRequest request,
                                        NoResourceFoundException ex,
                                        HttpServletResponse response) {
        String path = stripContextPath(request);
        if (path.startsWith("/api/")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiError(404, "NOT_FOUND", "Không tìm thấy tài nguyên yêu cầu.", Instant.now().toString()));
        }
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        return "error/404";
    }

    private String stripContextPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null) {
            return "";
        }
        String ctx = request.getContextPath();
        if (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) {
            return uri.substring(ctx.length());
        }
        return uri;
    }
}
