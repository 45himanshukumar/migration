package com.poc.migration_poc.controller;

import com.poc.migration_poc.constant.ApiConstants;
import com.poc.migration_poc.dto.request.OneDriveUploadRequest;
import com.poc.migration_poc.dto.response.ApiResponse;
import com.poc.migration_poc.dto.response.OneDriveFolderResponse;
import com.poc.migration_poc.dto.response.OneDriveItemResponse;
import com.poc.migration_poc.service.IOneDriveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping(ApiConstants.ONEDRIVE_BASE)
@Tag(name = "Microsoft OneDrive",
        description = "List files, upload, download, and create folders via Microsoft Graph API")
@Slf4j
public class OneDriveController {

    private final IOneDriveService oneDriveService;

    public OneDriveController(IOneDriveService oneDriveService) {
        this.oneDriveService = oneDriveService;
    }



    @GetMapping("/files")
    @Operation(
            summary = "List files and folders at a path",
            description = "Pass folderPath='' or '/' for root. " +
                    "Pass folderPath='Migration/docs' for a subfolder."
    )
    public ResponseEntity<ApiResponse<OneDriveFolderResponse>> listFiles(
            @Parameter(description = "Folder path in OneDrive, empty = root")
            @RequestParam(required = false, defaultValue = "") String folderPath) {

        log.info("GET /api/onedrive/files path='{}'", folderPath);
        OneDriveFolderResponse result = oneDriveService.listFiles(folderPath);
        return ResponseEntity.ok(ApiResponse.success("Files fetched successfully", result));
    }



    @GetMapping("/files/recursive")
    @Operation(
            summary = "Recursively list all files under a path",
            description = "Returns a flat list of every file (not folder) under the given path"
    )
    public ResponseEntity<ApiResponse<List<OneDriveItemResponse>>> listFilesRecursive(
            @Parameter(description = "Root folder path to recurse from")
            @RequestParam(required = false, defaultValue = "") String folderPath) {

        log.info("GET /api/onedrive/files/recursive path='{}'", folderPath);
        List<OneDriveItemResponse> items = oneDriveService.listAllFilesRecursively(folderPath);
        return ResponseEntity.ok(ApiResponse.success(
                items.size() + " files found", items));
    }



    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Upload a file to OneDrive",
            description = "Files ≤4 MB use a simple PUT. Files >4 MB use an upload session automatically."
    )
    public ResponseEntity<ApiResponse<OneDriveItemResponse>> uploadFile(
            @Parameter(description = "Full destination path including filename, " +
                    "e.g. Migration/docs/report.pdf", required = true)
            @RequestParam String destinationPath,

            @Parameter(description = "File to upload", required = true)
            @RequestParam("file") MultipartFile file) {

        log.info("POST /api/onedrive/upload destinationPath='{}'", destinationPath);

        OneDriveUploadRequest request = OneDriveUploadRequest.builder()
                .destinationPath(destinationPath)
                .file(file)
                .build();

        OneDriveItemResponse result = oneDriveService.uploadFile(request);
        return ResponseEntity.ok(ApiResponse.success("File uploaded successfully", result));
    }



    @GetMapping("/download")
    @Operation(
            summary = "Download a file from OneDrive by item ID",
            description = "Get the item ID from the list files endpoint first"
    )
    public void downloadFile(
            @Parameter(description = "OneDrive item ID", required = true)
            @RequestParam String itemId,

            @Parameter(description = "Original filename for Content-Disposition header")
            @RequestParam(required = false, defaultValue = "download") String fileName,

            HttpServletResponse response) throws IOException {

        log.info("GET /api/onedrive/download itemId='{}'", itemId);

        byte[] content = oneDriveService.downloadFile(itemId);

        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setContentLengthLong(content.length);
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + fileName + "\"");
        response.getOutputStream().write(content);
        response.getOutputStream().flush();

        log.info("File sent: {} ({} bytes)", fileName, content.length);
    }



    @PostMapping("/folder")
    @Operation(
            summary = "Create a folder in OneDrive",
            description = "Creates a folder inside the specified parent path. " +
                    "Parent path empty = create at root."
    )
    public ResponseEntity<ApiResponse<OneDriveItemResponse>> createFolder(
            @Parameter(description = "Parent folder path, empty = root")
            @RequestParam(required = false, defaultValue = "") String parentPath,

            @Parameter(description = "New folder name", required = true)
            @RequestParam String folderName) {

        log.info("POST /api/onedrive/folder parentPath='{}' name='{}'",
                parentPath, folderName);

        OneDriveItemResponse result = oneDriveService.createFolder(parentPath, folderName);
        return ResponseEntity.ok(ApiResponse.success("Folder created successfully", result));
    }
}
