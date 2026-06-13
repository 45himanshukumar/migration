package com.poc.migration_poc.controller;


import com.poc.migration_poc.constant.ApiConstants;

import com.poc.migration_poc.dto.request.MailMigrationRequest;
import com.poc.migration_poc.dto.request.OneDriveToS3Request;
import com.poc.migration_poc.dto.request.S3ToOneDriveRequest;
import com.poc.migration_poc.dto.response.ApiResponse;

import com.poc.migration_poc.dto.response.EmailMigrationResultResponse;
import com.poc.migration_poc.dto.response.MigrationResultResponse;

import com.poc.migration_poc.service.IEmailMigrationService;
import com.poc.migration_poc.service.IMigrationService;
import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiConstants.MIGRATION_BASE)
@Tag(name = "Migration",
        description = "Trigger cloud storage migrations between S3 and OneDrive")
@Slf4j
public class MigrationController {


    private final IMigrationService migrationService;

    public MigrationController(IMigrationService migrationService, IEmailMigrationService emailMigrationService) {
        this.migrationService = migrationService;
        this.emailMigrationService = emailMigrationService;
    }



    @PostMapping(ApiConstants.MIGRATION_S3_TO_OD)
    @Operation(
            summary = "Migrate files from Amazon S3 to Microsoft OneDrive",
            description = """
            Reads all files under the specified S3 bucket and prefix,
            then uploads them to OneDrive preserving the folder structure.

            - Files ≤ 4 MB are uploaded directly.
            - Files > 4 MB are streamed using an upload session.
            - One failed file does NOT stop the migration.
            - A per-file result report is returned.
            """
    )
    public ResponseEntity<ApiResponse<MigrationResultResponse>> s3ToOneDrive(
            @Valid @RequestBody S3ToOneDriveRequest request) {

        log.info("POST /api/migration/s3-to-onedrive | bucket={} prefix={} dest={}",
                request.getSourceBucket(),
                request.getSourcePrefix(),
                request.getDestinationFolder());

        MigrationResultResponse result = migrationService.migrateS3ToOneDrive(request);

        String message = buildSummaryMessage(result);
        return ResponseEntity.ok(ApiResponse.success(message, result));
    }



    @PostMapping(ApiConstants.MIGRATION_OD_TO_S3)
    @Operation(
            summary = "Migrate files from Microsoft OneDrive to Amazon S3",
            description = """
            Recursively reads all files under the specified OneDrive folder,
            then uploads them to S3 preserving the folder hierarchy as key prefixes.

            - Folder structure is preserved in S3 key paths.
            - MIME type is carried over from OneDrive metadata.
            - A per-file result report is returned.
            """
    )
    public ResponseEntity<ApiResponse<MigrationResultResponse>> oneDriveToS3(
            @Valid @RequestBody OneDriveToS3Request request) {

        log.info("POST /api/migration/onedrive-to-s3 | source={} dest=s3://{}/{}",
                request.getSourceFolderPath(),
                request.getDestinationBucket(),
                request.getDestinationPrefix());

        MigrationResultResponse result = migrationService.migrateOneDriveToS3(request);

        String message = buildSummaryMessage(result);
        return ResponseEntity.ok(ApiResponse.success(message, result));
    }



    private String buildSummaryMessage(MigrationResultResponse result) {
        return String.format(
                "Migration %s — %d/%d files succeeded in %s",
                result.getStatus(),
                result.getSuccessCount(),
                result.getTotalFiles(),
                result.getDuration()
        );
    }

    private final IEmailMigrationService emailMigrationService;



    @PostMapping(ApiConstants.MIGRATION_O365_GMAIL)
    @Operation(
            summary = "Migrate Office 365 mailbox to Gmail",
            description = """
        Reads all mail folders from an Office 365 mailbox using
        Microsoft Graph API and imports them into Gmail using
        Gmail API.

        - Each O365 folder becomes a Gmail label.
        - Well-known folders (Inbox, Sent, Drafts) are mapped to
          Gmail system labels.
        - Custom folders become labels under Migrated/<FolderName>.
        - Emails are imported with full metadata and attachments.
        - One failed email does NOT stop the migration.
        """
    )
    public ResponseEntity<ApiResponse<EmailMigrationResultResponse>> o365ToGmail(
            @Valid @RequestBody MailMigrationRequest request) {

        log.info("POST /api/migration/o365-to-gmail | user={}",
                request.getOffice365UserId());

        EmailMigrationResultResponse result =
                emailMigrationService.migrateO365ToGmail(request);

        String message = String.format(
                "Email migration %s — %d/%d emails migrated across %d folders in %s",
                result.getStatus(),
                result.getMigratedCount(),
                result.getTotalEmails(),
                result.getTotalFolders(),
                result.getDuration()
        );

        return ResponseEntity.ok(ApiResponse.success(message, result));
    }
}
