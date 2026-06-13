package com.poc.migration_poc.controller;


import com.poc.migration_poc.constant.ApiConstants;
import com.poc.migration_poc.dto.request.S3UploadRequest;
import com.poc.migration_poc.dto.response.ApiResponse;
import com.poc.migration_poc.dto.response.S3BucketResponse;
import com.poc.migration_poc.dto.response.S3DownloadResponse;
import com.poc.migration_poc.dto.response.S3ObjectResponse;
import com.poc.migration_poc.service.IS3Service;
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
@RequestMapping(ApiConstants.S3_BASE)
@Tag(name = "Amazon S3", description = "List buckets, list files, upload and download objects")
@Slf4j
public class S3Controller {
    private final IS3Service s3Service;

    public S3Controller(IS3Service s3Service) {
        this.s3Service = s3Service;
    }



    @GetMapping("/buckets")
    @Operation(
            summary = "List all S3 buckets",
            description = "Returns all buckets accessible by the configured IAM credentials"
    )
    public ResponseEntity<ApiResponse<List<S3BucketResponse>>> listBuckets() {
        log.info("GET /api/s3/buckets");
        List<S3BucketResponse> buckets = s3Service.listBuckets();
        return ResponseEntity.ok(
                ApiResponse.success("Buckets fetched successfully", buckets)
        );
    }



    @GetMapping("/files")
    @Operation(
            summary = "List files in a bucket",
            description = "Pass an optional prefix to list files inside a specific folder path"
    )
    public ResponseEntity<ApiResponse<List<S3ObjectResponse>>> listFiles(
            @Parameter(description = "S3 bucket name", required = true)
            @RequestParam String bucketName,

            @Parameter(description = "Folder prefix filter, e.g. 'docs/reports/'")
            @RequestParam(required = false, defaultValue = "") String prefix) {

        log.info("GET /api/s3/files bucket={} prefix={}", bucketName, prefix);
        List<S3ObjectResponse> files = s3Service.listFiles(bucketName, prefix);
        return ResponseEntity.ok(
                ApiResponse.success("Files fetched successfully", files)
        );
    }



    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Upload a file to S3",
            description = "Uploads a file to the specified bucket and key path"
    )
    public ResponseEntity<ApiResponse<S3ObjectResponse>> uploadFile(
            @Parameter(description = "Target bucket name", required = true)
            @RequestParam String bucketName,

            @Parameter(description = "Full key path in S3, e.g. 'folder/file.pdf'", required = true)
            @RequestParam String objectKey,

            @Parameter(description = "File to upload", required = true)
            @RequestParam("file") MultipartFile file) {

        log.info("POST /api/s3/upload bucket={} key={}", bucketName, objectKey);

        S3UploadRequest request = S3UploadRequest.builder()
                .bucketName(bucketName)
                .objectKey(objectKey)
                .file(file)
                .build();

        S3ObjectResponse result = s3Service.uploadFile(request);
        return ResponseEntity.ok(
                ApiResponse.success("File uploaded successfully", result)
        );
    }



    @GetMapping("/download")
    @Operation(
            summary = "Download a file from S3",
            description = "Returns the file as an octet-stream attachment"
    )
    public void downloadFile(
            @Parameter(description = "Source bucket name", required = true)
            @RequestParam String bucketName,

            @Parameter(description = "Full S3 key to download", required = true)
            @RequestParam String key,

            HttpServletResponse response) throws IOException {

        log.info("GET /api/s3/download bucket={} key={}", bucketName, key);

        S3DownloadResponse download = s3Service.downloadFile(bucketName, key);


        response.setContentType(download.getContentType() != null
                ? download.getContentType()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setContentLengthLong(download.getSizeBytes());
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + download.getFileName() + "\"");

        response.getOutputStream().write(download.getContent());
        response.getOutputStream().flush();

        log.info("File sent to client: {}", download.getFileName());
    }
}
