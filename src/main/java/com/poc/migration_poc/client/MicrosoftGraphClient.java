package com.poc.migration_poc.client;


import com.microsoft.graph.drives.item.items.item.createuploadsession.CreateUploadSessionPostRequestBody;
import com.microsoft.graph.models.*;
import com.microsoft.graph.serviceclient.GraphServiceClient;
import com.poc.migration_poc.exception.OneDriveException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
public class MicrosoftGraphClient {

    private final GraphServiceClient graphClient;
    private volatile String cachedDriveId;

    public MicrosoftGraphClient(GraphServiceClient graphClient) {
        this.graphClient = graphClient;
    }


    private String getDriveId() {
        if (cachedDriveId == null) {
            Drive drive = graphClient.me().drive().get();
            if (drive == null || drive.getId() == null) {
                throw new OneDriveException(
                        "Failed to resolve user's drive ID",
                        new IllegalStateException("Null drive"));
            }
            cachedDriveId = drive.getId();
            log.debug("Resolved user drive ID: {}", cachedDriveId);
        }
        return cachedDriveId;
    }


    public List<DriveItem> listChildren(String folderPath) {
        try {
            log.debug("Listing OneDrive children at path: {}", folderPath);

            DriveItemCollectionResponse response;
            String driveId = getDriveId();

            if (folderPath == null || folderPath.equals("/") || folderPath.isBlank()) {
                // Root level
                response = graphClient.drives().byDriveId(driveId)
                        .items().byDriveItemId("root")
                        .children().get();
            } else {

                response = graphClient.drives().byDriveId(driveId)
                        .items().byDriveItemId("root:/" + folderPath + ":")
                        .children()
                        .get();
            }

            List<DriveItem> items = new ArrayList<>();
            if (response != null && response.getValue() != null) {
                items.addAll(response.getValue());
            }

            log.debug("Found {} items at path: {}", items.size(), folderPath);
            return items;

        } catch (Exception e) {
            throw new OneDriveException(
                    "Failed to list OneDrive children at path '" + folderPath + "': " + e.getMessage(), e);
        }
    }


    public List<DriveItem> listAllFilesRecursively(String folderPath) {
        List<DriveItem> allFiles = new ArrayList<>();
        collectFilesRecursively(folderPath, allFiles);
        log.info("Total files found recursively under '{}': {}", folderPath, allFiles.size());
        return allFiles;
    }

    private void collectFilesRecursively(String path, List<DriveItem> collector) {
        List<DriveItem> children = listChildren(path);
        for (DriveItem item : children) {
            if (item.getFolder() != null) {

                String subPath = path.isBlank() ? item.getName() : path + "/" + item.getName();
                collectFilesRecursively(subPath, collector);
            } else {
                // It's a file — add to results
                collector.add(item);
            }
        }
    }

    // ── Download ───────────────────────────────────────────────────


    public InputStream downloadFileById(String itemId) {
        try {
            log.debug("Downloading OneDrive item by ID: {}", itemId);
            InputStream stream = graphClient.drives().byDriveId(getDriveId())
                    .items().byDriveItemId(itemId)
                    .content()
                    .get();

            if (stream == null) {
                throw new OneDriveException(
                        "Download returned null stream for itemId: " + itemId,
                        new IllegalStateException("Null stream"));
            }
            return stream;

        } catch (OneDriveException e) {
            throw e;
        } catch (Exception e) {
            throw new OneDriveException(
                    "Failed to download OneDrive item " + itemId + ": " + e.getMessage(), e);
        }
    }


    public InputStream downloadFileByPath(String filePath) {
        try {
            log.debug("Downloading OneDrive file by path: {}", filePath);
            InputStream stream = graphClient.drives().byDriveId(getDriveId())
                    .items().byDriveItemId("root:/" + filePath + ":")
                    .content()
                    .get();

            if (stream == null) {
                throw new OneDriveException(
                        "Download returned null stream for path: " + filePath,
                        new IllegalStateException("Null stream"));
            }
            return stream;

        } catch (OneDriveException e) {
            throw e;
        } catch (Exception e) {
            throw new OneDriveException(
                    "Failed to download OneDrive file at path '" + filePath + "': " + e.getMessage(), e);
        }
    }


    public DriveItem uploadSmallFile(String destinationPath, byte[] content) {
        try {
            log.debug("Uploading file to OneDrive path: {} ({} bytes)",
                    destinationPath, content.length);

            if (content.length > 4 * 1024 * 1024) {
                throw new OneDriveException(
                        "File exceeds 4 MB limit for simple upload. Use uploadLargeFile() instead.",
                        new IllegalArgumentException("File too large: " + content.length + " bytes"));
            }

            DriveItem result = graphClient.drives().byDriveId(getDriveId())
                    .items().byDriveItemId("root:/" + destinationPath + ":")
                    .content()
                    .put(new java.io.ByteArrayInputStream(content));

            log.debug("Upload complete. Item ID: {}",
                    result != null ? result.getId() : "null");

            return result;

        } catch (OneDriveException e) {
            throw e;
        } catch (Exception e) {
            throw new OneDriveException(
                    "Failed to upload file to '" + destinationPath + "': " + e.getMessage(), e);
        }
    }


    public DriveItem uploadLargeFile(String destinationPath, InputStream inputStream,
                                     long fileSizeBytes) {
        try {
            log.debug("Creating upload session for large file: {} ({} bytes)",
                    destinationPath, fileSizeBytes);


            CreateUploadSessionPostRequestBody sessionBody =
                    new CreateUploadSessionPostRequestBody();
            DriveItemUploadableProperties props = new DriveItemUploadableProperties();
            props.getAdditionalData().put("@microsoft.graph.conflictBehavior", "rename");
            sessionBody.setItem(props);

            UploadSession session = graphClient.drives().byDriveId(getDriveId())
                    .items().byDriveItemId("root:/" + destinationPath + ":")
                    .createUploadSession()
                    .post(sessionBody);

            if (session == null || session.getUploadUrl() == null) {
                throw new OneDriveException(
                        "Failed to create upload session for: " + destinationPath,
                        new IllegalStateException("Null session"));
            }


            int chunkSize = 4 * 1024 * 1024;
            byte[] buffer = new byte[chunkSize];
            long offset = 0;
            int bytesRead;
            DriveItem finalItem = null;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                byte[] chunk = bytesRead < chunkSize
                        ? java.util.Arrays.copyOf(buffer, bytesRead) : buffer;

                long rangeEnd = offset + bytesRead - 1;
                log.debug("Uploading chunk: bytes {}-{}/{}", offset, rangeEnd, fileSizeBytes);

                // PUT chunk to the session URL
                java.net.http.HttpClient httpClient = java.net.http.HttpClient.newHttpClient();
                java.net.http.HttpRequest chunkRequest = java.net.http.HttpRequest.newBuilder()
                        .uri(java.net.URI.create(session.getUploadUrl()))
                        .header("Content-Range",
                                "bytes " + offset + "-" + rangeEnd + "/" + fileSizeBytes)
                        .header("Content-Length", String.valueOf(bytesRead))
                        .PUT(java.net.http.HttpRequest.BodyPublishers.ofByteArray(chunk))
                        .build();

                httpClient.send(chunkRequest,
                        java.net.http.HttpResponse.BodyHandlers.discarding());

                offset += bytesRead;
            }

            log.info("Large file upload complete: {}", destinationPath);
            return finalItem;

        } catch (OneDriveException e) {
            throw e;
        } catch (Exception e) {
            throw new OneDriveException(
                    "Large file upload failed for '" + destinationPath + "': " + e.getMessage(), e);
        }
    }


    public DriveItem createFolder(String parentPath, String folderName) {
        try {
            log.debug("Creating OneDrive folder: parentPath={} folderName={}",
                    parentPath, folderName);

            DriveItem folderItem = new DriveItem();
            folderItem.setName(folderName);
            folderItem.setFolder(new Folder());
            folderItem.getAdditionalData().put(
                    "@microsoft.graph.conflictBehavior", "rename");

            String driveId = getDriveId();
            DriveItem created;
            if (parentPath == null || parentPath.isBlank() || parentPath.equals("/")) {
                created = graphClient.drives().byDriveId(driveId)
                        .items().byDriveItemId("root")
                        .children().post(folderItem);
            } else {
                created = graphClient.drives().byDriveId(driveId)
                        .items().byDriveItemId("root:/" + parentPath + ":")
                        .children()
                        .post(folderItem);
            }

            log.debug("Folder created: id={} name={}",
                    created != null ? created.getId() : "null", folderName);
            return created;

        } catch (Exception e) {
            throw new OneDriveException(
                    "Failed to create folder '" + folderName + "' in '" + parentPath + "': "
                            + e.getMessage(), e);
        }
    }

    public DriveItem getItemByPath(String itemPath) {
        try {
            return graphClient.drives().byDriveId(getDriveId())
                    .items().byDriveItemId("root:/" + itemPath + ":")
                    .get();
        } catch (Exception e) {
            throw new OneDriveException(
                    "Failed to get item at path '" + itemPath + "': " + e.getMessage(), e);
        }
    }
}
