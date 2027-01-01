package com.staysmart.stay_smart.storage;

import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GoogleDriveImageServiceTest {

    private static final String RELIGIOUS_FOLDER_ID = "religious-folder-id";

    private GoogleSheetsProperties properties;
    private Drive drive;
    private Drive.Files files;
    private Drive.Files.Get folderLookup;
    private Drive.Files.List fileList;
    private GoogleDriveImageService service;

    @BeforeEach
    void setUp() throws IOException {
        properties = new GoogleSheetsProperties();
        properties.setDriveFolders(Map.of("religious", RELIGIOUS_FOLDER_ID));
        drive = mock(Drive.class);
        files = mock(Drive.Files.class);
        folderLookup = mock(Drive.Files.Get.class);
        fileList = mock(Drive.Files.List.class);

        when(drive.files()).thenReturn(files);
        when(files.get(RELIGIOUS_FOLDER_ID)).thenReturn(folderLookup);
        when(folderLookup.setSupportsAllDrives(true)).thenReturn(folderLookup);
        when(folderLookup.setFields(anyString())).thenReturn(folderLookup);
        when(folderLookup.execute()).thenReturn(folder("Religious"));
        when(files.list()).thenReturn(fileList);
        when(fileList.setQ(anyString())).thenReturn(fileList);
        when(fileList.setFields(anyString())).thenReturn(fileList);
        when(fileList.setPageSize(1000)).thenReturn(fileList);
        when(fileList.setSupportsAllDrives(true)).thenReturn(fileList);
        when(fileList.setIncludeItemsFromAllDrives(true)).thenReturn(fileList);

        service = new GoogleDriveImageService(properties, drive);
    }

    @Test
    void rejectsUnsupportedCategoriesBeforeCallingDrive() {
        assertThrows(IllegalArgumentException.class, () -> service.listCategoryImages("unknown"));
    }

    @Test
    void listsOnlySupportedImageFiles() throws Exception {
        when(fileList.execute()).thenReturn(new FileList().setFiles(List.of(
                image("image-id", "Faith.png", "image/png"),
                image("document-id", "Notes.pdf", "application/pdf"),
                image("unknown-id", "Unknown", null)
        )));

        assertEquals(List.of(new GoogleDriveImageService.CategoryDriveImage("image-id", "Faith.png", "image/png")),
                service.listCategoryImages("religious"));
        verify(fileList).setQ("'" + RELIGIOUS_FOLDER_ID + "' in parents and trashed = false");
    }

        @Test
        void excludesZeroByteAndOversizedImagesFromTheProductList() throws Exception {
        when(fileList.execute()).thenReturn(new FileList().setFiles(List.of(
            image("empty-id", "Empty.png", "image/png").setSize(0L),
            image("large-id", "Large.png", "image/png").setSize(21L * 1024 * 1024),
            image("usable-id", "Usable.png", "image/png").setSize(1024L)
        )));

        assertEquals(List.of("usable-id"), service.listCategoryImages("religious").stream()
            .map(image -> image.id())
            .toList());
        }

    @Test
    void returnsAnEmptyListForAnEmptyFolder() throws Exception {
        when(fileList.execute()).thenReturn(new FileList().setFiles(List.of()));

        assertEquals(List.of(), service.listCategoryImages("religious"));
    }

    @Test
    void rejectsAConfiguredFolderWhoseNameDoesNotMatchTheCategory() throws Exception {
        when(folderLookup.execute()).thenReturn(folder("Other"));

        assertThrows(IllegalStateException.class, () -> service.listCategoryImages("religious"));
    }

    @Test
    void propagatesDriveAccessErrorsForTheApiToHandleSafely() throws Exception {
        when(folderLookup.execute()).thenThrow(new IOException("access denied"));

        assertThrows(IOException.class, () -> service.listCategoryImages("religious"));
    }

    @Test
    void returnsImagesAddedBetweenCollectionFetches() throws Exception {
        when(fileList.execute())
                .thenReturn(new FileList().setFiles(List.of(image("first", "First.png", "image/png"))))
                .thenReturn(new FileList().setFiles(List.of(
                        image("first", "First.png", "image/png"),
                        image("second", "Second.jpg", "image/jpeg")
                )));

        assertEquals(1, service.listCategoryImages("religious").size());
        assertEquals(List.of("first", "second"), service.listCategoryImages("religious").stream()
            .map(image -> image.id())
                .toList());
    }

    @Test
    void proxiesOnlyImagesBelongingToTheRequestedFolder() throws Exception {
        Drive.Files.Get imageLookup = mock(Drive.Files.Get.class);
        when(files.get("image-id")).thenReturn(imageLookup);
        when(imageLookup.setSupportsAllDrives(true)).thenReturn(imageLookup);
        when(imageLookup.setFields(anyString())).thenReturn(imageLookup);
        when(imageLookup.execute()).thenReturn(image("image-id", "Faith.png", "image/png")
                .setParents(List.of(RELIGIOUS_FOLDER_ID)));
        when(imageLookup.executeMediaAsInputStream()).thenReturn(new ByteArrayInputStream(new byte[]{1, 2, 3}));

        GoogleDriveImageService.CategoryDriveImageContent content = service.readCategoryImage("religious", "image-id");

        assertArrayEquals(new byte[]{1, 2, 3}, content.stream().readAllBytes());
        assertEquals("image/png", content.mimeType());
        verify(imageLookup).setFields("id,name,mimeType,parents,size,trashed");
    }

    @Test
    void rejectsImagesOutsideTheRequestedFolder() throws Exception {
        Drive.Files.Get imageLookup = mock(Drive.Files.Get.class);
        when(files.get("image-id")).thenReturn(imageLookup);
        when(imageLookup.setSupportsAllDrives(true)).thenReturn(imageLookup);
        when(imageLookup.setFields(anyString())).thenReturn(imageLookup);
        when(imageLookup.execute()).thenReturn(image("image-id", "Other.png", "image/png")
                .setParents(List.of("different-folder-id")));

        assertThrows(IllegalArgumentException.class, () -> service.readCategoryImage("religious", "image-id"));
    }

    @Test
    void rejectsNonImageFilesFromTheImageProxy() throws Exception {
        Drive.Files.Get imageLookup = mock(Drive.Files.Get.class);
        when(files.get("document-id")).thenReturn(imageLookup);
        when(imageLookup.setSupportsAllDrives(true)).thenReturn(imageLookup);
        when(imageLookup.setFields(anyString())).thenReturn(imageLookup);
        when(imageLookup.execute()).thenReturn(image("document-id", "Notes.pdf", "application/pdf")
                .setParents(List.of(RELIGIOUS_FOLDER_ID)));

        assertThrows(IllegalArgumentException.class, () -> service.readCategoryImage("religious", "document-id"));
    }

    private static File folder(String name) {
        return new File()
                .setId(RELIGIOUS_FOLDER_ID)
                .setName(name)
                .setMimeType("application/vnd.google-apps.folder");
    }

    private static File image(String id, String name, String mimeType) {
        return new File().setId(id).setName(name).setMimeType(mimeType).setSize(1024L);
    }
}