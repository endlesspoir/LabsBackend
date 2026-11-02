package com.marketplace.backend.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ProductImageStorageService {

    List<String> uploadImages(List<MultipartFile> files);

    String uploadBytes(String key, byte[] content, String contentType);
}
