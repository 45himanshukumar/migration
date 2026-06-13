package com.poc.migration_poc.service;

import com.poc.migration_poc.dto.request.OneDriveToS3Request;
import com.poc.migration_poc.dto.request.S3ToOneDriveRequest;
import com.poc.migration_poc.dto.response.MigrationResultResponse;

public interface IMigrationService {
    MigrationResultResponse migrateS3ToOneDrive(S3ToOneDriveRequest request);
    MigrationResultResponse migrateOneDriveToS3(OneDriveToS3Request request);
}
