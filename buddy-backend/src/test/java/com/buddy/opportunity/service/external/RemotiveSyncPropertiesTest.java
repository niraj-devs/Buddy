package com.buddy.opportunity.service.external;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class RemotiveSyncPropertiesTest {

    @Autowired
    private RemotiveSyncProperties properties;

    @Test
    void defaultsAreBoundCorrectly() {
        assertAll(
                () -> assertFalse(properties.enabled()),
                () -> assertEquals("https://remotive.com", properties.baseUrl()),
                () -> assertEquals(Duration.ofSeconds(10), properties.timeout()),
                () -> assertEquals(4, properties.maxRequestsPerDay())
        );
    }
}