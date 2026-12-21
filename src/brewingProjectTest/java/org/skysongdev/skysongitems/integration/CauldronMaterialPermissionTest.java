package org.skysongdev.skysongitems.integration;

import dev.jsinco.brewery.api.breweries.Cauldron;
import dev.jsinco.brewery.api.util.CancelState;
import dev.jsinco.brewery.bukkit.api.event.transaction.CauldronInsertEvent;
import dev.jsinco.brewery.bukkit.api.transaction.ItemSource;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.brewing.BrewingTemplates;
import org.skysongdev.skysongitems.integration.listeners.SkysongItemReloader;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/** A player without the material permission can't add the item, and is told above the hotbar. */
class CauldronMaterialPermissionTest extends MockBukkitTest {
    private PlayerMock player;
    private SkysongItemReloader listener;

    @BeforeEach
    void lockRawHide() throws IOException {
        SkysongItems plugin = loadTestPlugin();
        Files.writeString(new File(plugin.getDataFolder(), "materials.yml").toPath(),
                "materials:\n  raw_hide: skysong.alchemist.2\n");
        plugin.getMaterialPermissions().load(plugin.getDataFolder(), plugin.getLogger());
        player = server.addPlayer();
        listener = new SkysongItemReloader(new TBPSkysongIntegration());
    }

    private CauldronInsertEvent insertHide() {
        CauldronInsertEvent event = new CauldronInsertEvent(mock(Cauldron.class),
                new ItemSource.ItemBasedSource(BrewingTemplates.skysongItem("Raw Hide", "raw_hide")),
                new CancelState.Allowed(), player);
        listener.onCauldronInsertion(event);
        return event;
    }

    @Test
    void aPlayerWithoutThePermissionIsToldAboveTheHotbar() {
        CauldronInsertEvent event = insertHide();

        assertTrue(event.isCancelled());
        assertEquals("You do not have the experience required to use this item!",
                PlainTextComponentSerializer.plainText().serialize(player.nextActionBar()));
        assertNull(player.nextComponentMessage());
    }

    @Test
    void aPlayerWithThePermissionAddsTheItem() {
        player.addAttachment(server.getPluginManager().getPlugin("Skysong_Items"), "skysong.alchemist.2", true);

        assertFalse(insertHide().isCancelled());
        assertNull(player.nextActionBar());
    }
}
