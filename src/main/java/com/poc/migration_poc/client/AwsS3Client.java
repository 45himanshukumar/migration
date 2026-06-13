package com.poc.migration_poc.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.InputStream;
import java.util.List;

@Component
@Slf4j
public class AwsS3Client {
    private final S3Client s3Client;

    public AwsS3Client(S3Client s3Client) {
        this.s3Client = s3Client;
    }


    public List<Bucket> listBuckets() {
        try {
            log.debug("Listing all S3 buckets");
            return s3Client.listBuckets().buckets();
        } catch (S3Exception e) {
            throw new com.poc.migration_poc.exception.S3Exception(
                    "Failed to list S3 buckets: " + e.getMessage(), e);
        }
    }


    public List<S3Object> listObjects(String bucketName, String prefix) {
        try {
            log.debug("Listing objects in bucket={} prefix={}", bucketName, prefix);

            ListObjectsV2Request request = ListObjectsV2Request.builder()
                    .bucket(bucketName)
                    .prefix(prefix)
                    .build();


            return s3Client.listObjectsV2Paginator(request)
                    .contents()
                    .stream()
                    .toList();

        } catch (S3Exception e) {
            throw new com.poc.migration_poc.exception.S3Exception(
                    "Failed to list objects in bucket " + bucketName + ": " + e.getMessage(), e);
        }
    }


    public ResponseBytes<GetObjectResponse> downloadObject(String bucketName, String key) {
        try {
            log.debug("Downloading S3 object: bucket={} key={}", bucketName, key);

            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            return s3Client.getObject(request, ResponseTransformer.toBytes());

        } catch (NoSuchKeyException e) {
            throw new com.poc.migration_poc.exception.S3Exception(
                    "Object not found: " + key + " in bucket " + bucketName, e);
        } catch (S3Exception e) {
            throw new com.poc.migration_poc.exception.S3Exception(
                    "Failed to download object " + key + ": " + e.getMessage(), e);
        }
    }


    public InputStream downloadObjectAsStream(String bucketName, String key) {
        try {
            log.debug("Streaming S3 object: bucket={} key={}", bucketName, key);

            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            return s3Client.getObject(request);

        } catch (NoSuchKeyException e) {
            throw new com.poc.migration_poc.exception.S3Exception(
                    "Object not found: " + key, e);
        } catch (S3Exception e) {
            throw new com.poc.migration_poc.exception.S3Exception(
                    "Stream download failed for " + key + ": " + e.getMessage(), e);
        }
    }




    public PutObjectResponse uploadObject(String bucketName, String key,
                                          byte[] content, String contentType) {
        try {
            log.debug("Uploading to S3: bucket={} key={} size={}bytes",
                    bucketName, key, content.length);

            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(contentType)
                    .contentLength((long) content.length)
                    .build();

            PutObjectResponse response = s3Client.putObject(request,
                    RequestBody.fromBytes(content));

            log.debug("Upload complete. ETag={}", response.eTag());
            return response;

        } catch (S3Exception e) {
            throw new com.poc.migration_poc.exception.S3Exception(
                    "Failed to upload object " + key + ": " + e.getMessage(), e);
        }
    }


    public PutObjectResponse uploadObjectFromStream(String bucketName, String key,
                                                    InputStream inputStream,
                                                    long contentLength,
                                                    String contentType) {
        try {
            log.debug("Stream-uploading to S3: bucket={} key={} contentLength={}",
                    bucketName, key, contentLength);

            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(contentType)
                    .contentLength(contentLength)
                    .build();

            return s3Client.putObject(request,
                    RequestBody.fromInputStream(inputStream, contentLength));

        } catch (S3Exception e) {
            throw new com.poc.migration_poc.exception.S3Exception(
                    "Stream upload failed for " + key + ": " + e.getMessage(), e);
        }
    }


    public HeadObjectResponse getObjectMetadata(String bucketName, String key) {
        try {
            HeadObjectRequest request = HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();
            return s3Client.headObject(request);
        } catch (NoSuchKeyException e) {
            throw new com.poc.migration_poc.exception.S3Exception(
                    "Object does not exist: " + key, e);
        }
    }
}
