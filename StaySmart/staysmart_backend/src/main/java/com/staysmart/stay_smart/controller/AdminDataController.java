package com.staysmart.stay_smart.controller;

import com.staysmart.stay_smart.dto.CheckoutResponse;
import com.staysmart.stay_smart.dto.FeedbackRequest;
import com.staysmart.stay_smart.dto.OrderRequest;
import com.staysmart.stay_smart.dto.PublicFeedbackResponse;
import com.staysmart.stay_smart.entity.FeedbackEntity;
import com.staysmart.stay_smart.entity.OrderEntity;
import com.staysmart.stay_smart.exception.CheckoutException;
import com.staysmart.stay_smart.security.AuthSession;
import com.staysmart.stay_smart.storage.DataStore;
import com.staysmart.stay_smart.storage.GoogleDriveImageService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api")
public class AdminDataController {

    private static final Pattern DRIVE_FILE_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{10,}$");
    private static final long MAX_CATEGORY_IMAGE_BYTES = 20L * 1024 * 1024;
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final DataStore dataStore;
    private final GoogleDriveImageService googleDriveImageService;

    public AdminDataController(DataStore dataStore, GoogleDriveImageService googleDriveImageService) {
        this.dataStore = dataStore;
        this.googleDriveImageService = googleDriveImageService;
    }

    @PostMapping("/orders")
    public ResponseEntity<CheckoutResponse> createOrder(Authentication authentication, @RequestBody OrderRequest request) {
        if (request == null) {
            throw new CheckoutException("VALIDATION_FAILED", "Please provide valid order details.", "Request body was empty");
        }

        if (!canAccessUser(authentication, request.getUserSkSeq())) {
            return ResponseEntity.status(403).body(new CheckoutResponse(
                    false,
                    null,
                    "You are not allowed to create orders for this account.",
                    "FORBIDDEN",
                    null
            ));
        }

        if (request.getCustomerName() == null || request.getCustomerName().isBlank() ||
                request.getEmail() == null || request.getEmail().isBlank() ||
                request.getPhone() == null || request.getPhone().isBlank()) {
            throw new CheckoutException("VALIDATION_FAILED", "Please complete your contact details before checkout.", "Missing required customer fields");
        }

        if (request.getProductName() == null || request.getProductName().isBlank()) {
            throw new CheckoutException("VALIDATION_FAILED", "Please select a valid product before checkout.", "Missing product name");
        }

        OrderEntity order = new OrderEntity(
            request.getUserSkSeq(),
            request.getUserId(),
                request.getCustomerName(),
                request.getEmail(),
                request.getPhone(),
                request.getProductName(),
                request.getQuantity() == null ? 1 : request.getQuantity(),
                request.getTotalPrice() == null ? java.math.BigDecimal.ZERO : request.getTotalPrice(),
                request.getStatus() == null ? "PENDING" : request.getStatus()
        );

        try {
            OrderEntity saved = dataStore.saveOrder(order);
            String orderId = saved.getId() == null ? "ORD-UNKNOWN" : String.valueOf(saved.getId());
            return ResponseEntity.ok(new CheckoutResponse(
                    true,
                    orderId,
                    "Order placed successfully.",
                    null,
                    null
            ));
        } catch (Exception ex) {
            String rootCause = ex.getMessage() == null ? "Unknown storage error" : ex.getMessage();
            if (rootCause.contains("404") || rootCause.contains("not found")) {
                throw new CheckoutException("GOOGLE_SHEETS_404", "We could not place your order right now. Please try again later.", "Spreadsheet or sheet not found or not shared with service account");
            }
            if (rootCause.contains("401") || rootCause.contains("403") || rootCause.contains("authentication") || rootCause.contains("credentials")) {
                throw new CheckoutException("GOOGLE_AUTH_FAILED", "We could not place your order right now. Please try again later.", "Google authentication or service account access issue");
            }
            throw new CheckoutException("CHECKOUT_FAILED", "We could not place your order right now. Please try again later.", rootCause);
        }
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderEntity>> getOrders() {
        return ResponseEntity.ok(dataStore.findAllOrders());
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<OrderEntity> getOrderById(@PathVariable Long id) {
        OrderEntity order = dataStore.findOrderById(id);
        return order == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(order);
    }

    @PutMapping("/orders/{id}/status")
    public ResponseEntity<OrderEntity> updateOrderStatus(@PathVariable Long id, @RequestParam String status) {
        OrderEntity updated = dataStore.updateOrderStatus(id, status);
        return updated == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(updated);
    }

    @PostMapping(value = "/feedback", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FeedbackEntity> createFeedback(
            @RequestParam String customerName,
            @RequestParam String email,
            @RequestParam String message,
            @RequestParam Integer rating,
            @RequestParam(value = "photo", required = false) MultipartFile photo
    ) {
        try {
            String photoUrl = googleDriveImageService.uploadFeedbackImage(photo);
            FeedbackEntity feedback = new FeedbackEntity(customerName, email, message, rating, photoUrl);
            FeedbackEntity saved = dataStore.saveFeedback(feedback);
            return ResponseEntity.ok(saved);
        } catch (Exception ex) {
            String rootCause = resolveRootCauseMessage(ex);
            String normalized = rootCause.toLowerCase();
            if (normalized.contains("storagequotaexceeded") || normalized.contains("service accounts do not have storage quota")) {
                throw new CheckoutException(
                        "DRIVE_QUOTA_EXCEEDED",
                        "Google Drive quota is not available for service-account My Drive uploads. Use the Feedback folder in a Shared Drive owned by Duoviaedutech@gmail.com and share access with the service account.",
                        rootCause
                );
            }
            if (normalized.contains("file not found") || normalized.contains("not found") || normalized.contains("insufficient permissions") || normalized.contains("forbidden") || normalized.contains("access denied")) {
                throw new CheckoutException(
                        "DRIVE_FOLDER_ACCESS_FAILED",
                        "Unable to upload feedback image because the configured Drive folder is not accessible by the service account. Share the folder with editor access to the service-account email from your Google credentials file.",
                        rootCause
                );
            }
            throw new CheckoutException(
                    "FEEDBACK_UPLOAD_FAILED",
                    "Unable to upload feedback image right now. Please try again later.",
                    rootCause
            );
        }
    }

    @PostMapping(value = "/feedback", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<FeedbackEntity> createFeedback(@RequestBody FeedbackRequest request) {
        FeedbackEntity feedback = new FeedbackEntity(
                request.getCustomerName(),
                request.getEmail(),
                request.getMessage(),
                request.getRating(),
                request.getPhotoUrl()
        );

        FeedbackEntity saved = dataStore.saveFeedback(feedback);
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/feedback")
    public ResponseEntity<List<FeedbackEntity>> getFeedbacks() {
        return ResponseEntity.ok(dataStore.findAllFeedback());
    }

    @GetMapping("/feedback/recent")
    public ResponseEntity<List<PublicFeedbackResponse>> getRecentFeedbacks() {
        List<PublicFeedbackResponse> recentFeedback = dataStore.findAllFeedback().stream()
                .filter(feedback -> feedback.getCreatedAt() != null)
                .sorted(Comparator.comparing(FeedbackEntity::getCreatedAt).reversed())
                .limit(6)
                .map(PublicFeedbackResponse::from)
                .toList();
        return ResponseEntity.ok(recentFeedback);
    }

    @GetMapping("/public/categories/{category}/products")
    public ResponseEntity<List<CategoryProductResponse>> getCategoryProducts(@PathVariable String category) {
        try {
            List<CategoryProductResponse> products = googleDriveImageService.listCategoryImages(category).stream()
                    .map(image -> new CategoryProductResponse(
                            image.id(),
                            image.name(),
                            "/api/public/categories/" + category + "/images/" + image.id(),
                            599,
                            List.of("S", "M", "L", "XL", "XXL")
                    ))
                    .toList();
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(products);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        } catch (Exception ex) {
            return ResponseEntity.status(503).cacheControl(CacheControl.noStore()).build();
        }
    }

    @GetMapping("/public/categories/{category}/images/{fileId}")
    public ResponseEntity<StreamingResponseBody> getCategoryProductImage(@PathVariable String category, @PathVariable String fileId) {
        if (fileId == null || !DRIVE_FILE_ID_PATTERN.matcher(fileId).matches()) {
            return ResponseEntity.badRequest().build();
        }

        try {
            GoogleDriveImageService.CategoryDriveImageContent image =
                    googleDriveImageService.readCategoryImage(category, fileId);
            if (image.stream() == null) {
                return ResponseEntity.notFound().build();
            }
            StreamingResponseBody body = outputStream -> {
                try (java.io.InputStream input = image.stream()) {
                    byte[] buffer = new byte[8192];
                    long totalBytes = 0;
                    int bytesRead;
                    while ((bytesRead = input.read(buffer)) != -1) {
                        totalBytes += bytesRead;
                        if (totalBytes > MAX_CATEGORY_IMAGE_BYTES) {
                            throw new java.io.IOException("Category image exceeds the size limit");
                        }
                        outputStream.write(buffer, 0, bytesRead);
                    }
                }
            };
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(image.mimeType()))
                    .cacheControl(CacheControl.maxAge(java.time.Duration.ofHours(1)).cachePrivate())
                    .body(body);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        } catch (Exception ex) {
            return ResponseEntity.notFound().build();
        }
    }

    public record CategoryProductResponse(String id, String name, String imageUrl, int price, List<String> sizeOptions) { }

    @GetMapping("/feedback/image/{fileId}")
    public ResponseEntity<byte[]> getFeedbackImage(@PathVariable String fileId) {
        if (fileId == null || !DRIVE_FILE_ID_PATTERN.matcher(fileId).matches()) {
            return ResponseEntity.badRequest().build();
        }

        try {
            String driveUrl = "https://drive.google.com/uc?export=view&id=" + URLEncoder.encode(fileId, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder(URI.create(driveUrl)).GET().build();
            HttpResponse<byte[]> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofByteArray());

            if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body() == null || response.body().length == 0) {
                return ResponseEntity.notFound().build();
            }

            String contentType = response.headers().firstValue("Content-Type").orElse(MediaType.IMAGE_JPEG_VALUE);
            MediaType mediaType;
            try {
                mediaType = MediaType.parseMediaType(contentType);
            } catch (Exception ignored) {
                mediaType = MediaType.IMAGE_JPEG;
            }

            return ResponseEntity.ok().contentType(mediaType).body(response.body());
        } catch (Exception ex) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/orders/user/{userSkSeq}")
    public ResponseEntity<List<OrderEntity>> getOrdersByUserSkSeq(Authentication authentication, @PathVariable Long userSkSeq) {
        if (!canAccessUser(authentication, userSkSeq)) {
            return ResponseEntity.status(403).build();
        }

        List<OrderEntity> orders = dataStore.findAllOrders().stream()
                .filter(order -> order.getUserSkSeq() != null && userSkSeq.equals(order.getUserSkSeq()))
                .toList();
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/orders/user-sk-seq/{userSkSeq}")
    public ResponseEntity<List<OrderEntity>> getOrdersByUserSkSeqAlias(Authentication authentication, @PathVariable Long userSkSeq) {
        if (!canAccessUser(authentication, userSkSeq)) {
            return ResponseEntity.status(403).build();
        }

        List<OrderEntity> orders = dataStore.findAllOrders().stream()
                .filter(order -> order.getUserSkSeq() != null && userSkSeq.equals(order.getUserSkSeq()))
                .toList();

        return ResponseEntity.ok(orders);
    }

    private boolean canAccessUser(Authentication authentication, Long userSkSeq) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        if (authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch("ROLE_ADMIN"::equals)) {
            return true;
        }

        if (userSkSeq == null) {
            return false;
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof AuthSession authSession)) {
            return false;
        }

        return Objects.equals(authSession.userSkSeq(), userSkSeq);
    }

    private String resolveRootCauseMessage(Throwable throwable) {
        Throwable current = throwable;
        String message = null;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                message = current.getMessage();
            }
            current = current.getCause();
        }
        return message == null ? "Unknown upload error" : message;
    }
}
