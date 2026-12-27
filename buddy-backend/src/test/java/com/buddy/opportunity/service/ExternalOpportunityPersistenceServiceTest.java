package com.buddy.opportunity.service;

import com.buddy.opportunity.entity.Opportunity;
import com.buddy.opportunity.repository.OpportunityRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExternalOpportunityPersistenceServiceTest {

    @Mock
    private OpportunityRepository repository;

    @InjectMocks
    private ExternalOpportunityPersistenceService service;

    @Test
    void persist_insertsNewOpportunity() {
        Opportunity incoming = opportunity("job-1");
        when(repository.findBySourceAndSourceId("ARBEITNOW", "job-1"))
                .thenReturn(List.of());
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.persist("ARBEITNOW", List.of(incoming));

        assertEquals(1, result.inserted());
        assertEquals(0, result.updated());
        assertEquals("ARBEITNOW", incoming.getSource());
        assertEquals("job-1", incoming.getSourceId());
        assertNotNull(incoming.getLastRefreshedAt());
        assertTrue(incoming.isActive());
        verify(repository).save(incoming);
    }

    @Test
    void persist_updatesExistingWithoutOverwritingAdminFieldsOrInactiveStatus() {
        Opportunity existing = opportunity("job-1");
        existing.setActive(false);
        existing.setMinCgpa(new BigDecimal("7.50"));
        existing.setTargetGradYear((short) 2027);

        Opportunity incoming = opportunity("job-1");
        incoming.setTitle("Updated title");
        incoming.setOrganization("Updated company");

        when(repository.findBySourceAndSourceId("ARBEITNOW", "job-1"))
                .thenReturn(List.of(existing));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.persist("ARBEITNOW", List.of(incoming));

        assertEquals(0, result.inserted());
        assertEquals(1, result.updated());
        assertEquals("Updated title", existing.getTitle());
        assertEquals("Updated company", existing.getOrganization());
        assertFalse(existing.isActive());
        assertEquals(new BigDecimal("7.50"), existing.getMinCgpa());
        assertEquals(Short.valueOf((short) 2027), existing.getTargetGradYear());
        verify(repository).save(existing);
    }

    private Opportunity opportunity(String sourceId) {
        Opportunity opportunity = new Opportunity();
        opportunity.setSource("ARBEITNOW");
        opportunity.setSourceId(sourceId);
        opportunity.setTitle("Backend Developer");
        opportunity.setOrganization("Example Ltd");
        opportunity.setOpportunityType("JOB");
        opportunity.setApplicationUrl("https://arbeitnow.com/jobs/example");
        return opportunity;
    }
}
