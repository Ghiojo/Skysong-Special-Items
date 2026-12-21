package org.skysongdev.skysongitems.brewing;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemData;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.ItemTemplateRepository;
import org.skysongdev.skysongitems.utils.SkysongItem;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;

/** Writes Skysong item templates where TheBrewingProject's recipes find them. */
public final class BrewingTemplates {
    private BrewingTemplates() {
    }

    /** A Skysong item as SkysongItems builds one, before it is saved as a template. */
    public static ItemStack skysongItem(String name, String materialId) {
        ItemStack item = new ItemStack(Material.SLIME_BALL);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(ItemKeys.NAME, PersistentDataType.STRING, name);
        meta.getPersistentDataContainer().set(ItemKeys.VERSION, PersistentDataType.STRING, Constants.ITEM_VERSION);
        meta.getPersistentDataContainer().set(ItemKeys.MATERIAL_ID, PersistentDataType.STRING, materialId);
        ItemData.from(meta).setLoreSections(List.of("physical", "functional", "skill"));
        item.setItemMeta(meta);
        return item;
    }

    /** Saves the item as {@code brewing/<id>.yml} in the plugin's data folder. */
    public static void writeBrewing(SkysongItems plugin, String id, ItemStack item) throws IOException {
        String savedId = ItemTemplateRepository.save(new SkysongItem(item), "", id);
        File brewing = new File(plugin.getDataFolder(), "brewing");
        Files.createDirectories(brewing.toPath());
        Files.move(ItemTemplateRepository.savedItemFile(savedId).toPath(), new File(brewing, id + ".yml").toPath(),
                StandardCopyOption.REPLACE_EXISTING);
    }
}
