package com.buddy.opportunity.service.external;

import com.buddy.opportunity.entity.Opportunity;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class HimalayasAdapterTest {

    private HimalayasAdapter adapter;
    private ObjectMapper mapper;

    @BeforeEach
    void setUp() {
        adapter = new HimalayasAdapter();
        mapper = new ObjectMapper();
    }

    private JsonNode validJob() {
        return mapper.readTree("""
                {
                    "guid": "https://himalayas.app/companies/example/jobs/java-backend-intern",
                    "title": "Java Backend Intern",
                    "companyName": "Example Technologies",
                    "description": "<p>Build <b>Java APIs</b></p>",
                    "excerpt": "Build Java APIs",
                    "employmentType": "Full Time",
                    "locationRestrictions": ["India", "Nepal"],
                    "applicationLink": "https://himalayas.app/companies/example/jobs/java-backend-intern?utm_source=api",
                    "expiryDate": 1893456000
                }
                """);
    }

    @Test
    void mapToOpportunity_ValidJob_MapsFields() {
        Opportunity result = adapter.mapToOpportunity(validJob());

        assertEquals("HIMALAYAS", result.getSource());
        assertEquals(
                "https://himalayas.app/companies/example/jobs/java-backend-intern",
                result.getSourceId());
        assertEquals("Java Backend Intern", result.getTitle());
        assertEquals("Example Technologies", result.getOrganization());
        assertEquals("Build Java APIs", result.getDescription());
        assertEquals("JOB", result.getOpportunityType());
        assertEquals("REMOTE", result.getWorkMode());
        assertEquals("India, Nepal", result.getLocation());
        assertEquals(
                "https://himalayas.app/companies/example/jobs/java-backend-intern?utm_source=api",
                result.getApplicationUrl());
        assertEquals(
                LocalDateTime.ofInstant(
                        Instant.ofEpochSecond(1893456000L), ZoneOffset.UTC),
                result.getDeadline());
        assertTrue(result.isActive());
        assertNotNull(result.getLastRefreshedAt());
    }

    @Test
    void mapToOpportunity_Contractor_MapsToJob() {
        JsonNode job = mapper.readTree(validJob().toString()
                .replace("Full Time", "Contractor"));

        assertEquals("JOB",
                adapter.mapToOpportunity(job).getOpportunityType());
    }

    @Test
    void mapToOpportunity_Internship_MapsToInternship() {
        JsonNode job = mapper.readTree(validJob().toString()
                .replace("Full Time", "Internship"));

        assertEquals("INTERNSHIP",
                adapter.mapToOpportunity(job).getOpportunityType());
    }

    @Test
    void mapToOpportunity_Temporary_MapsToOther() {
        JsonNode job = mapper.readTree(validJob().toString()
                .replace("Full Time", "Temporary"));

        assertEquals("OTHER",
                adapter.mapToOpportunity(job).getOpportunityType());
    }

    @Test
    void mapToOpportunity_ExpiredJob_ThrowsException() {
        JsonNode job = mapper.readTree(validJob().toString()
                .replace("1893456000", "946684800"));

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(job));
    }

    @Test
    void mapToOpportunity_InvalidGuidHost_ThrowsException() {
        JsonNode job = mapper.readTree(validJob().toString()
                .replace("https://himalayas.app/",
                        "https://evil.example/"));

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(job));
    }

    @Test
    void mapToOpportunity_NonHttpsApplicationLink_ThrowsException() {
        JsonNode job = mapper.readTree(validJob().toString()
                .replace("https://himalayas.app/companies/example/jobs/java-backend-intern?utm_source=api",
                        "http://example.com/apply"));

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(job));
    }

    @Test
    void mapToOpportunity_MissingRequiredTitle_ThrowsException() {
        ObjectNode job = (ObjectNode) validJob();
        job.remove("title");

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(job));
    }

    @Test
    void mapToOpportunity_NullJob_ThrowsException() {
        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(null));
    }

    @Test
    void mapToOpportunity_MissingExpiry_LeavesDeadlineNull() {
        ObjectNode job = (ObjectNode) validJob();
        job.remove("expiryDate");

        assertNull(adapter.mapToOpportunity(job).getDeadline());
    }

    @Test
    void mapToOpportunity_InvalidExpiry_ThrowsException() {
        ObjectNode job = (ObjectNode) validJob();
        job.put("expiryDate", "invalid");

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(job));
    }}
