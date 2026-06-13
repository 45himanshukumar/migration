package com.poc.migration_poc.mapper;


import com.microsoft.graph.models.*;
import com.poc.migration_poc.dto.EmailMigrationDto;
import com.poc.migration_poc.dto.response.EmailRecord;


import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class EmailMapper {

    public EmailMigrationDto toEmailMigrationDto(Message message,
                                                 List<Attachment> attachments,
                                                 String folderName) {
        String fromAddress = null, fromName = null;
        if (message.getFrom() != null
                && message.getFrom().getEmailAddress() != null) {
            fromAddress = message.getFrom().getEmailAddress().getAddress();
            fromName    = message.getFrom().getEmailAddress().getName();
        }

        String bodyHtml = null, bodyText = null;
        if (message.getBody() != null) {
            String content = message.getBody().getContent();
            if (BodyType.Html.equals(message.getBody().getContentType())) {
                bodyHtml = content;
            } else {
                bodyText = content;
            }
        }

        List<EmailMigrationDto.AttachmentDto> attachmentDtos =
                attachments == null
                        ? Collections.emptyList()
                        : attachments.stream()
                        .filter(a -> a instanceof FileAttachment)
                        .map(a -> toAttachmentDto((FileAttachment) a))
                        .collect(Collectors.toList());

        return EmailMigrationDto.builder()
                .messageId(message.getId())
                .subject(message.getSubject())
                .fromAddress(fromAddress)
                .fromName(fromName)
                .toAddresses(extractAddresses(message.getToRecipients()))
                .ccAddresses(extractAddresses(message.getCcRecipients()))
                .bccAddresses(extractAddresses(message.getBccRecipients()))
                .receivedDateTime(message.getReceivedDateTime())
                .sentDateTime(message.getSentDateTime())
                .bodyHtml(bodyHtml)
                .bodyText(bodyText)
                .isRead(Boolean.TRUE.equals(message.getIsRead()))
                .importance(message.getImportance() != null
                        ? message.getImportance().toString().toLowerCase()
                        : "normal")
                .folderName(folderName)
                .attachments(attachmentDtos)
                .build();
    }

    private EmailMigrationDto.AttachmentDto toAttachmentDto(FileAttachment fa) {
        return EmailMigrationDto.AttachmentDto.builder()
                .name(fa.getName())
                .contentType(fa.getContentType())
                .contentBytes(fa.getContentBytes() != null
                        ? fa.getContentBytes() : new byte[0])
                .sizeBytes(fa.getSize() != null
                        ? fa.getSize().longValue() : 0L)
                .isInline(Boolean.TRUE.equals(fa.getIsInline()))
                .contentId(fa.getContentId())
                .build();
    }

    private List<String> extractAddresses(List<Recipient> recipients) {
        if (recipients == null) return Collections.emptyList();
        return recipients.stream()
                .filter(r -> r.getEmailAddress() != null)
                .map(r -> r.getEmailAddress().getAddress())
                .filter(a -> a != null && !a.isBlank())
                .collect(Collectors.toList());
    }



    public EmailRecord toSuccessEmailRecord(Message msg,
                                            int attachmentCount,
                                            String gmailMessageId) {
        return EmailRecord.builder()
                .subject(msg.getSubject())
                .sender(msg.getFrom() != null
                        && msg.getFrom().getEmailAddress() != null
                        ? msg.getFrom().getEmailAddress().getAddress()
                        : "unknown")
                .receivedDate(msg.getReceivedDateTime() != null
                        ? msg.getReceivedDateTime().toString() : null)
                .attachmentCount(attachmentCount)
                .status("SUCCESS")
                .gmailMessageId(gmailMessageId)
                .build();
    }

    public EmailRecord toFailedEmailRecord(Message msg, String errorMessage) {
        return EmailRecord.builder()
                .subject(msg.getSubject() != null
                        ? msg.getSubject() : "(no subject)")
                .sender(msg.getFrom() != null
                        && msg.getFrom().getEmailAddress() != null
                        ? msg.getFrom().getEmailAddress().getAddress()
                        : "unknown")
                .status("FAILED")
                .errorMessage(errorMessage)
                .build();
    }
}
