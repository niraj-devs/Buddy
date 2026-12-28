package com.buddy.opportunity.service;

import com.buddy.opportunity.service.external.*;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExternalOpportunitySyncServiceTest {

    @Test
    void syncRemotive_whenDisabled_doesNotCallProviderOrPersistence() {
        ArbeitnowApiClient arbeitnowClient = mock(ArbeitnowApiClient.class);
        ArbeitnowAdapter arbeitnowAdapter = mock(ArbeitnowAdapter.class);
        RemotiveApiClient remotiveClient = mock(RemotiveApiClient.class);
        RemotiveAdapter remotiveAdapter = mock(RemotiveAdapter.class);
        ExternalOpportunityPersistenceService persistence =
                mock(ExternalOpportunityPersistenceService.class);

        var properties = new RemotiveSyncProperties(
                false, "https://remotive.com", Duration.ofSeconds(10), 4);

        var service = new ExternalOpportunitySyncService(
                mock(HimalayasApiClient.class),
                mock(HimalayasAdapter.class),
                arbeitnowClient, arbeitnowAdapter,
                remotiveClient, remotiveAdapter,
                properties, persistence);

        assertThrows(IllegalStateException.class, service::syncRemotive);

        verifyNoInteractions(remotiveClient, remotiveAdapter, persistence);
    }
}
