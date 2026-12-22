package org.skysongdev.skysongitems.integration;

import dev.jsinco.brewery.api.ingredient.Ingredient;
import dev.jsinco.brewery.bukkit.api.TheBrewingProjectApi;
import dev.jsinco.brewery.bukkit.api.integration.IntegrationTypes;
import dev.jsinco.brewery.bukkit.api.integration.ItemIntegration;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.skysongdev.skysongitems.utils.ItemFactory;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.ItemTemplateRepository;
import org.skysongdev.skysongitems.utils.SkysongItem;
import org.skysongdev.skysongitems.utils.TextParser;

import java.io.File;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * Lets TheBrewingProject use Skysong items, as {@code skysong:<id>} in its recipes. An id
 * names a template file, {@code brewing/<id>.yml} in the plugin's data folder, and a
 * Skysong item counts as that ingredient when its {@code material_id} is the id.
 *
 * <p>TheBrewingProject asks {@link #getItemId} about every item a player uses on a
 * cauldron, so that lookup reads the item's tags in place and logs nothing.
 */
public class TBPSkysongIntegration implements ItemIntegration {
    private static final String NAMESPACE = "skysong";
    private static final String BREWING_FOLDER = "brewing";

    private final CompletableFuture<Void> initialized = new CompletableFuture<>();
    /** Ids already reported as missing, so each is logged once and not on every lookup. */
    private final Set<String> reportedMissing = ConcurrentHashMap.newKeySet();

    @Override
    public Optional<ItemStack> createItem(String id) {
        File itemFile = templateFile(id);
        if (!itemFile.exists()) {
            reportMissing(id, itemFile);
            return Optional.empty();
        }
        ItemStack item = ItemFactory.create(ItemTemplateRepository.load(itemFile));
        // TheBrewingProject stamps its own name, lore and tags on the result; the mark lets
        // the extract listeners swap it for a clean copy (see freshCopy).
        item.editPersistentDataContainer(data -> data.set(ItemKeys.BREWED_FROM, PersistentDataType.STRING, id));
        return Optional.of(item);
    }

    /**
     * A clean copy of the brew result, built from the template it was made from, with the
     * result's amount, or empty when the item is not a Skysong brew result. The copy carries
     * nothing TheBrewingProject added, so it stacks with the same item from anywhere else.
     */
    public Optional<ItemStack> freshCopy(ItemStack brewed) {
        if (brewed == null || brewed.isEmpty()) {
            return Optional.empty();
        }
        String id = brewed.getPersistentDataContainer().get(ItemKeys.BREWED_FROM, PersistentDataType.STRING);
        if (id == null) {
            return Optional.empty();
        }
        File itemFile = templateFile(id);
        if (!itemFile.exists()) {
            reportMissing(id, itemFile);
            return Optional.empty();
        }
        ItemStack fresh = ItemFactory.create(ItemTemplateRepository.load(itemFile));
        fresh.setAmount(brewed.getAmount());
        return Optional.of(fresh);
    }

    @Override
    public boolean isIngredient(String id) {
        File itemFile = templateFile(id);
        if (!itemFile.exists()) {
            reportMissing(id, itemFile);
            return false;
        }
        return true;
    }

    @Override
    public CompletableFuture<Optional<Ingredient>> createIngredient(String id) {
        return ItemIntegration.super.createIngredient(id);
    }

    @Override
    public @Nullable Component displayName(String id) {
        File itemFile = templateFile(id);
        if (!itemFile.exists()) {
            return null;
        }
        SkysongItem skysongitem = ItemTemplateRepository.load(itemFile);
        String name = TextParser.translateColorCodes(skysongitem.getName());
        name = TextParser.translateHexColorCodes("&#", "", name);
        return getPlugin().getMiniMessage().deserialize(name);
    }

    /** The item's {@code material_id}, or null when it has none, read without copying its meta. */
    @Override
    public @Nullable String getItemId(ItemStack itemStack) {
        if (itemStack == null || itemStack.isEmpty()) {
            return null;
        }
        return itemStack.getPersistentDataContainer().get(ItemKeys.MATERIAL_ID, PersistentDataType.STRING);
    }

    @Override
    public @NotNull CompletableFuture<Void> initialized() {
        return initialized;
    }

    public void registerComplete(){
        initialized.complete(null);
    }

    @Override
    public String getId() {
        return NAMESPACE;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    public void loadIfPossible() {
        try {
            if (!Bukkit.getServicesManager().isProvidedFor(TheBrewingProjectApi.class)) {
                return;
            }
            RegisteredServiceProvider<TheBrewingProjectApi> provider = Bukkit.getServicesManager().getRegistration(TheBrewingProjectApi.class);
            if (provider != null) {
                provider.getProvider().getIntegrationManager().register(IntegrationTypes.ITEM, this);
            }
        } catch (NoClassDefFoundError ignored) {
        }
    }

    private static File templateFile(String id) {
        String fileName = id.startsWith(NAMESPACE + ":") ? id.substring(NAMESPACE.length() + 1) : id;
        return getPlugin().getDataFolder().toPath().resolve(BREWING_FOLDER).resolve(fileName + ".yml").toFile();
    }

    private void reportMissing(String id, File itemFile) {
        if (reportedMissing.add(id)) {
            getPlugin().getLogger().warning("TheBrewingProject uses skysong:" + id
                    + ", but there is no item file " + itemFile.getPath());
        }
    }
}
