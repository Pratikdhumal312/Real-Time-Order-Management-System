package com.example.order_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class S3Service {
    @Value("${aws.s3.bucket}")
    private String bucketName;
    @Value("${aws.accessKeyId}")
    private String accessKeyId;
    @Value("${aws.secretAccessKey}")
    private String secretAccessKey;
    @Value("${aws.region}")
    private String region;

    public String uploadFile(MultipartFile file) throws IOException {
        S3Client s3 = S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKeyId, secretAccessKey)))
                .build();
        String key = "invoices/" + UUID.randomUUID() + ".pdf";
        Path tempFile = Files.createTempFile("invoice", ".pdf");
        file.transferTo(tempFile);
        s3.putObject(PutObjectRequest.builder().bucket(bucketName).key(key).contentType("application/pdf").build(), tempFile);
        Files.delete(tempFile);
        return s3.utilities().getUrl(builder -> builder.bucket(bucketName).key(key)).toExternalForm();
    }
}
