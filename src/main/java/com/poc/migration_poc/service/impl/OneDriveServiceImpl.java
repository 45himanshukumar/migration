package com.poc.migration_poc.service.impl;

import com.poc.migration_poc.client.MicrosoftGraphClient;
import com.poc.migration_poc.dto.request.OneDriveUploadRequest;
import com.poc.migration_poc.dto.response.OneDriveFolderResponse;
import com.poc.migration_poc.dto.response.OneDriveItemResponse;
import com.poc.migration_poc.exception.OneDriveException;
import com.poc.migration_poc.service.IOneDriveService;

import com.microsoft.graph.models.DriveItem;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Service
@Slf4j

public class OneDriveServiceImpl implements IOneDriveService {
    private final MicrosoftGraphClient graphClient;

    public OneDriveServiceImpl(MicrosoftGraphClient graphClient) {
        this.graphClient = graphClient;
    }



    @Override
    public OneDriveFolderResponse listFiles(String folderPath) {
        log.info("Listing OneDrive files at path: '{}'", folderPath);

        List<DriveItem> items = graphClient.listChildren(folderPath);
        List<OneDriveItemResponse> mapped = items.stream()
                .map(this::mapToItemResponse)
                .toList();

        return OneDriveFolderResponse.builder()
                .folderPath(folderPath)
                .totalItems(mapped.size())
                .items(mapped)
                .build();
    }



    @Override
    public List<OneDriveItemResponse> listAllFilesRecursively(String folderPath) {
        log.info("Recursively listing all files under: '{}'", folderPath);
        return graphClient.listAllFilesRecursively(folderPath)
                .stream()
                .map(this::mapToItemResponse)
                .toList();
    }



    @Override
    public byte[] downloadFile(String itemId) {
        log.info("Downloading OneDrive file: itemId={}", itemId);
        try (InputStream stream = graphClient.downloadFileById(itemId)) {
            byte[] content = stream.readAllBytes();
            log.info("Downloaded {} bytes for itemId={}", content.length, itemId);
            return content;
        } catch (IOException e) {
            throw new OneDriveException(
                    "Failed to read download stream for itemId " + itemId + ": " + e.getMessage(), e);
        }
    }



    @Override
    public OneDriveItemResponse uploadFile(OneDriveUploadRequest request) {
        log.info("Uploading file to OneDrive: path={}", request.getDestinationPath());

        try {
            byte[] fileBytes = request.getFile().getBytes();
            long   fileSize  = fileBytes.length;

            DriveItem result;
            if (fileSize > 4 * 1024 * 1024) {
                // Large file — use upload session
                log.debug("File is >4MB ({}bytes), using upload session", fileSize);
                result = graphClient.uploadLargeFile(
                        request.getDestinationPath(),
                        request.getFile().getInputStream(),
                        fileSize
                );
            } else {

                result = graphClient.uploadSmallFile(request.getDestinationPath(), fileBytes);
            }

            log.info("Upload successful to OneDrive path: {}", request.getDestinationPath());
            return result != null ? mapToItemResponse(result) : buildMinimalResponse(request);

        } catch (IOException e) {
            throw new OneDriveException(
                    "Failed to read file bytes for upload: " + e.getMessage(), e);
        }
    }



    @Override
    public OneDriveItemResponse createFolder(String parentPath, String folderName) {
        log.info("Creating OneDrive folder: parentPath='{}' name='{}'", parentPath, folderName);
        DriveItem created = graphClient.createFolder(parentPath, folderName);
        return created != null ? mapToItemResponse(created) : OneDriveItemResponse.builder()
                .name(folderName)
                .path(parentPath + "/" + folderName)
                .isFolder(true)
                .build();
    }


    private OneDriveItemResponse mapToItemResponse(DriveItem item) {
        boolean isFolder = item.getFolder() != null;

        String path = "";
        if (item.getParentReference() != null
                && item.getParentReference().getPath() != null) {

            String rawPath = item.getParentReference().getPath();
            path = rawPath.contains(":")
                    ? rawPath.substring(rawPath.indexOf(':') + 1) + "/" + item.getName()
                    : rawPath + "/" + item.getName();
        }

        String downloadUrl = null;
        if (item.getAdditionalData() != null) {
            Object dl = item.getAdditionalData()
                    .get("@microsoft.graph.downloadUrl");
            if (dl != null) downloadUrl = dl.toString();
        }

        return OneDriveItemResponse.builder()
                .id(item.getId())
                .name(item.getName())
                .path(path)
                .sizeBytes(item.getSize())
                .lastModified(item.getLastModifiedDateTime() != null
                        ? item.getLastModifiedDateTime().toString() : null)
                .mimeType(item.getFile() != null && item.getFile().getMimeType() != null
                        ? item.getFile().getMimeType() : null)
                .isFolder(isFolder)
                .webUrl(item.getWebUrl())
                .downloadUrl(downloadUrl)
                .build();
    }


    private OneDriveItemResponse buildMinimalResponse(OneDriveUploadRequest request) {
        return OneDriveItemResponse.builder()
                .name(request.getDestinationPath()
                        .substring(request.getDestinationPath().lastIndexOf('/') + 1))
                .path(request.getDestinationPath())
                .isFolder(false)
                .build();
    }
}
