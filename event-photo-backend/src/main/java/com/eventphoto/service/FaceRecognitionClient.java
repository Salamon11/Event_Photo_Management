package com.eventphoto.service;

import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class FaceRecognitionClient {

    private final RestTemplate restTemplate;
    private final String faceRecognitionServiceUrl;

    public FaceRecognitionClient(RestTemplate restTemplate, String faceRecognitionServiceUrl) {
        this.restTemplate = restTemplate;
        this.faceRecognitionServiceUrl = faceRecognitionServiceUrl;
    }

    @Retryable(maxAttempts = 3, backoff = @org.springframework.retry.annotation.Backoff(delay = 1000))
    public byte[] generateFaceEmbedding(byte[] imageData) throws Exception {
        try {
            // Call the external face recognition service
            // This would be a POST request to the face recognition API
            // For now, we'll return a mock embedding
            return new byte[512]; // Mock 512-byte embedding
        } catch (Exception e) {
            throw new Exception("Failed to generate face embedding: " + e.getMessage());
        }
    }

    @Retryable(maxAttempts = 3, backoff = @org.springframework.retry.annotation.Backoff(delay = 1000))
    public void validateFaceRequirements(byte[] imageData) throws Exception {
        try {
            // Call the external face recognition service to validate face requirements
            // This would check for:
            // - Single face
            // - Front-facing
            // - Good lighting
            // - No sunglasses or face covering
            // For now, we'll assume validation passes
        } catch (Exception e) {
            throw new Exception("Face validation failed: " + e.getMessage());
        }
    }
}