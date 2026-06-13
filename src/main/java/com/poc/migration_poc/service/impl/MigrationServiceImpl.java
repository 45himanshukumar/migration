package com.poc.migration_poc.service.impl;

import com.poc.migration_poc.client.AwsS3Client;
import com.poc.migration_poc.client.MicrosoftGraphClient;
import com.poc.migration_poc.dto.request.OneDriveToS3Request;
import com.poc.migration_poc.dto.request.S3ToOneDriveRequest;
import com.poc.migration_poc.dto.response.FileMigrationRecord;
import com.poc.migration_poc.dto.response.MigrationResultResponse;
import com.poc.migration_poc.service.IMigrationService;

import com.microsoft.graph.models.DriveItem;
import com.poc.migration_poc.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@Slf4j
public class MigrationServiceImpl implements IMigrationService {
    private final AwsS3Client awsS3Client;
    private final MicrosoftGraphClient graphClient;


    public MigrationServiceImpl(AwsS3Client awsS3Client,
                                MicrosoftGraphClient graphClient) {
        this.awsS3Client  = awsS3Client;
        this.graphClient  = graphClient;
    }



    @Override
    public MigrationResultResponse migrateS3ToOneDrive(S3ToOneDriveRequest request) {

        Instant migrationStart = Instant.now();

        log.info("━━━ S3 → OneDrive migration started ━━━");
        log.info("  Source      : s3://{}/{}",
                request.getSourceBucket(),
                request.getSourcePrefix() != null ? request.getSourcePrefix() : "(root)");
        log.info("  Destination : OneDrive/{}", request.getDestinationFolder());


        List<S3Object> allObjects = awsS3Client.listObjects(
                request.getSourceBucket(),
                request.getSourcePrefix() != null ? request.getSourcePrefix() : ""
        );


        List<S3Object> filesToMigrate = allObjects.stream()
                .filter(obj -> !PathUtils.isFolderKey(obj.key()))
                .toList();

        log.info("Found {} files to migrate", filesToMigrate.size());

        if (filesToMigrate.isEmpty()) {
            return buildEmptyResult("No files found at the specified source location");
        }


        List<FileMigrationRecord> records  = new ArrayList<>();
        AtomicInteger             success  = new AtomicInteger(0);
        AtomicInteger             failed   = new AtomicInteger(0);
        AtomicInteger             skipped  = new AtomicInteger(0);


        for (S3Object s3Object : filesToMigrate) {
            Instant fileStart = Instant.now();


            String relativePath = PathUtils.getRelativePath(
                    s3Object.key(),
                    request.getSourcePrefix() != null ? request.getSourcePrefix() : ""
            );
            String oneDrivePath = PathUtils.buildS3Key(
                    request.getDestinationFolder(), relativePath);

            log.info("  Migrating [{}/{}] {} → {}",
                    success.get() + failed.get() + skipped.get() + 1,
                    filesToMigrate.size(),
                    s3Object.key(),
                    oneDrivePath);

            FileMigrationRecord record = migrateOneFileS3ToOneDrive(
                    request.getSourceBucket(),
                    s3Object,
                    oneDrivePath,
                    fileStart
            );

            records.add(record);

            switch (record.getStatus()) {
                case "SUCCESS" -> success.incrementAndGet();
                case "FAILED"  -> failed.incrementAndGet();
                case "SKIPPED" -> skipped.incrementAndGet();
            }
        }


        Duration total      = Duration.between(migrationStart, Instant.now());
        String   status     = determineOverallStatus(success.get(), failed.get(),
                filesToMigrate.size());

        log.info("━━━ S3 → OneDrive migration complete ━━━");
        log.info("  Total: {} | Success: {} | Failed: {} | Skipped: {} | Duration: {}",
                filesToMigrate.size(), success.get(), failed.get(), skipped.get(),
                formatDuration(total));

        return MigrationResultResponse.builder()
                .totalFiles(filesToMigrate.size())
                .successCount(success.get())
                .failedCount(failed.get())
                .skippedCount(skipped.get())
                .duration(formatDuration(total))
                .status(status)
                .fileResults(records)
                .build();
    }


    private FileMigrationRecord migrateOneFileS3ToOneDrive(String bucket,
                                                           S3Object s3Object,
                                                           String oneDrivePath,
                                                           Instant fileStart) {
        try {
            long fileSizeBytes = s3Object.size();

            if (fileSizeBytes > 4L * 1024 * 1024) {

                log.debug("  Large file ({}MB), using streaming upload",
                        fileSizeBytes / (1024 * 1024));

                try (InputStream s3Stream = awsS3Client.downloadObjectAsStream(
                        bucket, s3Object.key())) {
                    graphClient.uploadLargeFile(oneDrivePath, s3Stream, fileSizeBytes);
                }
            } else {

                byte[] content = awsS3Client.downloadObject(bucket, s3Object.key())
                        .asByteArray();
                graphClient.uploadSmallFile(oneDrivePath, content);
            }

            Duration fileDuration = Duration.between(fileStart, Instant.now());
            log.debug("  ✓ {} migrated in {}", s3Object.key(), formatDuration(fileDuration));

            return FileMigrationRecord.builder()
                    .sourcePath("s3://" + bucket + "/" + s3Object.key())
                    .destinationPath("onedrive:/" + oneDrivePath)
                    .sizeBytes(fileSizeBytes)
                    .status("SUCCESS")
                    .duration(formatDuration(fileDuration))
                    .build();

        } catch (Exception e) {
            log.error("  ✗ Failed to migrate {}: {}", s3Object.key(), e.getMessage());
            return FileMigrationRecord.builder()
                    .sourcePath("s3://" + bucket + "/" + s3Object.key())
                    .destinationPath("onedrive:/" + oneDrivePath)
                    .sizeBytes(s3Object.size())
                    .status("FAILED")
                    .errorMessage(e.getMessage())
                    .duration(formatDuration(Duration.between(fileStart, Instant.now())))
                    .build();
        }
    }



    @Override
    public MigrationResultResponse migrateOneDriveToS3(OneDriveToS3Request request) {

        Instant migrationStart = Instant.now();

        log.info("━━━ OneDrive → S3 migration started ━━━");
        log.info("  Source      : OneDrive/{}",
                request.getSourceFolderPath() != null
                        ? request.getSourceFolderPath() : "(root)");
        log.info("  Destination : s3://{}/{}",
                request.getDestinationBucket(),
                request.getDestinationPrefix() != null
                        ? request.getDestinationPrefix() : "(root)");


        List<DriveItem> allFiles = graphClient.listAllFilesRecursively(
                request.getSourceFolderPath() != null ? request.getSourceFolderPath() : ""
        );

        log.info("Found {} files to migrate", allFiles.size());

        if (allFiles.isEmpty()) {
            return buildEmptyResult("No files found in OneDrive at the specified path");
        }


        List<FileMigrationRecord> records = new ArrayList<>();
        AtomicInteger             success = new AtomicInteger(0);
        AtomicInteger             failed  = new AtomicInteger(0);
        AtomicInteger             skipped = new AtomicInteger(0);


        for (DriveItem item : allFiles) {
            Instant fileStart = Instant.now();


            String relativePath = extractOneDriveRelativePath(item,
                    request.getSourceFolderPath());

            String s3Key = PathUtils.buildS3Key(
                    request.getDestinationPrefix() != null
                            ? request.getDestinationPrefix() : "",
                    relativePath
            );

            log.info("  Migrating [{}/{}] {} → s3://{}/{}",
                    success.get() + failed.get() + skipped.get() + 1,
                    allFiles.size(),
                    item.getName(),
                    request.getDestinationBucket(),
                    s3Key);

            FileMigrationRecord record = migrateOneFileOneDriveToS3(
                    item,
                    request.getDestinationBucket(),
                    s3Key,
                    fileStart
            );

            records.add(record);

            switch (record.getStatus()) {
                case "SUCCESS" -> success.incrementAndGet();
                case "FAILED"  -> failed.incrementAndGet();
                case "SKIPPED" -> skipped.incrementAndGet();
            }
        }


        Duration total  = Duration.between(migrationStart, Instant.now());
        String   status = determineOverallStatus(success.get(), failed.get(), allFiles.size());

        log.info("━━━ OneDrive → S3 migration complete ━━━");
        log.info("  Total: {} | Success: {} | Failed: {} | Skipped: {} | Duration: {}",
                allFiles.size(), success.get(), failed.get(), skipped.get(),
                formatDuration(total));

        return MigrationResultResponse.builder()
                .totalFiles(allFiles.size())
                .successCount(success.get())
                .failedCount(failed.get())
                .skippedCount(skipped.get())
                .duration(formatDuration(total))
                .status(status)
                .fileResults(records)
                .build();
    }


    private FileMigrationRecord migrateOneFileOneDriveToS3(DriveItem item,
                                                           String destinationBucket,
                                                           String s3Key,
                                                           Instant fileStart) {
        String itemId   = item.getId();
        long   fileSize = item.getSize() != null ? item.getSize() : 0L;

        try {

            String contentType = (item.getFile() != null
                    && item.getFile().getMimeType() != null)
                    ? item.getFile().getMimeType()
                    : "application/octet-stream";

            if (fileSize > 4L * 1024 * 1024) {

                log.debug("  Large file ({}MB), streaming to S3",
                        fileSize / (1024 * 1024));

                try (InputStream odStream = graphClient.downloadFileById(itemId)) {
                    awsS3Client.uploadObjectFromStream(
                            destinationBucket,
                            s3Key,
                            odStream,
                            fileSize,
                            contentType
                    );
                }
            } else {

                try (InputStream odStream = graphClient.downloadFileById(itemId)) {
                    byte[] content = odStream.readAllBytes();
                    awsS3Client.uploadObject(
                            destinationBucket, s3Key, content, contentType);
                }
            }

            Duration fileDuration = Duration.between(fileStart, Instant.now());
            log.debug("  ✓ {} migrated in {}", item.getName(), formatDuration(fileDuration));

            return FileMigrationRecord.builder()
                    .sourcePath("onedrive:/" + item.getName())
                    .destinationPath("s3://" + destinationBucket + "/" + s3Key)
                    .sizeBytes(fileSize)
                    .status("SUCCESS")
                    .duration(formatDuration(fileDuration))
                    .build();

        } catch (Exception e) {
            log.error("  ✗ Failed to migrate {}: {}", item.getName(), e.getMessage());
            return FileMigrationRecord.builder()
                    .sourcePath("onedrive:/" + item.getName())
                    .destinationPath("s3://" + destinationBucket + "/" + s3Key)
                    .sizeBytes(fileSize)
                    .status("FAILED")
                    .errorMessage(e.getMessage())
                    .duration(formatDuration(Duration.between(fileStart, Instant.now())))
                    .build();
        }
    }


    private String extractOneDriveRelativePath(DriveItem item, String sourceFolderPath) {
        String fullPath = item.getName(); // fallback

        if (item.getParentReference() != null
                && item.getParentReference().getPath() != null) {
            String parentPath = item.getParentReference().getPath();


            if (parentPath.contains(":")) {
                parentPath = parentPath.substring(parentPath.indexOf(':') + 1);
            }


            if (parentPath.startsWith("/")) {
                parentPath = parentPath.substring(1);
            }

            fullPath = parentPath.isEmpty()
                    ? item.getName()
                    : parentPath + "/" + item.getName();
        }


        return PathUtils.getRelativePath(fullPath,
                sourceFolderPath != null ? sourceFolderPath + "/" : "");
    }


    private String determineOverallStatus(int success, int failed, int total) {
        if (failed == 0)            return "COMPLETED";
        if (success == 0)           return "FAILED";
        return "COMPLETED_WITH_ERRORS";
    }

    private MigrationResultResponse buildEmptyResult(String message) {
        log.warn(message);
        return MigrationResultResponse.builder()
                .totalFiles(0)
                .successCount(0)
                .failedCount(0)
                .skippedCount(0)
                .duration("0 seconds")
                .status("COMPLETED")
                .fileResults(List.of())
                .build();
    }


    private String formatDuration(Duration d) {
        long totalSeconds = d.getSeconds();
        if (totalSeconds < 60) {
            return totalSeconds + " sec";
        }
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return minutes + " min " + seconds + " sec";
    }
}
