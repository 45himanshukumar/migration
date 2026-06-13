package com.poc.migration_poc.mapper;

import com.poc.migration_poc.dto.response.FileMigrationRecord;
import com.poc.migration_poc.dto.response.OneDriveItemResponse;
import com.poc.migration_poc.dto.response.S3ObjectResponse;
import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.s3.model.S3Object;
import com.microsoft.graph.models.DriveItem;

@Component
public class FileMapper {

    public S3ObjectResponse toS3ObjectResponse(S3Object s3Object,
                                               String bucketName) {
        return S3ObjectResponse.builder()
                .key(s3Object.key())
                .bucketName(bucketName)
                .sizeBytes(s3Object.size())
                .lastModified(s3Object.lastModified() != null
                        ? s3Object.lastModified().toString() : "N/A")
                .eTag(s3Object.eTag())
                .build();
    }


    public OneDriveItemResponse toOneDriveItemResponse(DriveItem item) {
        boolean isFolder = item.getFolder() != null;

        String path = "";
        if (item.getParentReference() != null
                && item.getParentReference().getPath() != null) {
            String raw = item.getParentReference().getPath();
            path = raw.contains(":")
                    ? raw.substring(raw.indexOf(':') + 1) + "/" + item.getName()
                    : raw + "/" + item.getName();
        }

        String downloadUrl = null;
        if (item.getAdditionalData() != null) {
            Object dl = item.getAdditionalData()
                    .get("@microsoft.graph.downloadUrl");
            if (dl != null) downloadUrl = dl.toString();
        }

        return OneDriveItemResponse.builder()
                .id(item.getId())
                .name(item.getName())
                .path(path)
                .sizeBytes(item.getSize())
                .lastModified(item.getLastModifiedDateTime() != null
                        ? item.getLastModifiedDateTime().toString() : null)
                .mimeType(item.getFile() != null
                        && item.getFile().getMimeType() != null
                        ? item.getFile().getMimeType() : null)
                .isFolder(isFolder)
                .webUrl(item.getWebUrl())
                .downloadUrl(downloadUrl)
                .build();
    }


    public FileMigrationRecord toSuccessRecord(String sourcePath,
                                               String destinationPath,
                                               Long sizeBytes,
                                               String duration) {
        return FileMigrationRecord.builder()
                .sourcePath(sourcePath)
                .destinationPath(destinationPath)
                .sizeBytes(sizeBytes)
                .status("SUCCESS")
                .duration(duration)
                .build();
    }


    public FileMigrationRecord toFailedRecord(String sourcePath,
                                              String destinationPath,
                                              Long sizeBytes,
                                              String errorMessage,
                                              String duration) {
        return FileMigrationRecord.builder()
                .sourcePath(sourcePath)
                .destinationPath(destinationPath)
                .sizeBytes(sizeBytes)
                .status("FAILED")
                .errorMessage(errorMessage)
                .duration(duration)
                .build();
    }
}
