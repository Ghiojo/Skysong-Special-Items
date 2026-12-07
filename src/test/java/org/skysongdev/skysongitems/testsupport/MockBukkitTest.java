package org.skysongdev.skysongitems.testsupport;

import org.bukkit.plugin.InvalidDescriptionException;
import org.bukkit.plugin.PluginDescriptionFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.plugin.PluginManagerMock;
import org.skysongdev.skysongitems.SkysongItems;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/**
 * Base class for tests that need a Bukkit server, for example to create
 * {@link org.bukkit.inventory.ItemStack}s or read item metadata.
 *
 * <p>A fresh mock server is started before each test and torn down after it,
 * so tests never share server state. Tests that only exercise plain Java logic
 * should not extend this class.
 */
public abstract class MockBukkitTest {
    protected ServerMock server;

    @BeforeEach
    void startMockServer() {
        server = MockBukkit.mock();
    }

    @AfterEach
    void stopMockServer() {
        MockBukkit.unmock();
    }

    /**
     * Loads and enables the plugin from its plugin.yml, as {@code MockBukkit.load(SkysongItems.class)}
     * does, but with its books in an in-memory database (see {@link TestSkysongItems}).
     */
    protected SkysongItems loadTestPlugin() {
        PluginManagerMock plugins = server.getPluginManager();
        SkysongItems plugin = (SkysongItems) plugins.loadPlugin(TestSkysongItems.class, pluginDescription(), new Object[0]);
        // MockBukkit.loadWith leaves out the permissions plugin.yml declares, so they are added here.
        plugins.addPermissions(plugin.getDescription().getPermissions());
        plugins.enablePlugin(plugin);
        return plugin;
    }

    private static PluginDescriptionFile pluginDescription() {
        try (InputStream pluginYml = MockBukkitTest.class.getClassLoader().getResourceAsStream("plugin.yml")) {
            return new PluginDescriptionFile(Objects.requireNonNull(pluginYml, "plugin.yml is not on the classpath"));
        } catch (IOException | InvalidDescriptionException e) {
            throw new IllegalStateException("Could not read plugin.yml", e);
        }
    }
}
