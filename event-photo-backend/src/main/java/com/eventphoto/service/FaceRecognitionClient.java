package com.eventphoto.service;

import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.util.Base64Utils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
            // Convert image data to base64
            String base64Image = Base64Utils.encodeToString(imageData);

            // Create request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("image_data", base64Image);

            // Create headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // Make the request
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
            String url = faceRecognitionServiceUrl + "/api/v1/generate-embedding";

            ResponseEntity<Map> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                Map.class
            );

            // Check if successful
            if (response.getBody() == null || !Boolean.TRUE.equals(response.getBody().get("success"))) {
                String message = response.getBody() != null ? (String) response.getBody().get("message") : "Unknown error";
                throw new Exception("Face embedding generation failed: " + message);
            }

            // Extract and return the embedding
            Object embeddingObj = response.getBody().get("embedding");
            if (embeddingObj instanceof java.util.List) {
                java.util.List<?> embeddingList = (java.util.List<?>) embeddingObj;
                byte[] embeddingBytes = new byte[embeddingList.size()];
                for (int i = 0; i < embeddingList.size(); i++) {
                    Object value = embeddingList.get(i);
                    if (value instanceof Double) {
                        embeddingBytes[i] = ((Double) value).byteValue();
                    } else if (value instanceof Integer) {
                        embeddingBytes[i] = ((Integer) value).byteValue();
                    }
                }
                return embeddingBytes;
            }

            throw new Exception("Invalid embedding format received from service");

        } catch (Exception e) {
            throw new Exception("Failed to generate face embedding: " + e.getMessage());
        }
    }

    @Retryable(maxAttempts = 3, backoff = @org.springframework.retry.annotation.Backoff(delay = 1000))
    public void validateFaceRequirements(byte[] imageData) throws Exception {
        try {
            // Create a multipart file from the image data
            MultipartFile multipartFile = new ByteArrayMultipartFile(imageData, "face_image.jpg");

            // Create headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            // Create request body
            org.springframework.util.LinkedMultiValueMap<String, Object> body = new org.springframework.util.LinkedMultiValueMap<>();
            body.add("file", multipartFile.getResource());

            // Make the request
            HttpEntity<org.springframework.util.LinkedMultiValueMap<String, Object>> requestEntity =
                new HttpEntity<>(body, headers);

            String url = faceRecognitionServiceUrl + "/api/v1/validate-face";

            ResponseEntity<Map> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                Map.class
            );

            // Check response
            if (response.getBody() == null || !Boolean.TRUE.equals(response.getBody().get("success"))) {
                String message = response.getBody() != null ? (String) response.getBody().get("message") : "Unknown error";
                throw new Exception("Face validation failed: " + message);
            }

            if (!Boolean.TRUE.equals(response.getBody().get("is_valid"))) {
                Object issuesObj = response.getBody().get("issues");
                String issuesMessage = "Face validation issues: ";
                if (issuesObj instanceof java.util.List) {
                    java.util.List<?> issuesList = (java.util.List<?>) issuesObj;
                    for (Object issue : issuesList) {
                        issuesMessage += issue.toString() + "; ";
                    }
                }
                throw new Exception(issuesMessage);
            }

        } catch (Exception e) {
            throw new Exception("Face validation failed: " + e.getMessage());
        }
    }

    @Retryable(maxAttempts = 3, backoff = @org.springframework.retry.annotation.Backoff(delay = 1000))
    public List<Map<String, Object>> batchProcessFaces(List<byte[]> imageDataList, Map<String, List<Double>> knownEmbeddings) throws Exception {
        try {
            // Convert images to base64
            List<String> base64Images = new ArrayList<>();
            for (byte[] imageData : imageDataList) {
                base64Images.add(Base64Utils.encodeToString(imageData));
            }

            // Create request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("files", base64Images);
            requestBody.put("known_embeddings", knownEmbeddings);

            // Create headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // Make the request
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);
            String url = faceRecognitionServiceUrl + "/api/v1/batch-process";

            ResponseEntity<Map> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                Map.class
            );

            // Check response
            if (response.getBody() == null || !Boolean.TRUE.equals(response.getBody().get("success"))) {
                String message = response.getBody() != null ? (String) response.getBody().get("message") : "Unknown error";
                throw new Exception("Batch face processing failed: " + message);
            }

            // Extract results
            Object resultsObj = response.getBody().get("results");
            if (resultsObj instanceof java.util.List) {
                return (List<Map<String, Object>>) resultsObj;
            }

            throw new Exception("Invalid results format received from service");

        } catch (Exception e) {
            throw new Exception("Batch face processing failed: " + e.getMessage());
        }
    }

    // Helper class to create MultipartFile from byte array
    private static class ByteArrayMultipartFile implements MultipartFile {
        private final byte[] content;
        private final String name;

        public ByteArrayMultipartFile(byte[] content, String name) {
            this.content = content;
            this.name = name;
        }

        @Override
        public String getName() {
            return "file";
        }

        @Override
        public String getOriginalFilename() {
            return name;
        }

        @Override
        public String getContentType() {
            return "image/jpeg";
        }

        @Override
        public boolean isEmpty() {
            return content == null || content.length == 0;
        }

        @Override
        public long getSize() {
            return content != null ? content.length : 0;
        }

        @Override
        public byte[] getBytes() {
            return content;
        }

        @Override
        public InputStream getInputStream() {
            return new ByteArrayInputStream(content);
        }

        @Override
        public void transferTo(File dest) {
            try (FileOutputStream fos = new FileOutputStream(dest)) {
                fos.write(content);
            } catch (IOException e) {
                throw new RuntimeException("Failed to transfer file", e);
            }
        }

        @Override
        public Resource getResource() {
            return new ByteArrayResource(content) {
                @Override
                public String getFilename() {
                    return name;
                }
            };
        }
    }
}
