package com.poc.migration_poc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MailMigrationRequest {

    @NotBlank(message = "Office 365 user ID or UPN is required")
    private String office365UserId;


    private List<String> foldersToMigrate;


    private boolean skipDuplicates = false;


    private int maxEmailsPerFolder = 0;
}
