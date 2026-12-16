package com.buddy.opportunity.service;

import com.buddy.opportunity.entity.Opportunity;
import com.buddy.opportunity.repository.OpportunityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OpportunityServiceTest {

    @Mock
    private OpportunityRepository opportunityRepository;

    @InjectMocks
    private OpportunityService opportunityService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    private Opportunity createOpportunity(Long id, boolean active) {
        Opportunity opportunity = new Opportunity();
        opportunity.setId(id);
        opportunity.setTitle("Backend Developer Internship");
        opportunity.setOrganization("Test Organization");
        opportunity.setDescription("Backend development opportunity");
        opportunity.setOpportunityType("INTERNSHIP");
        opportunity.setLocation("Remote");
        opportunity.setWorkMode("REMOTE");
        opportunity.setActive(active);
        opportunity.setCreatedAt(LocalDateTime.now());
        opportunity.setUpdatedAt(LocalDateTime.now());
        return opportunity;
    }

    @Test
    void getActiveOpportunitiesShouldReturnResults() {
        when(opportunityRepository.findByActiveTrue())
                .thenReturn(List.of(createOpportunity(1L, true)));

        var result = opportunityService.getActiveOpportunities();

        assertEquals(1, result.size());
        verify(opportunityRepository).findByActiveTrue();
    }

    @Test
    void getActiveOpportunitiesShouldReturnEmptyList() {
        when(opportunityRepository.findByActiveTrue())
                .thenReturn(List.of());

        var result = opportunityService.getActiveOpportunities();

        assertTrue(result.isEmpty());
    }

    @Test
    void getActiveOpportunitiesByTypeShouldNormalizeType() {
        when(opportunityRepository.findByOpportunityTypeAndActiveTrue("INTERNSHIP"))
                .thenReturn(List.of(createOpportunity(1L, true)));

        var result = opportunityService.getActiveOpportunitiesByType(" internship ");

        assertEquals(1, result.size());
        verify(opportunityRepository)
                .findByOpportunityTypeAndActiveTrue("INTERNSHIP");
    }

    @Test
    void searchActiveOpportunitiesShouldNormalizeFilters() {
        when(opportunityRepository.searchActiveOpportunities(
                "INTERNSHIP",
                "REMOTE",
                "REMOTE",
                null,
                null,
                null
        )).thenReturn(List.of(createOpportunity(1L, true)));

        var result = opportunityService.searchActiveOpportunities(
                " internship ",
                " remote ",
                " remote ",
                null,
                null,
                null
        );

        assertEquals(1, result.size());
        verify(opportunityRepository).searchActiveOpportunities(
                "INTERNSHIP",
                "REMOTE",
                "REMOTE",
                null,
                null,
                null
        );
    }

    @Test
    void searchActiveOpportunitiesShouldReturnEmptyList() {
        when(opportunityRepository.searchActiveOpportunities(
                null, null, null, null, null, null
        )).thenReturn(List.of());

        var result = opportunityService.searchActiveOpportunities(
                null, null, null, null, null, null
        );

        assertTrue(result.isEmpty());
    }

    @Test
    void searchShouldRejectInvalidOpportunityType() {
        assertThrows(ResponseStatusException.class,
                () -> opportunityService.searchActiveOpportunities(
                        "INVALID", null, null, null, null, null
                ));

        verifyNoInteractions(opportunityRepository);
    }

    @Test
    void searchShouldRejectInvalidWorkMode() {
        assertThrows(ResponseStatusException.class,
                () -> opportunityService.searchActiveOpportunities(
                        null, null, "INVALID", null, null, null
                ));

        verifyNoInteractions(opportunityRepository);
    }

    @Test
    void searchShouldRejectInvalidDeadlineRange() {
        LocalDateTime from = LocalDateTime.of(2026, 12, 20, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 12, 10, 0, 0);

        assertThrows(ResponseStatusException.class,
                () -> opportunityService.searchActiveOpportunities(
                        null, null, null, from, to, null
                ));

        verifyNoInteractions(opportunityRepository);
    }

    @Test
    void searchShouldRejectNonPositiveSkillId() {
        assertThrows(ResponseStatusException.class,
                () -> opportunityService.searchActiveOpportunities(
                        null, null, null, null, null, 0L
                ));

        verifyNoInteractions(opportunityRepository);
    }

    @Test
    void getActiveOpportunityShouldReturnWhenFound() {
        when(opportunityRepository.findById(1L))
                .thenReturn(Optional.of(createOpportunity(1L, true)));

        var result = opportunityService.getActiveOpportunity(1L);

        assertNotNull(result);
        verify(opportunityRepository).findById(1L);
    }

    @Test
    void getActiveOpportunityShouldThrowWhenNotFound() {
        when(opportunityRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class,
                () -> opportunityService.getActiveOpportunity(999L));
    }

    @Test
    void getActiveOpportunityShouldThrowWhenInactive() {
        when(opportunityRepository.findById(1L))
                .thenReturn(Optional.of(createOpportunity(1L, false)));

        assertThrows(ResponseStatusException.class,
                () -> opportunityService.getActiveOpportunity(1L));
    }
}