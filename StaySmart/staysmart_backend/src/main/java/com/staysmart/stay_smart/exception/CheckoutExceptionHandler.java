package com.staysmart.stay_smart.exception;

import com.staysmart.stay_smart.dto.CheckoutResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@ControllerAdvice
public class CheckoutExceptionHandler {

    @ExceptionHandler(CheckoutException.class)
    public ResponseEntity<CheckoutResponse> handleCheckoutException(CheckoutException ex) {
        CheckoutResponse response = new CheckoutResponse(
                false,
                null,
                ex.getUserMessage(),
                ex.getErrorCode(),
                ex.getRootCause()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<CheckoutResponse> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException ex) {
        CheckoutResponse response = new CheckoutResponse(
                false,
                null,
                "Uploaded image is too large. Please upload an image up to 10MB.",
                "UPLOAD_SIZE_EXCEEDED",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(response);
    }
}
