package com.poc.migration_poc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class S3ToOneDriveRequest {
    @NotBlank(message = "Source bucket name is required")
    private String sourceBucket;


    private String sourcePrefix;

    @NotBlank(message = "Destination folder name is required")
    private String destinationFolder;


    private boolean skipExisting = false;
}
