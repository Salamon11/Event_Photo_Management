package com.eventphoto.config;

import com.eventphoto.service.FaceRecognitionClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class FaceRecognitionConfig {

    @Value("${app.face-recognition.service-url:http://localhost:5000}")
    private String faceRecognitionServiceUrl;

    @Bean
    public FaceRecognitionClient faceRecognitionClient(RestTemplate restTemplate) {
        return new FaceRecognitionClient(restTemplate, faceRecognitionServiceUrl);
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}