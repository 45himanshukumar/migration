package com.poc.migration_poc.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MigrationLog {

    private String        id;
    private String        migrationType;
    private String        status;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private int           totalItems;
    private int           successCount;
    private int           failedCount;
    private String        initiatedBy;
    private String        sourceLocation;
    private String        destinationLocation;
    private String        errorSummary;

    public long durationSeconds() {
        if (startedAt == null || completedAt == null) return 0;
        return java.time.Duration.between(startedAt, completedAt).getSeconds();
    }
}
