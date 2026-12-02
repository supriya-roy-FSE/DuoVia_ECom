package com.staysmart.stay_smart.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class RuntimeConfigValidator implements ApplicationRunner {

    private final Environment environment;

    @Value("${staysmart.runtime.validate-required-config:true}")
    private boolean validateRequiredConfig;

    @Value("${staysmart.admin.username:}")
    private String adminUsername;

    @Value("${staysmart.admin.password-hash:}")
    private String adminPasswordHash;

    @Value("${staysmart.google-sheet.spreadsheet-id:}")
    private String spreadsheetId;

    @Value("${staysmart.google-sheet.feedback-drive-folder-id:}")
    private String feedbackDriveFolderId;

    @Value("${staysmart.cors.allowed-origin-patterns:}")
    private String corsAllowedOrigins;

    @Value("${staysmart.google-sheet.credentials-file:}")
    private String credentialsFile;

    public RuntimeConfigValidator(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!validateRequiredConfig || environment.acceptsProfiles(Profiles.of("test"))) {
            return;
        }

        boolean isProdProfileActive = environment.acceptsProfiles(Profiles.of("prod"));

        List<String> errors = new ArrayList<>();

        if (isProdProfileActive) {
            if (isBlank(adminUsername)) {
                errors.add("Missing STAYSMART_ADMIN_USERNAME / staysmart.admin.username (required in prod)");
            }

            if (isBlank(adminPasswordHash)) {
                errors.add("Missing STAYSMART_ADMIN_PASSWORD_HASH / staysmart.admin.password-hash (required in prod)");
            }
        }

        if (isBlank(spreadsheetId)) {
            errors.add("Missing STAYSMART_SPREADSHEET_ID / staysmart.google-sheet.spreadsheet-id");
        }

        if (isBlank(feedbackDriveFolderId)) {
            errors.add("Missing STAYSMART_FEEDBACK_DRIVE_FOLDER_ID / staysmart.google-sheet.feedback-drive-folder-id");
        }

        String envCredentialsJson = System.getenv("GOOGLE_CREDENTIALS_JSON");
        String envCredentialsFile = System.getenv("GOOGLE_APPLICATION_CREDENTIALS");
        if (isBlank(credentialsFile) && isBlank(envCredentialsJson) && isBlank(envCredentialsFile)) {
            errors.add("Missing Google credentials source. Set one of: STAYSMART_GOOGLE_CREDENTIALS_FILE, GOOGLE_APPLICATION_CREDENTIALS, GOOGLE_CREDENTIALS_JSON");
        }

        if (isBlank(corsAllowedOrigins) || corsAllowedOrigins.contains("*")) {
            errors.add("Invalid CORS origin setup. Set STAYSMART_CORS_ALLOWED_ORIGINS to explicit origins without wildcard");
        }

        if (!errors.isEmpty()) {
            throw new IllegalStateException("Runtime configuration validation failed:\n - " + String.join("\n - ", errors));
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
