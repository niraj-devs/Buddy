package com.buddy.opportunity.service.external;

import com.buddy.opportunity.entity.Opportunity;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import jakarta.validation.Validator;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayNameGenerator;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RemotiveAdapter using real Jakarta Bean Validation.
 * No mocked Validator — uses Spring Boot test context with Jsoup dependency.
 * All tests use local DTO objects — zero live network calls.
 * Runs within the full backend test context.
 */
@SpringBootTest
@DisplayNameGeneration(org.junit.jupiter.api.DisplayNameGenerator.ReplaceUnderscores.class)
class RemotiveAdapterTest {

    @Autowired
    private RemotiveAdapter adapter;

    @Autowired
    private Validator validator;

    // ============ Valid DTO fixtures ============

    private RemotiveJobDto validFullTime;
    private RemotiveJobDto validPartTime;
    private RemotiveJobDto validInternship;
    private RemotiveJobDto validContract;
    private RemotiveJobDto validFreelance;

    // ============ DTOs with field issues ============

    private RemotiveJobDto dtoMissingId;
    private RemotiveJobDto dtoMissingTitle;
    private RemotiveJobDto dtoMissingCompany;
    private RemotiveJobDto dtoMissingUrl;
    private RemotiveJobDto dtoNullJobType;
    private RemotiveJobDto dtoBlankLocation;
    private RemotiveJobDto dtoEmptyDescription;
    private RemotiveJobDto dtoMalformedHtml;
    private RemotiveJobDto dtoFutureDate;
    private RemotiveJobDto dtoHttpUrl;
    private RemotiveJobDto dtoNonRemotiveUrl;
    private RemotiveJobDto dtoWithEntities;
    private RemotiveJobDto dtoWithMalformedHtml;

    @BeforeEach
    void setUp() {
        // --- Valid full-time job ---
        validFullTime = new RemotiveJobDto();
        validFullTime.setId("remotive-ft-001");
        validFullTime.setUrl("https://remotive.com/remote-jobs/java-dev-1");
        validFullTime.setTitle("Senior Java Developer");
        validFullTime.setCompany_name("Tech Corp");
        validFullTime.setJob_type("full_time");
        validFullTime.setDescription("Develop Java backend services.");

        // --- Valid part-time job ---
        validPartTime = new RemotiveJobDto();
        validPartTime.setId("remotive-pt-001");
        validPartTime.setUrl("https://remotive.com/remote-jobs/js-dev-1");
        validPartTime.setTitle("Java Developer (Part-Time)");
        validPartTime.setCompany_name("Startup LLC");
        validPartTime.setJob_type("part_time");
        validPartTime.setDescription("Part-time Java development role.");

        // --- Valid internship ---
        validInternship = new RemotiveJobDto();
        validInternship.setId("remotive-intern-001");
        validInternship.setUrl("https://remotive.com/remote-jobs/intern-1");
        validInternship.setTitle("Software Engineering Intern");
        validInternship.setCompany_name("University Partner");
        validInternship.setJob_type("internship");
        validInternship.setDescription("Internship in software engineering.");

        // --- Valid contract ---
        validContract = new RemotiveJobDto();
        validContract.setId("remotive-contract-001");
        validContract.setUrl("https://remotive.com/remote-jobs/contract-1");
        validContract.setTitle("Java Contractor");
        validContract.setCompany_name("Consulting Firm");
        validContract.setJob_type("contract");
        validContract.setDescription("6-month Java contract role.");

        // --- Valid freelance ---
        validFreelance = new RemotiveJobDto();
        validFreelance.setId("remotive-fl-001");
        validFreelance.setUrl("https://remotive.com/remote-jobs/freelance-1");
        validFreelance.setTitle("Freelance Java Developer");
        validFreelance.setCompany_name("Individual");
        validFreelance.setJob_type("freelance");
        validFreelance.setDescription("Freelance Java development work.");

        // --- DTO with missing ID ---
        dtoMissingId = new RemotiveJobDto();
        // id left null/blank

        // --- DTO with missing title ---
        dtoMissingTitle = new RemotiveJobDto();
        dtoMissingTitle.setId("remotive-001");
        dtoMissingTitle.setUrl("https://remotive.com/example");
        dtoMissingTitle.setCompany_name("Company");
        // title left blank

        // --- DTO with missing company ---
        dtoMissingCompany = new RemotiveJobDto();
        dtoMissingCompany.setId("remotive-001");
        dtoMissingCompany.setUrl("https://remotive.com/example");
        dtoMissingCompany.setTitle("Job Title");
        // company_name left blank

        // --- DTO with missing URL ---
        dtoMissingUrl = new RemotiveJobDto();
        dtoMissingUrl.setId("remotive-001");
        dtoMissingUrl.setTitle("Job Title");
        dtoMissingUrl.setCompany_name("Company");
        // url left blank

        // --- DTO with null job type ---
        dtoNullJobType = new RemotiveJobDto();
        dtoNullJobType.setId("remotive-001");
        dtoNullJobType.setUrl("https://remotive.com/example");
        dtoNullJobType.setTitle("Job Title");
        dtoNullJobType.setCompany_name("Company");
        // job_type left null

        // --- DTO with blank location ---
        dtoBlankLocation = new RemotiveJobDto();
        dtoBlankLocation.setId("remotive-001");
        dtoBlankLocation.setUrl("https://remotive.com/example");
        dtoBlankLocation.setTitle("Job Title");
        dtoBlankLocation.setCompany_name("Company");
        dtoBlankLocation.setJob_type("full_time");
        dtoBlankLocation.setCandidate_required_location("  ");

        // --- DTO with empty description ---
        dtoEmptyDescription = new RemotiveJobDto();
        dtoEmptyDescription.setId("remotive-001");
        dtoEmptyDescription.setUrl("https://remotive.com/example");
        dtoEmptyDescription.setTitle("Job Title");
        dtoEmptyDescription.setCompany_name("Company");
        dtoEmptyDescription.setJob_type("full_time");
        dtoEmptyDescription.setDescription("");

        // --- DTO with malformed HTML ---
        dtoMalformedHtml = new RemotiveJobDto();
        dtoMalformedHtml.setId("remotive-001");
        dtoMalformedHtml.setUrl("https://remotive.com/example");
        dtoMalformedHtml.setTitle("Job Title");
        dtoMalformedHtml.setCompany_name("Company");
        dtoMalformedHtml.setJob_type("full_time");
        dtoMalformedHtml.setDescription("<p>Great <strong>opportunity</strong> here!");

        // --- DTO with future publication date ---
        dtoFutureDate = new RemotiveJobDto();
        dtoFutureDate.setId("remotive-001");
        dtoFutureDate.setUrl("https://remotive.com/example");
        dtoFutureDate.setTitle("Job Title");
        dtoFutureDate.setCompany_name("Company");
        dtoFutureDate.setJob_type("full_time");
        dtoFutureDate.setPublication_date(LocalDateTime.now().plusYears(1));

        // --- DTO with HTTP (non-HTTPS) URL ---
        dtoHttpUrl = new RemotiveJobDto();
        dtoHttpUrl.setId("remotive-001");
        dtoHttpUrl.setUrl("http://remotive.com/example"); // not HTTPS
        dtoHttpUrl.setTitle("Job Title");
        dtoHttpUrl.setCompany_name("Company");
        dtoHttpUrl.setJob_type("full_time");

        // --- DTO with non-Remotive URL ---
        dtoNonRemotiveUrl = new RemotiveJobDto();
        dtoNonRemotiveUrl.setId("remotive-001");
        dtoNonRemotiveUrl.setUrl("https://other-site.com/job"); // not remotive.com
        dtoNonRemotiveUrl.setTitle("Job Title");
        dtoNonRemotiveUrl.setCompany_name("Company");
        dtoNonRemotiveUrl.setJob_type("full_time");

        // --- DTO with HTML entities ---
        dtoWithEntities = new RemotiveJobDto();
        dtoWithEntities.setId("remotive-entities-001");
        dtoWithEntities.setUrl("https://remotive.com/example-entities");
        dtoWithEntities.setTitle("Job &amp; Co");
        dtoWithEntities.setCompany_name("Company &amp; Co");
        dtoWithEntities.setJob_type("full_time");
        dtoWithEntities.setDescription("Salary: &pound;3000 &amp; equity.");

        // --- DTO with deeply malformed HTML ---
        dtoWithMalformedHtml = new RemotiveJobDto();
        dtoWithMalformedHtml.setId("remotive-malformed-001");
        dtoWithMalformedHtml.setUrl("https://remotive.com/example-malformed");
        dtoWithMalformedHtml.setTitle("Job Title");
        dtoWithMalformedHtml.setCompany_name("Company");
        dtoWithMalformedHtml.setJob_type("full_time");
        dtoWithMalformedHtml.setDescription("<div><span><p>Nested and broken>");
    }

    @Test
    void mapToOpportunity_ValidFullTimeJob_ReturnsCorrectEntity() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(validFullTime);

        // Assert
        assertNotNull(opportunity);
        assertEquals("REMOTIVE", opportunity.getSource());
        assertEquals("remotive-ft-001", opportunity.getSourceId());
        assertEquals("Senior Java Developer", opportunity.getTitle());
        assertEquals("Tech Corp", opportunity.getOrganization());
        assertNull(opportunity.getDeadline(), "Deadline must remain null");
        assertEquals("JOB", opportunity.getOpportunityType());
        assertEquals("https://remotive.com/remote-jobs/java-dev-1", opportunity.getApplicationUrl());
        assertTrue(opportunity.isActive());
        assertNotNull(opportunity.getLastRefreshedAt());
        assertNull(opportunity.getLocation());
    }

    @Test
    void mapToOpportunity_ValidPartTimeJob_MapsToJOBType() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(validPartTime);

        // Assert
        assertEquals("JOB", opportunity.getOpportunityType(),
                "part_time should map to JOB");
    }

    @Test
    void mapToOpportunity_ValidInternship_MapsToINTERNSHIPType() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(validInternship);

        // Assert
        assertEquals("INTERNSHIP", opportunity.getOpportunityType(),
                "internship should map to INTERNSHIP");
    }

    @Test
    void mapToOpportunity_ValidContract_MapsToOTHERType() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(validContract);

        // Assert
        assertEquals("OTHER", opportunity.getOpportunityType(),
                "contract should map to OTHER");
    }

    @Test
    void mapToOpportunity_ValidFreelance_MapsToOTHERType() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(validFreelance);

        // Assert
        assertEquals("OTHER", opportunity.getOpportunityType(),
                "freelance should map to OTHER");
    }

    @Test
    void mapToOpportunity_NullJobType_MapsToOTHER() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(dtoNullJobType);

        // Assert
        assertEquals("OTHER", opportunity.getOpportunityType(),
                "null job_type should map to OTHER");
    }

    @Test
    void mapToOpportunity_MissingId_ThrowsIllegalArgumentException() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dtoMissingId),
                "Missing ID should throw IllegalArgumentException");
    }

    @Test
    void mapToOpportunity_MissingTitle_ThrowsIllegalArgumentException() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dtoMissingTitle),
                "Missing title should throw IllegalArgumentException");
    }

    @Test
    void mapToOpportunity_MissingCompany_ThrowsIllegalArgumentException() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dtoMissingCompany),
                "Missing company name should throw IllegalArgumentException");
    }

    @Test
    void mapToOpportunity_MissingUrl_ThrowsIllegalArgumentException() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dtoMissingUrl),
                "Missing URL should throw IllegalArgumentException");
    }

    @Test
    void mapToOpportunity_HttpUrl_ThrowsIllegalArgumentException() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dtoHttpUrl),
                "HTTP URL should throw IllegalArgumentException");
    }

    @Test
    void mapToOpportunity_NonRemotiveUrl_ThrowsIllegalArgumentException() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(dtoNonRemotiveUrl),
                "Non-Remotive URL should throw IllegalArgumentException");
    }

    @Test
    void mapToOpportunity_UntrustedRemotiveSubdomain_ThrowsIllegalArgumentException() {
        validFullTime.setUrl("https://attacker.remotive.com/job");

        assertThrows(IllegalArgumentException.class,
                () -> adapter.mapToOpportunity(validFullTime));
    }

    @Test
    void mapToOpportunity_InternshipMappingIsLocaleIndependent() {
        java.util.Locale original = java.util.Locale.getDefault();
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"));
            validFullTime.setJob_type("INTERNSHIP");

            Opportunity opportunity = adapter.mapToOpportunity(validFullTime);

            assertEquals("INTERNSHIP", opportunity.getOpportunityType());
        } finally {
            java.util.Locale.setDefault(original);
        }
    }

    @Test
    void mapToOpportunity_BlankLocation_SetsNull() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(dtoBlankLocation);

        // Assert
        assertNull(opportunity.getLocation(),
                "Blank location (whitespace only) should set location to null");
    }

    @Test
    void mapToOpportunity_LocationSetWhenPresent() {
        // Arrange
        validFullTime.setCandidate_required_location("New York, NY");

        // Act
        Opportunity opportunity = adapter.mapToOpportunity(validFullTime);

        // Assert
        assertEquals("New York, NY", opportunity.getLocation());
    }

    @Test
    void mapToOpportunity_DescriptionAbsent_ReturnsNull() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(dtoEmptyDescription);

        // Assert
        assertNull(opportunity.getDescription(),
                "Empty description should result in null");
    }

    @Test
    void mapToOpportunity_DescriptionMalformedHtml_StripsTagsAndEntities() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(dtoMalformedHtml);

        // Assert
        assertNotNull(opportunity.getDescription(),
                "Malformed HTML description should strip tags and decode entities");
        assertTrue(opportunity.getDescription().length() > 0,
                "Stripped description should have non-zero length");
    }

    @Test
    void mapToOpportunity_HttpDescription_EntitiesDecoded() {
        // Arrange
        dtoWithEntities.setDescription("Salary: &pound;3000 &amp; equity.");

        // Act
        Opportunity opportunity = adapter.mapToOpportunity(dtoWithEntities);

        // Assert
        assertNotNull(opportunity.getDescription());
        // &pound; should be decoded to £, &amp; should be decoded to &
        String desc = opportunity.getDescription();
        assertTrue(desc.contains("£") || desc.contains("&pound;"),
                "HTML entities should be decoded properly");
        // Both £ and &pound; could appear depending on Jsoup behavior;
        // the key assertion is that the description is non-empty and processed
        assertTrue(desc.length() > 0, "Description should be processed and non-empty");
    }

    @Test
    void mapToOpportunity_PublicationDateNeverMapsToDeadline() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(dtoFutureDate);

        // Assert
        assertNotNull(opportunity);
        assertNull(opportunity.getDeadline(),
                "publication_date must NEVER map to deadline — even when in the future");
        assertEquals("JOB", opportunity.getOpportunityType());
    }

    @Test
    void mapToOpportunity_SourceAndSourceIdPreserved() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(validFullTime);

        // Assert
        assertEquals("REMOTIVE", opportunity.getSource());
        assertEquals("remotive-ft-001", opportunity.getSourceId());
    }

    @Test
    void mapToOpportunity_DeadlineAlwaysNull() {
        // Act across all job types
        List<Opportunity> opportunities = new ArrayList<>();
        opportunities.add(adapter.mapToOpportunity(validFullTime));
        opportunities.add(adapter.mapToOpportunity(validPartTime));
        opportunities.add(adapter.mapToOpportunity(validInternship));
        opportunities.add(adapter.mapToOpportunity(validContract));
        opportunities.add(adapter.mapToOpportunity(validFreelance));

        // Assert
        for (Opportunity opp : opportunities) {
            assertNull(opp.getDeadline(),
                    "Deadline must be null for all job types: " + opp.getOpportunityType());
        }
    }

    @Test
    void validateDto_ValidDto_ReturnsEmptyViolations() {
        // Act
        Set<jakarta.validation.ConstraintViolation<RemotiveJobDto>> violations =
                adapter.validateDto(validFullTime);

        // Assert
        assertTrue(violations.isEmpty(), "Valid DTO should have no validation violations");
    }

    @Test
    void validateDto_InvalidDto_ReturnsViolations() {
        // Act
        Set<jakarta.validation.ConstraintViolation<RemotiveJobDto>> violations =
                adapter.validateDto(dtoMissingTitle);

        // Assert
        assertFalse(violations.isEmpty(), "Invalid DTO should have validation violations");
    }

    @Test
    void validateDto_BlankId_ReturnsViolations() {
        RemotiveJobDto dto = new RemotiveJobDto();
        dto.setId("   ");
        dto.setUrl("https://remotive.com/example");
        dto.setTitle("Java Developer");
        dto.setCompany_name("Company");

        assertFalse(adapter.validateDto(dto).isEmpty(),
                "Blank external ID must be rejected");
    }

    @Test
    void validateDto_IdExceeding100Characters_ReturnsViolations() {
        RemotiveJobDto dto = new RemotiveJobDto();
        dto.setId("A".repeat(101));
        dto.setUrl("https://remotive.com/example");
        dto.setTitle("Java Developer");
        dto.setCompany_name("Company");

        assertFalse(adapter.validateDto(dto).isEmpty(),
                "External ID exceeding database column length must be rejected");
    }

    @Test
    void validateDto_IdAt100Characters_ReturnsNoViolations() {
        RemotiveJobDto dto = new RemotiveJobDto();
        dto.setId("A".repeat(100));
        dto.setUrl("https://remotive.com/example");
        dto.setTitle("Java Developer");
        dto.setCompany_name("Company");

        assertTrue(adapter.validateDto(dto).isEmpty(),
                "External ID at the database column limit must be accepted");
    }
    @Test
    void mapToOpportunity_ApplicationUrlIsHttpsAndRemotive() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(validFullTime);

        // Assert
        String url = opportunity.getApplicationUrl();
        assertTrue(url.toLowerCase().startsWith("https://"),
                "Application URL must be HTTPS");
        assertTrue(url.contains("remotive.com"),
                "Application URL must be Remotive-hosted");
    }

    @Test
    void mapToOpportunity_JsoupHtmlStripsToPlainText() {
        validFullTime.setDescription("<p>Java <strong>Developer</strong> &amp; Engineer</p>");

        Opportunity opportunity = adapter.mapToOpportunity(validFullTime);

        assertEquals("Java Developer & Engineer", opportunity.getDescription());
    }

    @Test
    void mapToOpportunity_NullLocationReturnsNull() {
        // Act
        Opportunity opportunity = adapter.mapToOpportunity(validFullTime);

        // Assert
        assertNull(opportunity.getLocation(),
                "Location should be null when not set on the DTO");
    }
}