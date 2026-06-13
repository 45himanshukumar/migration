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
public class OneDriveUploadRequest {
    @NotBlank(message = "Destination path is required")
    private String destinationPath;

    private MultipartFile file;

    private String userId;
}
