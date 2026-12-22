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
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemFactory;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.ItemTemplateRepository;
import org.skysongdev.skysongitems.utils.SkysongItem;
import org.skysongdev.skysongitems.utils.TextParser;

import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * Lets TheBrewingProject use Skysong items, as {@code skysong:<id>} in its recipes. An id
 * names a template, looked up in this order: the file {@code brewing/<id>.yml} in the
 * plugin's data folder, the saved item {@code <id>} in {@code GeneratedItems/}, then the one
 * saved item whose {@code material_id} is the id. A Skysong item counts as an ingredient
 * when its {@code material_id} is the id.
 *
 * <p>TheBrewingProject asks {@link #getItemId} about every item a player uses on a
 * cauldron, so that lookup reads the item's tags in place and logs nothing.
 */
public class TBPSkysongIntegration implements ItemIntegration {
    private static final String NAMESPACE = "skysong";
    private static final String BREWING_FOLDER = "brewing";

    private final CompletableFuture<Void> initialized = new CompletableFuture<>();
    /** Ids already reported as missing or shared, so each is logged once and not on every lookup. */
    private final Set<String> reported = ConcurrentHashMap.newKeySet();

    @Override
    public Optional<ItemStack> createItem(String id) {
        Optional<File> itemFile = templateFor(id);
        if (itemFile.isEmpty()) {
            return Optional.empty();
        }
        ItemStack item = ItemFactory.create(ItemTemplateRepository.load(itemFile.get()));
        // TheBrewingProject stamps its own name, lore and tags on the result; the mark lets
        // the extract listeners swap it for a clean copy when the result is listed as clean
        // (see freshCopy).
        item.editPersistentDataContainer(data -> data.set(ItemKeys.BREWED_FROM, PersistentDataType.STRING, id));
        return Optional.of(item);
    }

    /**
     * A clean copy of the brew result, built from the template it was made from, with the
     * result's amount, or empty when the item is not a Skysong brew result or its id is not
     * in {@code brewing.clean_results}. The copy carries nothing TheBrewingProject added, so
     * it stacks with the same item from anywhere else.
     */
    public Optional<ItemStack> freshCopy(ItemStack brewed) {
        if (brewed == null || brewed.isEmpty()) {
            return Optional.empty();
        }
        String id = brewed.getPersistentDataContainer().get(ItemKeys.BREWED_FROM, PersistentDataType.STRING);
        if (id == null || !getPlugin().getCleanBrewResults().isClean(id)) {
            return Optional.empty();
        }
        Optional<File> itemFile = templateFor(id);
        if (itemFile.isEmpty()) {
            return Optional.empty();
        }
        ItemStack fresh = ItemFactory.create(ItemTemplateRepository.load(itemFile.get()));
        fresh.setAmount(brewed.getAmount());
        return Optional.of(fresh);
    }

    @Override
    public boolean isIngredient(String id) {
        String key = withoutNamespace(id);
        if (brewingFile(key).exists() || !getPlugin().savedItemIdsWithMaterialId(key).isEmpty()) {
            return true;
        }
        reportMissing(key);
        return false;
    }

    @Override
    public CompletableFuture<Optional<Ingredient>> createIngredient(String id) {
        return ItemIntegration.super.createIngredient(id);
    }

    @Override
    public @Nullable Component displayName(String id) {
        Optional<File> itemFile = templateFor(id);
        if (itemFile.isEmpty()) {
            return null;
        }
        SkysongItem skysongitem = ItemTemplateRepository.load(itemFile.get());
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

    /**
     * The template file for the id, in the lookup order this class describes, or empty
     * (logged once per id) when there is none or several saved items share the material_id.
     */
    private Optional<File> templateFor(String id) {
        String key = withoutNamespace(id);
        File brewing = brewingFile(key);
        if (brewing.exists()) {
            return Optional.of(brewing);
        }
        // Only known ids are looked up, so an id like "../config" can't leave GeneratedItems.
        if (Constants.itemFileNames.contains(key)) {
            return Optional.of(ItemTemplateRepository.savedItemFile(key));
        }
        List<String> withMaterialId = getPlugin().savedItemIdsWithMaterialId(key);
        if (withMaterialId.size() == 1) {
            return Optional.of(ItemTemplateRepository.savedItemFile(withMaterialId.getFirst()));
        }
        if (withMaterialId.isEmpty()) {
            reportMissing(key);
        } else if (reported.add(key)) {
            getPlugin().getLogger().warning("TheBrewingProject uses skysong:" + key + ", but the saved items "
                    + String.join(", ", withMaterialId) + " all have material_id " + key
                    + ". Name one of them in the recipe instead.");
        }
        return Optional.empty();
    }

    private static String withoutNamespace(String id) {
        return id.startsWith(NAMESPACE + ":") ? id.substring(NAMESPACE.length() + 1) : id;
    }

    private static File brewingFile(String key) {
        return getPlugin().getDataFolder().toPath().resolve(BREWING_FOLDER).resolve(key + ".yml").toFile();
    }

    private void reportMissing(String key) {
        if (reported.add(key)) {
            getPlugin().getLogger().warning("TheBrewingProject uses skysong:" + key + ", but there is no "
                    + brewingFile(key).getPath() + ", no saved item " + key + " and no saved item with that material_id");
        }
    }
}
