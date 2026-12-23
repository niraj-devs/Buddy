package com.buddy.academic.storage;

import jakarta.annotation.PreDestroy;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.net.URI;
import java.nio.file.NoSuchFileException;

@Component
@ConditionalOnProperty(
        prefix = "buddy.storage",
        name = "provider",
        havingValue = "r2"
)
public class R2QuestionBankFileStorage implements QuestionBankFileStorage {

    private final S3Client s3Client;
    private final String bucketName;

    public R2QuestionBankFileStorage(
            @Value("${R2_ACCOUNT_ID:}") String accountId,
            @Value("${R2_ACCESS_KEY_ID:}") String accessKeyId,
            @Value("${R2_SECRET_ACCESS_KEY:}") String secretAccessKey,
            @Value("${R2_BUCKET_NAME:}") String bucketName
    ) {
        if (accountId.isBlank()
                || accessKeyId.isBlank()
                || secretAccessKey.isBlank()
                || bucketName.isBlank()) {
            throw new IllegalStateException(
                    "R2 configuration is incomplete. Check the R2 environment variables."
            );
        }

        this.bucketName = bucketName;

        this.s3Client = S3Client.builder()
                .endpointOverride(URI.create(
                        "https://" + accountId + ".r2.cloudflarestorage.com"
                ))
                .region(Region.of("auto"))
                .credentialsProvider(
                        StaticCredentialsProvider.create(
                                AwsBasicCredentials.create(
                                        accessKeyId,
                                        secretAccessKey
                                )
                        )
                )
                .serviceConfiguration(
                        S3Configuration.builder()
                                .pathStyleAccessEnabled(true)
                                .chunkedEncodingEnabled(false)
                                .build()
                )
                .build();
    }

    @Override
    public void store(String key, byte[] content, String contentType)
            throws IOException {
        validateKey(key);

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(contentType)
                .contentLength((long) content.length)
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(content));
    }

    @Override
    public byte[] read(String key) throws IOException {
        validateKey(key);

        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        try {
            ResponseBytes<GetObjectResponse> response =
                    s3Client.getObjectAsBytes(request);

            return response.asByteArray();
        } catch (S3Exception exception) {
            if (exception.statusCode() == 404) {
                throw new NoSuchFileException(key);
            }
            throw exception;
        }
    }

    @Override
    public void delete(String key) throws IOException {
        validateKey(key);

        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        s3Client.deleteObject(request);
    }

    private void validateKey(String key) throws IOException {
        if (key == null || key.isBlank()
                || key.contains("/")
                || key.contains("\\")
                || key.equals(".")
                || key.equals("..")) {
            throw new IOException("Invalid object storage key");
        }
    }

    @PreDestroy
    public void close() {
        s3Client.close();
    }
}