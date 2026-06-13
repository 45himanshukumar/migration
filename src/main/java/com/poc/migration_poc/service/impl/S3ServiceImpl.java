package com.poc.migration_poc.service.impl;


import com.poc.migration_poc.client.AwsS3Client;
import com.poc.migration_poc.dto.request.S3UploadRequest;
import com.poc.migration_poc.dto.response.S3BucketResponse;
import com.poc.migration_poc.dto.response.S3DownloadResponse;
import com.poc.migration_poc.dto.response.S3ObjectResponse;
import com.poc.migration_poc.exception.S3Exception;
import com.poc.migration_poc.service.IS3Service;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.Bucket;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.IOException;
import java.util.List;

@Service
@Slf4j
public class S3ServiceImpl implements IS3Service {
    private final AwsS3Client awsS3Client;

    public S3ServiceImpl(AwsS3Client awsS3Client) {
        this.awsS3Client = awsS3Client;
    }



    @Override
    public List<S3BucketResponse> listBuckets() {
        log.info("Fetching all S3 buckets");

        List<Bucket> buckets = awsS3Client.listBuckets();

        log.info("Found {} buckets", buckets.size());

        return buckets.stream()
                .map(bucket -> S3BucketResponse.builder()
                        .name(bucket.name())
                        .creationDate(bucket.creationDate() != null
                                ? bucket.creationDate().toString() : "N/A")
                        .build())
                .toList();
    }



    @Override
    public List<S3ObjectResponse> listFiles(String bucketName, String prefix) {
        log.info("Listing files in bucket={} prefix='{}'", bucketName, prefix);


        String normalizedPrefix = StringUtils.hasText(prefix) ? prefix : "";

        List<S3Object> objects = awsS3Client.listObjects(bucketName, normalizedPrefix);

        log.info("Found {} objects in bucket={}", objects.size(), bucketName);

        return objects.stream()
                .map(obj -> S3ObjectResponse.builder()
                        .key(obj.key())
                        .bucketName(bucketName)
                        .sizeBytes(obj.size())
                        .lastModified(obj.lastModified() != null
                                ? obj.lastModified().toString() : "N/A")
                        .eTag(obj.eTag())
                        .build())
                .toList();
    }



    @Override
    public S3DownloadResponse downloadFile(String bucketName, String key) {
        log.info("Downloading file: bucket={} key={}", bucketName, key);

        ResponseBytes<GetObjectResponse> responseBytes =
                awsS3Client.downloadObject(bucketName, key);

        GetObjectResponse metadata = responseBytes.response();


        String fileName = key.contains("/")
                ? key.substring(key.lastIndexOf('/') + 1)
                : key;

        log.info("Download complete: {} ({} bytes)", fileName, responseBytes.asByteArray().length);

        return S3DownloadResponse.builder()
                .fileName(fileName)
                .contentType(metadata.contentType())
                .sizeBytes(metadata.contentLength())
                .content(responseBytes.asByteArray())
                .build();
    }



    @Override
    public S3ObjectResponse uploadFile(S3UploadRequest request) {
        log.info("Uploading file to S3: bucket={} key={}",
                request.getBucketName(), request.getObjectKey());

        try {
            byte[] fileBytes = request.getFile().getBytes();
            String contentType = request.getFile().getContentType() != null
                    ? request.getFile().getContentType()
                    : "application/octet-stream";

            awsS3Client.uploadObject(
                    request.getBucketName(),
                    request.getObjectKey(),
                    fileBytes,
                    contentType
            );

            log.info("Upload successful: {}/{}", request.getBucketName(), request.getObjectKey());


            return S3ObjectResponse.builder()
                    .key(request.getObjectKey())
                    .bucketName(request.getBucketName())
                    .sizeBytes((long) fileBytes.length)
                    .contentType(contentType)
                    .build();

        } catch (IOException e) {
            throw new S3Exception(
                    "Failed to read upload file bytes: " + e.getMessage(), e);
        }
    }
}
