package com.poc.migration_poc.service;

import com.poc.migration_poc.dto.request.MailMigrationRequest;
import com.poc.migration_poc.dto.response.EmailMigrationResultResponse;

public interface IEmailMigrationService {
    EmailMigrationResultResponse migrateO365ToGmail(MailMigrationRequest request);
}
