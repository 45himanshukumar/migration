package com.poc.migration_poc.service;

import com.poc.migration_poc.dto.request.OneDriveUploadRequest;
import com.poc.migration_poc.dto.response.OneDriveFolderResponse;
import com.poc.migration_poc.dto.response.OneDriveItemResponse;

import java.util.List;

public interface IOneDriveService {
    OneDriveFolderResponse listFiles(String folderPath);
    List<OneDriveItemResponse> listAllFilesRecursively(String folderPath);
    byte[]                     downloadFile(String itemId);
    OneDriveItemResponse       uploadFile(OneDriveUploadRequest request);
    OneDriveItemResponse       createFolder(String parentPath, String folderName);
}
