package com.buddy.config;

import jakarta.servlet.MultipartConfigElement;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QuestionBankUploadConfig {

    private static final long MAX_FILE_SIZE = 10L * 1024L * 1024L;
    private static final long MAX_REQUEST_SIZE = 11L * 1024L * 1024L;

    @Bean
    public MultipartConfigElement multipartConfigElement() {
        return new MultipartConfigElement(
                "",
                MAX_FILE_SIZE,
                MAX_REQUEST_SIZE,
                0
        );
    }
}