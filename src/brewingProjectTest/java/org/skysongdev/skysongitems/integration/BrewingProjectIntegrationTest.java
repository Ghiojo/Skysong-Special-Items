package org.skysongdev.skysongitems.integration;

import dev.jsinco.brewery.api.integration.IntegrationManager;
import dev.jsinco.brewery.bukkit.api.TheBrewingProjectApi;
import dev.jsinco.brewery.bukkit.api.integration.IntegrationTypes;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Checks that the integration finds TheBrewingProject through the API it registers as a
 * Bukkit service, the only part of TheBrewingProject SkysongItems builds against.
 */
class BrewingProjectIntegrationTest extends MockBukkitTest {
    private final TheBrewingProjectApi api = mock(TheBrewingProjectApi.class);
    private final IntegrationManager integrations = mock(IntegrationManager.class);

    @BeforeEach
    void registerBrewingProjectApi() {
        when(api.getIntegrationManager()).thenReturn(integrations);
        Plugin brewingProject = MockBukkit.createMockPlugin("TheBrewingProject");
        server.getServicesManager().register(TheBrewingProjectApi.class, api, brewingProject, ServicePriority.Normal);
    }

    @Test
    void enableUsesTheRegisteredApi() {
        BrewingProjectIntegration integration = new BrewingProjectIntegration();

        integration.enable(MockBukkit.createMockPlugin("SkysongTest"));

        assertSame(api, integration.getApi());
    }

    @Test
    void registerItemIntegrationRegistersSkysongItems() {
        new BrewingProjectIntegration().registerItemIntegration();

        verify(integrations).register(eq(IntegrationTypes.ITEM), any(TBPSkysongIntegration.class));
    }
}
