package com.staysmart.stay_smart.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "staysmart.google-sheet")
public class GoogleSheetsProperties {
    private String spreadsheetId;
    private String credentialsFile;
    private String ordersSheet = "Order";
    private String feedbackSheet = "feedback0";
    private String usersSheet = "User";
    private String feedbackDriveFolderName = "";
    private String feedbackDriveFolderId;
    private Map<String, String> driveFolders = new LinkedHashMap<>();

    public String getSpreadsheetId() {
        return spreadsheetId;
    }

    public void setSpreadsheetId(String spreadsheetId) {
        this.spreadsheetId = spreadsheetId;
    }

    public String getCredentialsFile() {
        return credentialsFile;
    }

    public void setCredentialsFile(String credentialsFile) {
        this.credentialsFile = credentialsFile;
    }

    public String getOrdersSheet() {
        return ordersSheet;
    }

    public void setOrdersSheet(String ordersSheet) {
        this.ordersSheet = ordersSheet;
    }

    public String getFeedbackSheet() {
        return feedbackSheet;
    }

    public void setFeedbackSheet(String feedbackSheet) {
        this.feedbackSheet = feedbackSheet;
    }

    public String getUsersSheet() {
        return usersSheet;
    }

    public void setUsersSheet(String usersSheet) {
        this.usersSheet = usersSheet;
    }

    public String getFeedbackDriveFolderName() {
        return feedbackDriveFolderName;
    }

    public void setFeedbackDriveFolderName(String feedbackDriveFolderName) {
        this.feedbackDriveFolderName = feedbackDriveFolderName;
    }

    public String getFeedbackDriveFolderId() {
        return feedbackDriveFolderId;
    }

    public void setFeedbackDriveFolderId(String feedbackDriveFolderId) {
        this.feedbackDriveFolderId = feedbackDriveFolderId;
    }

    public Map<String, String> getDriveFolders() {
        return driveFolders;
    }

    public void setDriveFolders(Map<String, String> driveFolders) {
        this.driveFolders = driveFolders == null ? new LinkedHashMap<>() : new LinkedHashMap<>(driveFolders);
    }
}
