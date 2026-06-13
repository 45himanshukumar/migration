package com.poc.migration_poc.dto.response;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MigrationResultResponse {
    private int    totalFiles;
    private int    successCount;
    private int    failedCount;
    private int    skippedCount;
    private String duration;
    private String status;


    private List<FileMigrationRecord> fileResults;
}
