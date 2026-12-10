package org.skysongdev.skysongitems.apiimpl;

import org.bukkit.plugin.RegisteredServiceProvider;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongitems.components.ComponentEditor;
import org.skysongdev.skysongitems.components.EditableComponents;
import org.skysongdev.skysongitems.commands.lore.Updater;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.transform.ItemTransformer;
import org.skysongdev.skysongitems.transform.TransformationRules;
import org.skysongdev.skysongitems.timer.RealTimeClock;
import org.skysongdev.skysongitems.timer.TimerActions;
import org.skysongdev.skysongitems.timer.TimerClocks;
import org.skysongdev.skysongitems.utils.ItemEditor;
import org.skysongdev.skysongitems.utils.TraitRegistry;
import org.skysongdev.skysongitems.utils.TagRegistry;

import java.time.Clock;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkysongItemsApiImplTest extends MockBukkitTest {

    @Test
    void getFailsWithAClearMessageBeforeSkysongItemsIsEnabled() {
        IllegalStateException error = assertThrows(IllegalStateException.class, SkysongItemsApi::get);

        assertTrue(error.getMessage().contains("softdepend: [Skysong_Items]"), error.getMessage());
    }

    @Test
    void enablingThePluginRegistersTheApiAsAService() {
        SkysongItems plugin = loadTestPlugin();

        RegisteredServiceProvider<SkysongItemsApi> registration =
                server.getServicesManager().getRegistration(SkysongItemsApi.class);

        assertInstanceOf(SkysongItemsApiImpl.class, registration.getProvider());
        assertSame(plugin, registration.getPlugin());
        assertSame(registration.getProvider(), SkysongItemsApi.get());
    }

    @Test
    void apiVersionIsTheImplementedVersion() {
        loadTestPlugin();

        String version = SkysongItemsApi.get().apiVersion();

        assertEquals(SkysongItemsApiImpl.API_VERSION, version);
        assertTrue(version.matches("\\d+\\.\\d+\\.\\d+"), version);
    }

    @Test
    void disablingThePluginUnregistersTheApi() {
        SkysongItems plugin = loadTestPlugin();

        server.getPluginManager().disablePlugin(plugin);

        assertFalse(server.getServicesManager().isProvidedFor(SkysongItemsApi.class));
        assertThrows(IllegalStateException.class, SkysongItemsApi::get);
    }

    private static SkysongItemsApiImpl newApi() {
        TagRegistry tags = new TagRegistry();
        TraitRegistry traits = new TraitRegistry();
        Updater updater = new Updater();
        ItemTransformer transformer = new ItemTransformer(TransformationRules::empty, tags, traits, ignored -> { },
                updater::upgrade, Optional::empty);
        return new SkysongItemsApiImpl(new ItemAccessImpl.Writers(tags, traits, new ItemEditor(tags, traits),
                new ComponentEditor(EditableComponents.builtIn()), new TimerClocks(new RealTimeClock(Clock.systemUTC())),
                new TimerActions()), updater, transformer);
    }

    @Test
    void unregisterOnlyRemovesThisInstance() {
        SkysongItemsApiImpl first = newApi();
        SkysongItemsApiImpl second = newApi();
        first.register(server.getServicesManager(), MockBukkit.createMockPlugin("First"));
        second.register(server.getServicesManager(), MockBukkit.createMockPlugin("Second"));

        first.unregister(server.getServicesManager());

        assertSame(second, SkysongItemsApi.get());
    }
}
