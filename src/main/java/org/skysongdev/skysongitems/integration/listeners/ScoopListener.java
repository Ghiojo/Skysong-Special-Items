package org.skysongdev.skysongitems.integration.listeners;

import dev.jsinco.brewery.api.brew.Brew;
import dev.jsinco.brewery.api.brew.BrewingStep;
import dev.jsinco.brewery.api.recipe.Recipe;
import dev.jsinco.brewery.api.recipe.RecipeRegistry;
import dev.jsinco.brewery.api.util.CancelState;
import dev.jsinco.brewery.bukkit.api.event.structure.CauldronAccessEvent;
import dev.jsinco.brewery.bukkit.api.event.transaction.CauldronExtractEvent;
import dev.jsinco.brewery.bukkit.api.event.transaction.CauldronInsertEvent;
import dev.jsinco.brewery.bukkit.api.transaction.ItemSource;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.skysongdev.skysongitems.api.BrewScoop;
import org.skysongdev.skysongitems.api.event.BrewScoopEvent;
import org.skysongdev.skysongitems.brewing.ScoopItems;
import org.skysongdev.skysongitems.brewing.ScoopRegistry;
import org.skysongdev.skysongitems.brewing.ScoopWear;
import org.skysongdev.skysongitems.integration.BrewingCauldrons;
import org.skysongdev.skysongitems.messages.MessageFile;
import org.skysongdev.skysongitems.utils.ItemFactory;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Takes brews out of TheBrewingProject cauldrons with the scoops {@code /si scoop} sets.
 * A recipe that no scoop lists is left to TheBrewingProject's glass bottle. A recipe that
 * scoops list comes out only with them, and with a glass bottle only when the
 * {@value BrewScoop#DEFAULT} scoop lists it too. Runs before TheBrewingProject's own click
 * handling, which it cancels whenever it takes over.
 */
public final class ScoopListener implements Listener {
    private static final String ACCESS_PERMISSION = "brewery.cauldron.access";

    private final BrewingCauldrons cauldrons;
    private final Supplier<RecipeRegistry<ItemStack>> recipes;
    private final Supplier<ScoopRegistry> scoops;
    private final ScoopWear wear;
    private final Supplier<MessageFile> messages;

    public ScoopListener(BrewingCauldrons cauldrons, Supplier<RecipeRegistry<ItemStack>> recipes,
                         Supplier<ScoopRegistry> scoops, ScoopWear wear, Supplier<MessageFile> messages) {
        this.cauldrons = cauldrons;
        this.recipes = recipes;
        this.scoops = scoops;
        this.wear = wear;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCauldronClick(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND
                || block == null || scoops.get().all().isEmpty()) {
            return;
        }
        cauldrons.at(block).ifPresent(cauldron -> onScoopableClick(event, block, cauldron));
    }

    /** Scoop items are tools, never ingredients. */
    @EventHandler(ignoreCancelled = true)
    public void onScoopInserted(CauldronInsertEvent event) {
        ItemStack item = event.getItemSource().itemStack();
        boolean isScoop = scoops.get().all().stream()
                .filter(scoop -> !BrewScoop.DEFAULT.equals(scoop.name()))
                .anyMatch(scoop -> ScoopItems.matches(scoop, item));
        if (isScoop) {
            event.setCancelled(true);
        }
    }

    private void onScoopableClick(PlayerInteractEvent event, Block block, BrewingCauldrons.Scoopable cauldron) {
        Player player = event.getPlayer();
        Brew brew = cauldron.updatedBrew().witModifiedLastStep(step ->
                step instanceof BrewingStep.AuthoredStep<?> authored ? authored.withBrewer(player.getUniqueId()) : step);
        Optional<String> recipe = brew.closestRecipe(recipes.get()).map(Recipe::getRecipeName);
        ScoopRegistry registry = scoops.get();
        if (recipe.isEmpty() || !registry.isScooped(recipe.get())) {
            return;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        Optional<BrewScoop> scoop = registry.forRecipe(recipe.get()).stream()
                .filter(candidate -> !BrewScoop.DEFAULT.equals(candidate.name()))
                .filter(candidate -> ScoopItems.matches(candidate, held))
                .findFirst();
        if (scoop.isPresent()) {
            cancel(event);
            new Scooping(player, block, cauldron, brew, recipe.get(), held).with(scoop.get());
        } else if (refuses(registry, recipe.get(), held)) {
            cancel(event);
            messages.get().send(player, "scoop-wrong-recipe");
        }
    }

    /** Whether the held item is a scoop, or a glass bottle, that may not take out this recipe. */
    private static boolean refuses(ScoopRegistry registry, String recipe, ItemStack held) {
        if (held.getType() == Material.GLASS_BOTTLE && !ItemFactory.isSkysongItem(held)) {
            return !registry.bottleAllowed(recipe);
        }
        return registry.all().stream()
                .filter(scoop -> !BrewScoop.DEFAULT.equals(scoop.name()))
                .anyMatch(scoop -> ScoopItems.matches(scoop, held));
    }

    private static void cancel(PlayerInteractEvent event) {
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
    }

    /** One player taking one brew out with a scoop they may use. */
    private final class Scooping {
        private final Player player;
        private final Block block;
        private final BrewingCauldrons.Scoopable cauldron;
        private final Brew brew;
        private final String recipe;
        private final ItemStack held;

        private Scooping(Player player, Block block, BrewingCauldrons.Scoopable cauldron, Brew brew, String recipe,
                         ItemStack held) {
            this.player = player;
            this.block = block;
            this.cauldron = cauldron;
            this.brew = brew;
            this.recipe = recipe;
            this.held = held;
        }

        private void with(BrewScoop scoop) {
            if (scoop.permission() != null && !player.hasPermission(scoop.permission())) {
                messages.get().send(player, "scoop-no-permission");
                return;
            }
            if (!wear.canUse(scoop, held)) {
                messages.get().send(player, "scoop-worn-out");
                return;
            }
            Optional<ItemSource> source = allowedByBrewingProject();
            if (source.isEmpty()) {
                return;
            }
            BrewScoopEvent scooped = new BrewScoopEvent(player, scoop, recipe, cauldron.extract(source.get()));
            if (!scooped.callEvent()) {
                return;
            }
            give(scooped.getResult());
            wear.wear(scoop, held, player);
            cauldron.lowerLevel();
        }

        /** Fires TheBrewingProject's own access and extract events, as a glass bottle would. */
        private Optional<ItemSource> allowedByBrewingProject() {
            CauldronAccessEvent access = new CauldronAccessEvent(
                    player.hasPermission(ACCESS_PERMISSION)
                            ? new CancelState.Allowed()
                            : new CancelState.PermissionDenied(Component.translatable("tbp.cauldron.access-denied")),
                    player, block, cauldron.cauldron());
            access.callEvent();
            CauldronExtractEvent extract = new CauldronExtractEvent(cauldron.cauldron(),
                    new ItemSource.BrewBasedSource(brew, new Brew.State.Other()), access.getCancelState(), player);
            if (!extract.callEvent()) {
                extract.getCancelState().sendMessage(player);
                return Optional.empty();
            }
            return Optional.of(extract.getItemResult());
        }

        private void give(ItemStack result) {
            player.getInventory().addItem(result).values()
                    .forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
        }
    }
}
