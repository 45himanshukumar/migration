package com.poc.migration_poc.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailMigrationDto {
    private String          messageId;
    private String          subject;
    private String          fromAddress;
    private String          fromName;
    private List<String> toAddresses;
    private List<String>    ccAddresses;
    private List<String>    bccAddresses;
    private OffsetDateTime receivedDateTime;
    private OffsetDateTime  sentDateTime;
    private String          bodyHtml;
    private String          bodyText;
    private boolean         isRead;
    private String          importance;
    private String          folderName;


    private List<AttachmentDto> attachments;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttachmentDto {
        private String name;
        private String contentType;
        private byte[] contentBytes;
        private Long   sizeBytes;
        private boolean isInline;
        private String  contentId;
    }
}
