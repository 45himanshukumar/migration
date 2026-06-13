package com.poc.migration_poc.service;

import com.poc.migration_poc.dto.request.S3UploadRequest;
import com.poc.migration_poc.dto.response.S3BucketResponse;
import com.poc.migration_poc.dto.response.S3DownloadResponse;
import com.poc.migration_poc.dto.response.S3ObjectResponse;

import java.util.List;

public interface IS3Service {
    List<S3BucketResponse> listBuckets();
    List<S3ObjectResponse> listFiles(String bucketName, String prefix);
    S3DownloadResponse downloadFile(String bucketName, String key);
    S3ObjectResponse       uploadFile(S3UploadRequest request);
}
