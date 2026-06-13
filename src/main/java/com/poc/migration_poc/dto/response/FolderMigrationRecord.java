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
public class FolderMigrationRecord {
    private String              office365FolderName;
    private String              gmailLabelName;
    private String              gmailLabelId;
    private int                 totalEmails;
    private int                 migratedCount;
    private int                 failedCount;
    private List<EmailRecord> emailResults;
}
