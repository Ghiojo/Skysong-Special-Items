package org.skysongdev.skysongitems.integration.listeners;

import dev.jsinco.brewery.bukkit.api.event.transaction.BarrelExtractEvent;
import dev.jsinco.brewery.bukkit.api.event.transaction.CauldronExtractEvent;
import dev.jsinco.brewery.bukkit.api.event.transaction.CauldronInsertEvent;
import dev.jsinco.brewery.bukkit.api.event.transaction.DistilleryExtractEvent;
import dev.jsinco.brewery.bukkit.api.transaction.ItemSource;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.skysongdev.skysongitems.integration.TBPSkysongIntegration;
import org.skysongdev.skysongitems.utils.Constants;
import org.skysongdev.skysongitems.utils.ItemLoreRenderer;
import org.skysongdev.skysongitems.utils.ItemFactory;
import org.skysongdev.skysongitems.utils.ItemKeys;

import static org.skysongdev.skysongitems.SkysongItems.getPlugin;

/**
 * Checks Skysong ingredients going into cauldrons, and hands out Skysong brew results as
 * clean items: a result built from a Skysong template is swapped for a fresh copy of it,
 * and other Skysong items get their lore redrawn.
 */
public class SkysongItemReloader implements Listener {
    private final TBPSkysongIntegration items;

    public SkysongItemReloader(TBPSkysongIntegration items) {
        this.items = items;
    }

    @EventHandler
    public void onCauldronInsertion(CauldronInsertEvent event){
        ItemStack item = event.getItemSource().itemStack();
        if(!ItemFactory.isSkysongItem(item)){
            return;
        }
        String itemId = item.getItemMeta().getPersistentDataContainer().get(ItemKeys.MATERIAL_ID, PersistentDataType.STRING);
        if(!getPlugin().getMaterialPermissions().canUse(event.getPlayer(), itemId)){
            event.setCancelled(true);
            event.getPlayer().sendMessage(getPlugin().getMiniMessage().deserialize(Constants.pluginTag + "<red>You do not have the experience required to use this item!"));
        }
    }

    @EventHandler
    public void onCauldronExtract(CauldronExtractEvent event){
        event.setItemResult(cleaned(event.getItemResult().get()));
    }

    @EventHandler
    public void onDistilleryExtract(DistilleryExtractEvent event){
        ItemStack item = cleaned(event.getTransactionSession().getResult().itemStack());
        event.getTransactionSession().setResult(new ItemSource.ItemBasedSource(item));
    }

    @EventHandler
    public void onBarrelExtract(BarrelExtractEvent event){
        ItemStack item = cleaned(event.getTransactionSession().getResult().itemStack());
        event.getTransactionSession().setResult(new ItemSource.ItemBasedSource(item));
    }

    private ItemStack cleaned(ItemStack item) {
        return items.freshCopy(item).orElseGet(() ->
                ItemFactory.isSkysongItem(item) ? ItemLoreRenderer.refresh(item) : item);
    }
}
