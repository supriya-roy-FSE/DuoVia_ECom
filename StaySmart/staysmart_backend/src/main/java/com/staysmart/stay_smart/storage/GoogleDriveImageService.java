package com.staysmart.stay_smart.storage;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.InputStreamContent;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.Permission;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

@Service
public class GoogleDriveImageService {

    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";
    private static final DateTimeFormatter FILE_TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("ddMMyyyy_HHmmss");

    private final GoogleSheetsProperties properties;
    private final Drive driveService;

    public GoogleDriveImageService(GoogleSheetsProperties properties) {
        this.properties = properties;
        this.driveService = createDriveService();
    }

    public String uploadFeedbackImage(MultipartFile imageFile) {
        if (imageFile == null || imageFile.isEmpty()) {
            return null;
        }

        try {
            String folderId = resolveFeedbackFolderId();

            File metadata = new File();
            metadata.setName(buildFileName(imageFile.getOriginalFilename()));
            metadata.setParents(List.of(folderId));

            String contentType = imageFile.getContentType();
            InputStreamContent mediaContent = new InputStreamContent(
                    contentType == null || contentType.isBlank() ? DEFAULT_CONTENT_TYPE : contentType,
                    imageFile.getInputStream()
            );

            File uploaded = driveService.files()
                    .create(metadata, mediaContent)
                    .setSupportsAllDrives(true)
                    .setFields("id")
                    .execute();

            driveService.permissions()
                    .create(uploaded.getId(), new Permission().setType("anyone").setRole("reader"))
                    .setSupportsAllDrives(true)
                    .execute();

            return "https://drive.google.com/uc?export=view&id=" + uploaded.getId();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to upload feedback image to Google Drive", ex);
        }
    }

    private Drive createDriveService() {
        try {
            GoogleCredentials credentials = loadCredentials().createScoped(Collections.singletonList(DriveScopes.DRIVE));

            return new Drive.Builder(
                    GoogleNetHttpTransport.newTrustedTransport(),
                    GsonFactory.getDefaultInstance(),
                    new HttpCredentialsAdapter(credentials)
            ).setApplicationName("StaySmart").build();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize Google Drive service", e);
        }
    }

    private GoogleCredentials loadCredentials() throws Exception {
        String credentialsJson = System.getenv("GOOGLE_CREDENTIALS_JSON");
        if (credentialsJson != null && !credentialsJson.isBlank()) {
            try (InputStream inputStream = new ByteArrayInputStream(credentialsJson.getBytes(StandardCharsets.UTF_8))) {
                return GoogleCredentials.fromStream(inputStream);
            }
        }

        String credentialsLocation = resolveCredentialsLocation();
        if (credentialsLocation == null || credentialsLocation.isBlank()) {
            throw new IllegalStateException("Google credentials location is missing");
        }

        Resource resource;
        if (credentialsLocation.startsWith("classpath:")) {
            resource = new org.springframework.core.io.ClassPathResource(credentialsLocation.substring("classpath:".length()));
        } else {
            if (credentialsLocation.startsWith("file:")) {
                resource = new UrlResource(java.net.URI.create(credentialsLocation).toURL());
            } else {
                resource = new UrlResource(new java.io.File(credentialsLocation).toURI().toURL());
            }
        }

        try (InputStream inputStream = resource.getInputStream()) {
            return GoogleCredentials.fromStream(inputStream);
        }
    }

    private String resolveCredentialsLocation() {
        String configured = properties.getCredentialsFile();
        if (configured != null && !configured.isBlank()) {
            return configured;
        }

        String envPath = System.getenv("GOOGLE_APPLICATION_CREDENTIALS");
        if (envPath != null && !envPath.isBlank()) {
            return envPath;
        }

        String systemProp = System.getProperty("GOOGLE_APPLICATION_CREDENTIALS");
        if (systemProp != null && !systemProp.isBlank()) {
            return systemProp;
        }

        return null;
    }

    private String resolveFeedbackFolderId() throws Exception {
        String configuredFolderId = properties.getFeedbackDriveFolderId();
        if (configuredFolderId == null || configuredFolderId.isBlank()) {
            throw new IllegalStateException("staysmart.google-sheet.feedback-drive-folder-id is required");
        }

        File folder = driveService.files()
                .get(configuredFolderId)
            .setSupportsAllDrives(true)
                .setFields("id, name, mimeType, trashed")
                .execute();

        if (folder == null) {
            throw new IllegalStateException("Configured feedback Drive folder ID was not found: " + configuredFolderId);
        }

        if (Boolean.TRUE.equals(folder.getTrashed())) {
            throw new IllegalStateException("Configured feedback Drive folder is in trash: " + configuredFolderId);
        }

        String actualMimeType = folder.getMimeType();
        if (!"application/vnd.google-apps.folder".equals(actualMimeType)) {
            throw new IllegalStateException("Configured feedback Drive ID is not a folder: " + configuredFolderId);
        }

        return configuredFolderId;
    }

    private String buildFileName(String originalName) {
        String safeOriginalName = originalName == null || originalName.isBlank()
                ? "feedback-image"
                : originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        return "feedback_" + LocalDateTime.now().format(FILE_TIMESTAMP_FORMAT) + "_" + safeOriginalName;
    }
}