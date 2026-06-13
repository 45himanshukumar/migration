package com.poc.migration_poc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OneDriveItemResponse {
    private String  id;
    private String  name;
    private String  path;
    private Long    sizeBytes;
    private String  lastModified;
    private String  mimeType;
    private boolean isFolder;
    private String  webUrl;
    private String  downloadUrl;
}
