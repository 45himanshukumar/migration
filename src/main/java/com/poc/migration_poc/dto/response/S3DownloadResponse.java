package com.poc.migration_poc.dto.response;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class S3DownloadResponse {
    private String   fileName;
    private String   contentType;
    private Long     sizeBytes;
    private byte[]   content;
}
