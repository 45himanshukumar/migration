package com.poc.migration_poc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class S3UploadRequest {
    @NotBlank(message = "Bucket name is required")
    private String bucketName;

    @NotBlank(message = "Object key is required")
    private String objectKey;

    private MultipartFile file;
}
