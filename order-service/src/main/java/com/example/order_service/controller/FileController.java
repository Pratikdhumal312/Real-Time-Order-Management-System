package com.example.order_service.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/files")
public class FileController {
    @Autowired
    private S3Client s3Client;
    @Autowired
    private SnsClient snsClient;
    @Autowired
    private DynamoDbClient dynamoDbClient;

    private final String bucketName = "<YOUR_BUCKET_NAME>";
    private final String topicArn = "<YOUR_SNS_TOPIC_ARN>";
    private final String tableName = "<YOUR_DYNAMODB_TABLE>";

    @PostMapping("/upload")
    public ResponseEntity<String> uploadFile(@RequestParam("file") MultipartFile file) throws IOException {
        String key = file.getOriginalFilename();
        // Upload to S3
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();
        PutObjectResponse response = s3Client.putObject(putObjectRequest, RequestBody.fromBytes(file.getBytes()));
        // Store metadata in DynamoDB
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("fileName", AttributeValue.builder().s(key).build());
        item.put("size", AttributeValue.builder().n(String.valueOf(file.getSize())).build());
        dynamoDbClient.putItem(PutItemRequest.builder().tableName(tableName).item(item).build());
        // Send notification via SNS
        snsClient.publish(PublishRequest.builder().topicArn(topicArn).message("File uploaded: " + key).build());
        return ResponseEntity.ok("File uploaded successfully");
    }
}
