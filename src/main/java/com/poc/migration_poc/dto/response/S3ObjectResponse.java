package com.poc.migration_poc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class S3ObjectResponse {
    private String key;
    private String bucketName;
    private Long   sizeBytes;
    private String lastModified;
    private String contentType;
    private String eTag;
}
