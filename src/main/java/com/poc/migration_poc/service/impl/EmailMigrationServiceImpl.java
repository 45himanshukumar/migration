package com.poc.migration_poc.service.impl;

import com.poc.migration_poc.client.GoogleGmailClient;
import com.poc.migration_poc.client.Office365MailClient;
import com.poc.migration_poc.dto.EmailMigrationDto;
import com.poc.migration_poc.dto.request.MailMigrationRequest;
import com.poc.migration_poc.dto.response.EmailMigrationResultResponse;
import com.poc.migration_poc.dto.response.EmailRecord;
import com.poc.migration_poc.dto.response.FolderMigrationRecord;
import com.poc.migration_poc.service.IEmailMigrationService;
import com.microsoft.graph.models.*;
import com.poc.migration_poc.util.MimeMessageBuilder;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;


import java.util.List;


@Service
@Slf4j
public class EmailMigrationServiceImpl implements IEmailMigrationService {

    private final Office365MailClient office365Client;
    private final GoogleGmailClient gmailClient;
    private final MimeMessageBuilder mimeBuilder;

    public EmailMigrationServiceImpl(Office365MailClient office365Client,
                                     GoogleGmailClient gmailClient,
                                     MimeMessageBuilder mimeBuilder) {
        this.office365Client = office365Client;
        this.gmailClient     = gmailClient;
        this.mimeBuilder     = mimeBuilder;
    }
    @Override
    public EmailMigrationResultResponse migrateO365ToGmail(MailMigrationRequest request) {
    Instant migrationStart = Instant.now();

        log.info("━━━ Office 365 → Gmail migration started ━━━");
        log.info("  Source user : {}", request.getOffice365UserId());
        log.info("  Folders     : {}",
                request.getFoldersToMigrate() != null
                ? request.getFoldersToMigrate() : "ALL");


    Map<String, String> existingLabels = gmailClient.listExistingLabels();
        log.debug("Pre-loaded {} existing Gmail labels", existingLabels.size());


    List<MailFolder> allFolders = office365Client
            .listMailFolders(request.getOffice365UserId());


    List<MailFolder> foldersToProcess = filterFolders(
            allFolders, request.getFoldersToMigrate());

        log.info("Processing {} folder(s)", foldersToProcess.size());


    List<FolderMigrationRecord> folderRecords = new ArrayList<>();
    AtomicInteger totalEmails    = new AtomicInteger(0);
    AtomicInteger totalMigrated  = new AtomicInteger(0);
    AtomicInteger totalFailed    = new AtomicInteger(0);
    AtomicInteger totalSkipped   = new AtomicInteger(0);

        for (MailFolder folder : foldersToProcess) {
        log.info("  ▶ Processing folder: '{}'", folder.getDisplayName());

        FolderMigrationRecord folderRecord = processFolder(
                folder,
                request.getOffice365UserId(),
                request.getMaxEmailsPerFolder(),
                existingLabels
        );

        folderRecords.add(folderRecord);
        totalEmails.addAndGet(folderRecord.getTotalEmails());
        totalMigrated.addAndGet(folderRecord.getMigratedCount());
        totalFailed.addAndGet(folderRecord.getFailedCount());
    }


    Duration total  = Duration.between(migrationStart, Instant.now());
    String   status = determineStatus(totalMigrated.get(),
            totalFailed.get(), totalEmails.get());

        log.info("━━━ Office 365 → Gmail migration complete ━━━");
        log.info("  Folders: {} | Emails: {} | Migrated: {} | Failed: {} | Duration: {}",
                foldersToProcess.size(), totalEmails.get(),
                totalMigrated.get(), totalFailed.get(), formatDuration(total));

        return EmailMigrationResultResponse.builder()
                .totalFolders(foldersToProcess.size())
            .totalEmails(totalEmails.get())
            .migratedCount(totalMigrated.get())
            .failedCount(totalFailed.get())
            .skippedCount(totalSkipped.get())
            .duration(formatDuration(total))
            .status(status)
                .folderResults(folderRecords)
                .build();
}



private FolderMigrationRecord processFolder(MailFolder folder,
                                            String userId,
                                            int maxEmails,
                                            Map<String, String> existingLabels) {
    String folderName = folder.getDisplayName();
    int migrated = 0, failed = 0;
    List<EmailRecord> emailRecords = new ArrayList<>();


    String gmailLabelName = mapFolderToGmailLabel(folderName);
    String gmailLabelId   = gmailClient.getOrCreateLabel(
            gmailLabelName, existingLabels);

    log.info("    Folder '{}' → Gmail label '{}' (id={})",
            folderName, gmailLabelName, gmailLabelId);


    List<Message> messages = office365Client.listMessages(
            userId, folder.getId(), maxEmails);

    log.info("    Found {} messages in folder '{}'",
            messages.size(), folderName);


    for (int i = 0; i < messages.size(); i++) {
        Message msg = messages.get(i);
        log.debug("    Migrating email [{}/{}]: {}",
                i + 1, messages.size(),
                msg.getSubject() != null ? msg.getSubject() : "(no subject)");

        EmailRecord record = migrateOneEmail(
                msg, userId, folderName, gmailLabelId);
        emailRecords.add(record);

        if ("SUCCESS".equals(record.getStatus())) migrated++;
        else if ("FAILED".equals(record.getStatus()))  failed++;
    }

    return FolderMigrationRecord.builder()
            .office365FolderName(folderName)
            .gmailLabelName(gmailLabelName)
            .gmailLabelId(gmailLabelId)
            .totalEmails(messages.size())
            .migratedCount(migrated)
            .failedCount(failed)
            .emailResults(emailRecords)
            .build();
}



private EmailRecord migrateOneEmail(Message msg,
                                    String userId,
                                    String folderName,
                                    String gmailLabelId) {
    String subject = msg.getSubject() != null ? msg.getSubject() : "(no subject)";

    try {

        Message fullMessage = office365Client
                .getMessageWithBody(userId, msg.getId());


        List<Attachment> attachments = new ArrayList<>();
        if (Boolean.TRUE.equals(msg.getHasAttachments())) {
            attachments = office365Client
                    .getAttachments(userId, msg.getId());
        }


        EmailMigrationDto emailDto = convertToEmailDto(
                fullMessage, attachments, folderName);


        MimeMessage mimeMessage = mimeBuilder.build(emailDto);


        String gmailMessageId = gmailClient.importMessage(
                mimeMessage, List.of(gmailLabelId));

        log.debug("    ✓ Email migrated: '{}' → Gmail id={}",
                subject, gmailMessageId);

        return EmailRecord.builder()
                .subject(subject)
                .sender(extractSenderAddress(msg))
                .receivedDate(msg.getReceivedDateTime() != null
                        ? msg.getReceivedDateTime().toString() : null)
                .attachmentCount(attachments.size())
                .status("SUCCESS")
                .gmailMessageId(gmailMessageId)
                .build();

    } catch (Exception e) {
        log.error("    ✗ Failed to migrate email '{}': {}", subject, e.getMessage());
        return EmailRecord.builder()
                .subject(subject)
                .sender(extractSenderAddress(msg))
                .status("FAILED")
                .errorMessage(e.getMessage())
                .build();
    }
}



private EmailMigrationDto convertToEmailDto(Message msg,
                                            List<Attachment> attachments,
                                            String folderName) {
    // ── Extract recipients ─────────────────────────────────────
    List<String> toList = extractRecipientAddresses(msg.getToRecipients());
    List<String> ccList = extractRecipientAddresses(msg.getCcRecipients());
    List<String> bccList= extractRecipientAddresses(msg.getBccRecipients());

    // ── Extract body ───────────────────────────────────────────
    String bodyHtml = null, bodyText = null;
    if (msg.getBody() != null) {
        String content = msg.getBody().getContent();
        BodyType type  = msg.getBody().getContentType();

        if (BodyType.Html.equals(type)) {
            bodyHtml = content;
        } else {
            bodyText = content;
        }
    }


    List<EmailMigrationDto.AttachmentDto> attachmentDtos = attachments.stream()
            .filter(att -> att instanceof FileAttachment)
            .map(att -> convertAttachment((FileAttachment) att))
            .collect(Collectors.toList());


    String fromAddress = null, fromName = null;
    if (msg.getFrom() != null
            && msg.getFrom().getEmailAddress() != null) {
        fromAddress = msg.getFrom().getEmailAddress().getAddress();
        fromName    = msg.getFrom().getEmailAddress().getName();
    }

    return EmailMigrationDto.builder()
            .messageId(msg.getId())
            .subject(msg.getSubject())
            .fromAddress(fromAddress)
            .fromName(fromName)
            .toAddresses(toList)
            .ccAddresses(ccList)
            .bccAddresses(bccList)
            .receivedDateTime(msg.getReceivedDateTime())
            .sentDateTime(msg.getSentDateTime())
            .bodyHtml(bodyHtml)
            .bodyText(bodyText)
            .isRead(Boolean.TRUE.equals(msg.getIsRead()))
            .importance(msg.getImportance() != null
                    ? msg.getImportance().toString().toLowerCase() : "normal")
            .folderName(folderName)
            .attachments(attachmentDtos)
            .build();
}

private EmailMigrationDto.AttachmentDto convertAttachment(FileAttachment fa) {
    boolean isInline = Boolean.TRUE.equals(fa.getIsInline());
    return EmailMigrationDto.AttachmentDto.builder()
            .name(fa.getName())
            .contentType(fa.getContentType())
            .contentBytes(fa.getContentBytes() != null
                    ? fa.getContentBytes() : new byte[0])
            .sizeBytes(fa.getSize() != null ? fa.getSize().longValue() : 0L)
            .isInline(isInline)
            .contentId(fa.getContentId())
            .build();
}


private String mapFolderToGmailLabel(String o365FolderName) {
    return switch (o365FolderName.toLowerCase()) {
        case "inbox"         -> "INBOX";
        case "sent items"    -> "SENT";
        case "drafts"        -> "DRAFT";
        case "deleted items" -> "TRASH";
        case "junk email"    -> "SPAM";
        case "archive"       -> "Migrated/Archive";
        case "outbox"        -> "Migrated/Outbox";
        default              -> "Migrated/" + o365FolderName;
    };
}

private List<MailFolder> filterFolders(List<MailFolder> allFolders,
                                       List<String> requested) {
    if (requested == null || requested.isEmpty()) {
        return allFolders;
    }
    Set<String> requestedLower = requested.stream()
            .map(String::toLowerCase)
            .collect(Collectors.toSet());
    return allFolders.stream()
            .filter(f -> requestedLower.contains(
                    f.getDisplayName().toLowerCase()))
            .collect(Collectors.toList());
}

private List<String> extractRecipientAddresses(
        List<Recipient> recipients) {
    if (recipients == null) return List.of();
    return recipients.stream()
            .filter(r -> r.getEmailAddress() != null)
            .map(r -> r.getEmailAddress().getAddress())
            .filter(addr -> addr != null && !addr.isBlank())
            .collect(Collectors.toList());
}

private String extractSenderAddress(Message msg) {
    if (msg.getFrom() != null
            && msg.getFrom().getEmailAddress() != null) {
        return msg.getFrom().getEmailAddress().getAddress();
    }
    return "unknown";
}

private String determineStatus(int success, int failed, int total) {
    if (failed == 0)   return "COMPLETED";
    if (success == 0)  return "FAILED";
    return "COMPLETED_WITH_ERRORS";
}

private String formatDuration(Duration d) {
    long s = d.getSeconds();
    if (s < 60) return s + " sec";
    return (s / 60) + " min " + (s % 60) + " sec";
}

}
