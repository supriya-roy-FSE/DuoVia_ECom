package com.staysmart.stay_smart.controller;

import com.staysmart.stay_smart.storage.DataStore;
import com.staysmart.stay_smart.storage.GoogleDriveImageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CategoryCatalogControllerTest {

    private GoogleDriveImageService driveImageService;
    private AdminDataController controller;

    @BeforeEach
    void setUp() {
        driveImageService = mock(GoogleDriveImageService.class);
        controller = new AdminDataController(mock(DataStore.class), driveImageService);
    }

    @Test
    void mapsDriveImagesToThePublicProductContract() throws Exception {
        when(driveImageService.listCategoryImages("religious")).thenReturn(List.of(
                new GoogleDriveImageService.CategoryDriveImage("file-id-123", "Faith design.png", "image/png")
        ));

        ResponseEntity<List<AdminDataController.CategoryProductResponse>> response =
                controller.getCategoryProducts("religious");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(List.of(new AdminDataController.CategoryProductResponse(
                "file-id-123",
                "Faith design.png",
                "/api/public/categories/religious/images/file-id-123",
                599,
                List.of("S", "M", "L", "XL", "XXL")
        )), response.getBody());
        assertEquals("no-store", response.getHeaders().getCacheControl());
    }

    @Test
    void mapsUnsupportedCategoryToBadRequest() throws Exception {
        when(driveImageService.listCategoryImages("invalid")).thenThrow(new IllegalArgumentException("unsupported"));

        assertEquals(HttpStatus.BAD_REQUEST, controller.getCategoryProducts("invalid").getStatusCode());
    }

    @Test
    void mapsDriveAccessFailureToServiceUnavailableWithoutLeakingDetails() throws Exception {
        when(driveImageService.listCategoryImages("men")).thenThrow(new IllegalStateException("private credentials detail"));

        ResponseEntity<List<AdminDataController.CategoryProductResponse>> response = controller.getCategoryProducts("men");

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals(null, response.getBody());
    }

    @Test
    void streamsTheValidatedImageBytesThroughTheProxy() throws Exception {
        when(driveImageService.readCategoryImage("religious", "file-id-123"))
                .thenReturn(new GoogleDriveImageService.CategoryDriveImageContent(
                        new ByteArrayInputStream(new byte[]{1, 2, 3}), "image/png"));

        ResponseEntity<org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody> response =
                controller.getCategoryProductImage("religious", "file-id-123");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        response.getBody().writeTo(output);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        org.junit.jupiter.api.Assertions.assertArrayEquals(new byte[]{1, 2, 3}, output.toByteArray());
    }

    @Test
    void stopsStreamingWhenTheImageExceedsTheMaximumSize() throws Exception {
        when(driveImageService.readCategoryImage("religious", "file-id-123"))
                .thenReturn(new GoogleDriveImageService.CategoryDriveImageContent(
                        new ByteArrayInputStream(new byte[20 * 1024 * 1024 + 1]), "image/png"));

        ResponseEntity<org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody> response =
                controller.getCategoryProductImage("religious", "file-id-123");

        assertThrows(java.io.IOException.class, () -> response.getBody().writeTo(new ByteArrayOutputStream()));
    }
}
