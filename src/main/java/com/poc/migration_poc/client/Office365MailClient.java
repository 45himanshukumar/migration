package com.poc.migration_poc.client;


import com.microsoft.graph.models.*;
import com.microsoft.graph.serviceclient.GraphServiceClient;
import com.microsoft.graph.users.item.mailfolders.item.messages.MessagesRequestBuilder;
import com.poc.migration_poc.exception.MigrationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Component
@Slf4j
public class Office365MailClient {
    private final GraphServiceClient graphClient;

    public Office365MailClient(GraphServiceClient graphClient) {
        this.graphClient = graphClient;
    }


    public List<MailFolder> listMailFolders(String userId) {
        try {
            log.debug("Fetching mail folders for user: {}", userId);

            MailFolderCollectionResponse response = graphClient
                    .users().byUserId(userId)
                    .mailFolders()
                    .get(config -> {
                        // includeHiddenFolders=true returns system folders too
                        config.queryParameters.includeHiddenFolders = "false";
                        config.queryParameters.top = 100;
                    });

            List<MailFolder> folders = new ArrayList<>();
            if (response != null && response.getValue() != null) {
                folders.addAll(response.getValue());
            }

            log.info("Found {} mail folders for user: {}", folders.size(), userId);
            return folders;

        } catch (Exception e) {
            throw new MigrationException(
                    "Failed to list mail folders for user " + userId + ": " + e.getMessage(),
                    "O365_FOLDER_LIST_ERROR", e);
        }
    }


    public List<Message> listMessages(String userId, String folderId,
                                      int maxResults) {
        try {
            log.debug("Fetching messages from folder: {} for user: {}", folderId, userId);

            List<Message> allMessages = new ArrayList<>();
            int pageSize = 50;

            MessageCollectionResponse response = graphClient
                    .users().byUserId(userId)
                    .mailFolders().byMailFolderId(folderId)
                    .messages()
                    .get(config -> {
                        config.queryParameters.top = pageSize;

                        config.queryParameters.select = new String[]{
                                "id", "subject", "from", "toRecipients",
                                "ccRecipients", "bccRecipients",
                                "receivedDateTime", "sentDateTime",
                                "isRead", "importance",
                                "hasAttachments", "bodyPreview"
                        };
                    });

            while (response != null && response.getValue() != null) {
                allMessages.addAll(response.getValue());


                if (maxResults > 0 && allMessages.size() >= maxResults) {
                    return allMessages.subList(0, Math.min(maxResults, allMessages.size()));
                }


                if (response.getOdataNextLink() != null) {
                    response = graphClient
                            .users().byUserId(userId)
                            .mailFolders().byMailFolderId(folderId)
                            .messages()
                            .withUrl(response.getOdataNextLink())
                            .get();
                } else {
                    break;
                }
            }

            log.debug("Fetched {} messages from folder: {}", allMessages.size(), folderId);
            return allMessages;

        } catch (Exception e) {
            throw new MigrationException(
                    "Failed to list messages in folder " + folderId + ": " + e.getMessage(),
                    "O365_MESSAGE_LIST_ERROR", e);
        }
    }


    public Message getMessageWithBody(String userId, String messageId) {
        try {
            return graphClient
                    .users().byUserId(userId)
                    .messages().byMessageId(messageId)
                    .get(config -> config.queryParameters.select = new String[]{
                            "id", "subject", "from", "toRecipients",
                            "ccRecipients", "bccRecipients",
                            "receivedDateTime", "sentDateTime",
                            "isRead", "importance", "body"
                    });
        } catch (Exception e) {
            throw new MigrationException(
                    "Failed to get message body for messageId " + messageId + ": " + e.getMessage(),
                    "O365_MESSAGE_GET_ERROR", e);
        }
    }


    public List<Attachment> getAttachments(String userId, String messageId) {
        try {
            log.debug("Fetching attachments for message: {}", messageId);

            AttachmentCollectionResponse response = graphClient
                    .users().byUserId(userId)
                    .messages().byMessageId(messageId)
                    .attachments()
                    .get();

            List<Attachment> attachments = new ArrayList<>();
            if (response != null && response.getValue() != null) {
                attachments.addAll(response.getValue());
            }

            log.debug("Found {} attachments for message: {}",
                    attachments.size(), messageId);
            return attachments;

        } catch (Exception e) {
            throw new MigrationException(
                    "Failed to get attachments for message " + messageId + ": " + e.getMessage(),
                    "O365_ATTACHMENT_ERROR", e);
        }
    }


    public byte[] decodeAttachmentBytes(FileAttachment attachment) {
        if (attachment.getContentBytes() == null) {
            return new byte[0];
        }

        return attachment.getContentBytes();
    }
}
