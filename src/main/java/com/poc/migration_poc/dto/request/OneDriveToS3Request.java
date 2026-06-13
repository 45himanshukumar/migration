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
public class OneDriveToS3Request {

    private String sourceFolderPath;

    @NotBlank(message = "Destination S3 bucket is required")
    private String destinationBucket;


    private String destinationPrefix;

    private boolean skipExisting = false;
}
