package com.poc.migration_poc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailRecord {
    private String  subject;
    private String  sender;
    private String  receivedDate;
    private int     attachmentCount;
    private String  status;
    private String  errorMessage;
    private String  gmailMessageId;
}
