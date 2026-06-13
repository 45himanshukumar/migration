package com.poc.migration_poc.dto.response;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileMigrationRecord {
    private String  sourcePath;
    private String  destinationPath;
    private Long    sizeBytes;
    private String  status;
    private String  errorMessage;
    private String  duration;
}
