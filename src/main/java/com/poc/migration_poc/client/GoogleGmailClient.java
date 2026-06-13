package com.poc.migration_poc.client;

import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.Label;
import com.google.api.services.gmail.model.ListLabelsResponse;
import com.google.api.services.gmail.model.Message;
import com.poc.migration_poc.exception.GmailException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@Slf4j
public class GoogleGmailClient {

    private static final String USER_ID = "me";

    private final Gmail gmailService;

    public GoogleGmailClient(Gmail gmailService) {
        this.gmailService = gmailService;
    }


    public Map<String, String> listExistingLabels() {
        try {
            ListLabelsResponse response = gmailService.users()
                    .labels()
                    .list(USER_ID)
                    .execute();

            // Build a name → id map for fast lookup
            Map<String, String> labelMap = new HashMap<>();
            if (response.getLabels() != null) {
                response.getLabels().forEach(label ->
                        labelMap.put(label.getName(), label.getId()));
            }

            log.debug("Found {} existing Gmail labels", labelMap.size());
            return labelMap;

        } catch (Exception e) {
            throw new GmailException(
                    "Failed to list Gmail labels: " + e.getMessage(), e);
        }
    }


    public String createLabel(String labelName) {
        try {
            log.debug("Creating Gmail label: {}", labelName);

            Label label = new Label()
                    .setName(labelName)
                    .setLabelListVisibility("labelShow")
                    .setMessageListVisibility("show");

            Label created = gmailService.users()
                    .labels()
                    .create(USER_ID, label)
                    .execute();

            log.info("Gmail label created: '{}' id={}", labelName, created.getId());
            return created.getId();

        } catch (Exception e) {
            throw new GmailException(
                    "Failed to create Gmail label '" + labelName + "': " + e.getMessage(), e);
        }
    }


    public String getOrCreateLabel(String labelName,
                                   Map<String, String> existingLabels) {
        if (existingLabels.containsKey(labelName)) {
            log.debug("Label already exists: '{}' id={}",
                    labelName, existingLabels.get(labelName));
            return existingLabels.get(labelName);
        }
        String newId = createLabel(labelName);
        existingLabels.put(labelName, newId);  // update cache
        return newId;
    }




    public String importMessage(MimeMessage mimeMessage, List<String> labelIds) {
        try {

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            mimeMessage.writeTo(buffer);
            byte[] rawBytes = buffer.toByteArray();


            String encodedEmail = Base64.getUrlEncoder()
                    .encodeToString(rawBytes);


            Message gmailMessage = new Message();
            gmailMessage.setRaw(encodedEmail);

            if (labelIds != null && !labelIds.isEmpty()) {
                gmailMessage.setLabelIds(labelIds);
            }


            Message inserted = gmailService.users()
                    .messages()
                    .gmailImport(USER_ID, gmailMessage)
                    .execute();

            log.debug("Message imported to Gmail, id={}", inserted.getId());
            return inserted.getId();

        } catch (Exception e) {
            throw new GmailException(
                    "Failed to import message to Gmail: " + e.getMessage(), e);
        }
    }
}
