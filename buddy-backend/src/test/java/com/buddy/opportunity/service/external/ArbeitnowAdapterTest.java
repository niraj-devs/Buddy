package com.buddy.opportunity.service.external;

import com.buddy.opportunity.entity.Opportunity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ArbeitnowAdapterTest {

    private ArbeitnowAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ArbeitnowAdapter();
    }

    private ArbeitnowJobDto validJob() {
        ArbeitnowJobDto dto = new ArbeitnowJobDto();
        dto.setSlug("java-backend-intern");
        dto.setCompanyName("Example GmbH");
        dto.setTitle("Java Backend Intern");
        dto.setDescription("<p>Build <b>Java APIs</b></p>");
        dto.setRemote(true);
        dto.setUrl("https://www.arbeitnow.com/jobs/java-backend-intern");
        dto.setJobTypes(List.of("internship"));
        dto.setLocation("Remote");
        return dto;
    }

    @Test
    void mapToOpportunity_ValidJob_MapsFields() {
        Opportunity result = adapter.mapToOpportunity(validJob());

        assertEquals("ARBEITNOW", result.getSource());
        assertEquals("java-backend-intern", result.getSourceId());
        assertEquals("Java Backend Intern", result.getTitle());
        assertEquals("Example GmbH", result.getOrganization());
        assertEquals("Build Java APIs", result.getDescription());
        assertEquals("INTERNSHIP", result.getOpportunityType());
        assertEquals("REMOTE", result.getWorkMode());
        assertEquals("Remote", result.getLocation());
        assertEquals("https://www.arbeitnow.com/jobs/java-backend-intern",
                result.getApplicationUrl());
        assertNull(result.getDeadline());
        assertTrue(result.isActive());
        assertNotNull(result.getLastRefreshedAt());
    }

    @Test
    void mapToOpportunity_FullTime_MapsToJob() {
        ArbeitnowJobDto dto = validJob();
        dto.setJobTypes(List.of("full-time"));

        assertEquals("JOB", adapter.mapToOpportunity(dto).getOpportunityType());
    }

    @Test
    void mapToOpportunity_UnknownType_MapsToOther() {
        ArbeitnowJobDto dto = validJob();
        dto.setJobTypes(List.of("temporary"));

        assertEquals("OTHER", adapter.mapToOpportunity(dto).getOpportunityType());
    }

    @Test
    void mapToOpportunity_RemoteFalse_LeavesWorkModeNull() {
        ArbeitnowJobDto dto = validJob();
        dto.setRemote(false);

        assertNull(adapter.mapToOpportunity(dto).getWorkMode());
    }

    @Test
    void mapToOpportunity_NullDto_ThrowsException() {
        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(null));
    }

    @Test
    void mapToOpportunity_MissingRequiredFields_ThrowsException() {
        ArbeitnowJobDto dto = validJob();
        dto.setSlug(" ");

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dto));
    }

    @Test
    void mapToOpportunity_RejectsNonHttpsUrl() {
        ArbeitnowJobDto dto = validJob();
        dto.setUrl("http://www.arbeitnow.com/jobs/test");

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dto));
    }

    @Test
    void mapToOpportunity_RejectsForeignHost() {
        ArbeitnowJobDto dto = validJob();
        dto.setUrl("https://evil.example/jobs/test");

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dto));
    }

    @Test
    void mapToOpportunity_RejectsArbeitnowSubdomain() {
        ArbeitnowJobDto dto = validJob();
        dto.setUrl("https://evil.arbeitnow.com/jobs/test");

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dto));
    }

    @Test
    void mapToOpportunity_RejectsCredentials() {
        ArbeitnowJobDto dto = validJob();
        dto.setUrl("https://user:pass@www.arbeitnow.com/jobs/test");

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dto));
    }

    @Test
    void mapToOpportunity_RejectsOversizedTitle() {
        ArbeitnowJobDto dto = validJob();
        dto.setTitle("x".repeat(201));

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dto));
    }

    @Test
    void mapToOpportunity_RejectsOversizedSourceId() {
        ArbeitnowJobDto dto = validJob();
        dto.setSlug("x".repeat(101));

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dto));
    }

    @Test
    void mapToOpportunity_EmptyDescriptionMapsToNull() {
        ArbeitnowJobDto dto = validJob();
        dto.setDescription("   ");

        assertNull(adapter.mapToOpportunity(dto).getDescription());
    }
}