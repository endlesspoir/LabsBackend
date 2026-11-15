package com.marketplace.backend.service.impl;

import com.amazonaws.services.s3.AmazonS3Client;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.marketplace.backend.exception.BadRequestException;
import com.marketplace.backend.exception.FileStorageException;
import com.marketplace.backend.service.ProductImageStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class S3ProductImageStorageService implements ProductImageStorageService {

    private final AmazonS3Client amazonS3Client;
    private final String amazonBucket;

    @Value("${amazon.public-base-url}")
    private String publicBaseUrl;

    @Override
    public List<String> uploadImages(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new BadRequestException("At least one image file is required");
        }
        return files.stream().map(this::upload).toList();
    }

    @Override
    public String uploadBytes(String key, byte[] content, String contentType) {
        ensureBucketExists();

        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentType(contentType);
        meta.setContentLength(content.length);

        amazonS3Client.putObject(amazonBucket, key, new ByteArrayInputStream(content), meta);
        return buildPublicUrl(key);
    }

    private String upload(MultipartFile file) {
        ensureBucketExists();

        String key = "products/" + UUID.randomUUID() + "-" + objectName(file);
        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentType(file.getContentType());
        meta.setContentLength(file.getSize());

        try {
            amazonS3Client.putObject(amazonBucket, key, file.getInputStream(), meta);
        } catch (IOException ex) {
            throw new FileStorageException("Failed to upload product image to S3/MinIO: " + key + " (" + ex.getMessage() + ")");
        }

        return buildPublicUrl(key);
    }

    private void ensureBucketExists() {
        if (!amazonS3Client.doesBucketExistV2(amazonBucket)) {
            amazonS3Client.createBucket(amazonBucket);
        }
        amazonS3Client.setBucketPolicy(amazonBucket, publicReadPolicy());
    }

    private String publicReadPolicy() {
        return """
                {
                  "Version": "2012-10-17",
                  "Statement": [{
                    "Effect": "Allow",
                    "Principal": {"AWS": ["*"]},
                    "Action": ["s3:GetObject"],
                    "Resource": ["arn:aws:s3:::%s/*"]
                  }]
                }
                """.formatted(amazonBucket);
    }

    private String buildPublicUrl(String key) {
        if (publicBaseUrl == null || publicBaseUrl.isBlank()) {
            return amazonS3Client.getUrl(amazonBucket, key).toString();
        }
        String base = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
        return base + "/" + amazonBucket + "/" + key;
    }

    private String objectName(MultipartFile file) {
        String originalName = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();
        String safeName = originalName.replaceAll("[^A-Za-z0-9._-]", "_");
        return UUID.randomUUID() + "-" + safeName;
    }
}
