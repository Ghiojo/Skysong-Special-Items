package org.skysongdev.skysongitems.integration;

import dev.jsinco.brewery.api.brew.Brew;
import dev.jsinco.brewery.api.breweries.Cauldron;
import dev.jsinco.brewery.api.recipe.Recipe;
import dev.jsinco.brewery.api.recipe.RecipeRegistry;
import dev.jsinco.brewery.api.util.CancelState;
import dev.jsinco.brewery.bukkit.api.event.transaction.CauldronInsertEvent;
import dev.jsinco.brewery.bukkit.api.transaction.ItemSource;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.BrewScoop;
import org.skysongdev.skysongitems.api.event.BrewScoopEvent;
import org.skysongdev.skysongitems.brewing.ScoopWear;
import org.skysongdev.skysongitems.integration.listeners.ScoopListener;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Scoops take brews out of a stand-in TheBrewingProject cauldron in place of the glass bottle. */
class ScoopListenerTest extends MockBukkitTest {
    private SkysongItems plugin;
    private PlayerMock player;
    private Block block;
    private StandInCauldron cauldron;
    private ScoopListener listener;

    @BeforeEach
    @SuppressWarnings({"unchecked", "rawtypes"})
    void placeCauldron() {
        plugin = loadTestPlugin();
        player = server.addPlayer();
        player.addAttachment(plugin, "brewery.cauldron.access", true);
        block = player.getWorld().getBlockAt(0, 64, 0);
        cauldron = new StandInCauldron();
        RecipeRegistry<ItemStack> recipes = mock(RecipeRegistry.class);
        when(cauldron.brew.closestRecipe(any())).thenAnswer(call -> Optional.of(recipe(cauldron.recipe)));
        when(cauldron.brew.witModifiedLastStep(any())).thenReturn(cauldron.brew);
        listener = new ScoopListener(target -> target.equals(block) ? Optional.of(cauldron) : Optional.empty(),
                () -> recipes, plugin::getScoops, new ScoopWear(plugin::getItemEditor), plugin::getMessages);
    }

    @SuppressWarnings("unchecked")
    private static Recipe<ItemStack> recipe(String name) {
        Recipe<ItemStack> recipe = mock(Recipe.class);
        when(recipe.getRecipeName()).thenReturn(name);
        return recipe;
    }

    private PlayerInteractEvent click(ItemStack held) {
        player.getInventory().setItemInMainHand(held);
        PlayerInteractEvent event = new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, held, block, BlockFace.UP,
                EquipmentSlot.HAND);
        listener.onCauldronClick(event);
        return event;
    }

    private String nextActionBar() {
        Component message = player.nextActionBar();
        return message == null ? null : PlainTextComponentSerializer.plainText().serialize(message);
    }

    private void addHandScoop(String permission) {
        plugin.putScoop(new BrewScoop("hand", BrewScoop.HAND, Set.of("animal_glue"), permission, null));
    }

    @Test
    void anEmptyHandScoopPutsTheResultInTheInventoryAndLowersTheWater() {
        addHandScoop(null);

        PlayerInteractEvent event = click(new ItemStack(Material.AIR));

        assertEquals(Event.Result.DENY, event.useInteractedBlock());
        assertTrue(player.getInventory().contains(Material.SLIME_BALL));
        assertEquals(1, cauldron.lowered);
    }

    @Test
    void aGlassBottleIsRefusedUnlessTheDefaultScoopListsTheRecipe() {
        addHandScoop(null);

        assertEquals(Event.Result.DENY, click(new ItemStack(Material.GLASS_BOTTLE)).useInteractedBlock());
        assertEquals("You can't take this brew out with that.", nextActionBar());

        plugin.putScoop(new BrewScoop(BrewScoop.DEFAULT, "minecraft:glass_bottle", Set.of("animal_glue"), null, null));
        assertNotEquals(Event.Result.DENY, click(new ItemStack(Material.GLASS_BOTTLE)).useInteractedBlock());
        assertEquals(0, cauldron.extracted);
    }

    @Test
    void aRecipeNoScoopListsIsLeftToTheBottleAndOtherItemsToTheBrewingProject() {
        addHandScoop(null);
        plugin.putScoop(new BrewScoop("bowl", "minecraft:bowl", Set.of(), null, null));

        assertEquals(Event.Result.DENY, click(new ItemStack(Material.BOWL)).useInteractedBlock());
        assertNotEquals(Event.Result.DENY, click(new ItemStack(Material.WHEAT)).useInteractedBlock());
        cauldron.recipe = "mead";
        assertNotEquals(Event.Result.DENY, click(new ItemStack(Material.AIR)).useInteractedBlock());
        assertEquals(0, cauldron.extracted);
    }

    @Test
    void aScoopNeedingAPermissionTheyLackTakesNothingOut() {
        addHandScoop("skysong.scoop.hand");

        click(new ItemStack(Material.AIR));

        assertEquals("You don't know how to use this scoop yet.", nextActionBar());
        assertEquals(0, cauldron.extracted);
    }

    @Test
    void whenTheBrewingProjectDeniesAccessNothingIsTakenOut() {
        addHandScoop(null);
        player.addAttachment(plugin, "brewery.cauldron.access", false);

        click(new ItemStack(Material.AIR));

        assertEquals(0, cauldron.extracted);
        assertNull(nextActionBar());
    }

    @Test
    void aCancelledScoopEventLeavesTheInventoryAndWater() {
        addHandScoop(null);
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void refuse(BrewScoopEvent event) {
                event.setCancelled(true);
            }
        }, plugin);

        click(new ItemStack(Material.AIR));

        assertFalse(player.getInventory().contains(Material.SLIME_BALL));
        assertEquals(0, cauldron.lowered);
    }

    @Test
    void aFullInventoryDropsTheResultAtTheirFeet() {
        addHandScoop(null);
        for (int slot = 1; slot < player.getInventory().getSize(); slot++) {
            player.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
        }
        int before = player.getWorld().getEntities().size();

        click(new ItemStack(Material.AIR));

        assertEquals(before + 1, player.getWorld().getEntities().size());
    }

    @Test
    void scoopItemsCantBeAddedAsIngredients() {
        plugin.putScoop(new BrewScoop("bowl", "minecraft:bowl", Set.of(), null, null));

        assertTrue(insert(new ItemStack(Material.BOWL)).isCancelled());
        assertFalse(insert(new ItemStack(Material.WHEAT)).isCancelled());
    }

    private CauldronInsertEvent insert(ItemStack item) {
        CauldronInsertEvent event = new CauldronInsertEvent(cauldron.cauldron, new ItemSource.ItemBasedSource(item),
                new CancelState.Allowed(), player);
        listener.onScoopInserted(event);
        return event;
    }

    /** A cauldron holding a brew of {@link #recipe}, counting what is taken out of it. */
    private static final class StandInCauldron implements BrewingCauldrons.Scoopable {
        private final Cauldron cauldron = mock(Cauldron.class);
        private final Brew brew = mock(Brew.class);
        private String recipe = "animal_glue";
        private int extracted;
        private int lowered;

        @Override
        public Cauldron cauldron() {
            return cauldron;
        }

        @Override
        public Brew updatedBrew() {
            return brew;
        }

        @Override
        public ItemStack extract(ItemSource source) {
            extracted++;
            return new ItemStack(Material.SLIME_BALL);
        }

        @Override
        public void lowerLevel() {
            lowered++;
        }
    }
}
