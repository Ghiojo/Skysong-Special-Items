package org.skysongdev.skysongitems.registration;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.skysongdev.skysongitems.SkysongItems;
import org.skysongdev.skysongitems.api.ArrayLayout;
import org.skysongdev.skysongitems.api.ExtraLorePosition;
import org.skysongdev.skysongitems.api.ItemTraits;
import org.skysongdev.skysongitems.api.LoreSection;
import org.skysongdev.skysongitems.api.OnTransform;
import org.skysongdev.skysongitems.api.SkysongItemsApi;
import org.skysongdev.skysongitems.api.TagType;
import org.skysongdev.skysongitems.api.TraitDefinition;
import org.skysongdev.skysongitems.api.event.SkysongItemsReadyEvent;
import org.skysongdev.skysongitems.api.event.SkysongItemsRegisterEvent;
import org.skysongdev.skysongitems.commands.misc.ReloadCommand;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;
import org.skysongdev.skysongitems.utils.ItemData;
import org.skysongdev.skysongitems.utils.ItemKeys;
import org.skysongdev.skysongitems.utils.ItemLoreRenderer;
import org.skysongdev.skysongitems.utils.PrintableTrait;
import org.skysongdev.skysongitems.utils.Trait;
import org.skysongdev.skysongitems.utils.RenameTrait;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for other plugins registering tags and traits through
 * {@link SkysongItemsRegisterEvent}. The bundled config.yml defines the int tags arcrot,
 * charged_arcrot and fictis, and the traits test, charges, item_hp and spell.
 */
class PluginRegistrationTest extends MockBukkitTest {
    private SkysongItems plugin;
    private Plugin stats;
    private final List<Boolean> results = new ArrayList<>();

    @BeforeEach
    void setUp() {
        plugin = loadTestPlugin();
        stats = MockBukkit.createMockPlugin("SkysongStats");
    }

    /** Runs {@code registration} for {@code owner} on every register event, recording what each call returns. */
    private void onRegister(Plugin owner, Consumer<SkysongItemsRegisterEvent> registration) {
        server.getPluginManager().registerEvents(new RegisterListener(registration), owner);
    }

    private void registerTag(Plugin owner, String tagId, TagType type) {
        onRegister(owner, event -> results.add(event.registerTag(owner, tagId, type)));
    }

    private void registerTrait(Plugin owner, TraitDefinition definition) {
        onRegister(owner, event -> results.add(event.registerTrait(owner, definition)));
    }

    private void fireServerLoad() {
        server.getPluginManager().callEvent(new ServerLoadEvent(ServerLoadEvent.LoadType.STARTUP));
    }

    private NamespacedKey key(String tagId) {
        return ItemKeys.named(tagId);
    }

    @Test
    void serverLoadAddsAPluginsTagAndTrait() {
        registerTag(stats, "mana", TagType.INT);
        registerTrait(stats, TraitDefinition.base("mana_bearer").name("Mana Bearer")
                .category("Magic").icon(Material.AMETHYST_SHARD).description("Holds mana."));

        fireServerLoad();

        assertFalse(results.contains(false));
        assertEquals(PersistentDataType.INTEGER, plugin.getTagRegistry().getType(key("mana")));
        assertEquals("SkysongStats", plugin.getTagRegistry().ownerOf(key("mana")));
        Trait trait = plugin.getTraitRegistry().get("mana_bearer");
        assertEquals("Mana Bearer", trait.getName());
        assertEquals("Magic", trait.getPropType());
        assertEquals(Material.AMETHYST_SHARD, trait.getItem().getType());
        assertEquals("Holds mana.", trait.getDescription());
        assertEquals("SkysongStats", plugin.getTraitRegistry().ownerOf("mana_bearer"));
        assertTrue(plugin.getTraitRegistry().getTraitTypes().contains("Magic"));
    }

    @Test
    void theApiSeesRegisteredTagsAndTraits() {
        registerTag(stats, "mana", TagType.INT);
        registerTrait(stats, TraitDefinition.base("bearer"));

        fireServerLoad();

        assertTrue(SkysongItemsApi.get().isTag("mana"));
        assertEquals(TagType.INT, SkysongItemsApi.get().getTagType("mana").orElseThrow());
        assertTrue(SkysongItemsApi.get().traits().exists("bearer"));
    }

    @Test
    void tagsAndTraitsCanBeMarkedToStayOnTransform() {
        onRegister(stats, event -> results.add(event.registerTag(stats, "broken", TagType.BOOL, OnTransform.KEEP)));
        registerTag(stats, "mana", TagType.INT);
        registerTrait(stats, TraitDefinition.base("cursed").onTransform(OnTransform.KEEP));

        fireServerLoad();

        assertEquals(Optional.of(OnTransform.KEEP), SkysongItemsApi.get().tags().onTransform("Broken"));
        assertEquals(Optional.of(OnTransform.DROP), SkysongItemsApi.get().tags().onTransform("mana"));
        assertEquals(Optional.empty(), SkysongItemsApi.get().tags().onTransform("unknown"));
        assertEquals(Optional.of(OnTransform.KEEP), SkysongItemsApi.get().traits().onTransform("cursed"));
    }

    @Test
    void traitsCanBeHiddenAndTraitListsAreHiddenUnlessSetOtherwise() {
        registerTrait(stats, TraitDefinition.base("secret").hidden(true));
        registerTrait(stats, TraitDefinition.base("bearer"));
        registerTrait(stats, TraitDefinition.traitList("hidden_list", List.of("Other"), ExtraLorePosition.afterTraits()));
        registerTrait(stats, TraitDefinition.traitList("shown_list", List.of("Other"), ExtraLorePosition.afterTraits())
                .hidden(false));
        fireServerLoad();

        ItemTraits traits = SkysongItemsApi.get().traits();
        assertEquals(List.of(true, false, true, false, false),
                Stream.of("Secret", "bearer", "hidden_list", "shown_list", "unknown").map(traits::isHidden).toList());
    }

    @Test
    void aRegisteredTraitsListEntryFormatsItInTraitListsWithTheListsPrefix() {
        registerTrait(stats, TraitDefinition.base("charging").category("Weapon").name("Charging").listEntry("$name!"));
        registerTrait(stats, TraitDefinition.traitList("weapon_traits", List.of("Weapon"), ExtraLorePosition.afterTraits())
                .prefix("- "));
        fireServerLoad();
        ItemStack item = new ItemStack(Material.IRON_SWORD);
        ItemMeta meta = item.getItemMeta();
        ItemData.from(meta).setTraitsText("charging;weapon_traits");
        item.setItemMeta(meta);
        ItemTraits traits = SkysongItemsApi.get().traits();

        assertEquals(List.of("$name!", ""), Stream.of("Charging", "unknown").map(traits::listEntry).toList());
        assertEquals(List.of("- Charging!"), traits.listed(item, "weapon_traits"));
    }

    @Test
    void aRegisteredDistinctArrayIsPrintedAsTheTraitsThatUseItSay() {
        onRegister(stats, event -> results.add(event.registerTag(stats, "effects", TagType.STRING_ARRAY, OnTransform.DROP, true)));
        onRegister(stats, event -> results.add(event.registerTag(stats, "level", TagType.INT, OnTransform.DROP, true)));
        registerTrait(stats, TraitDefinition.printable("stew", "Effects:$1", List.of("effects")).arrays(ArrayLayout.SUBLIST)
                .subentry(" * $value").position(ExtraLorePosition.below(LoreSection.PHYSICAL)).joined());
        registerTrait(stats, TraitDefinition.base("brew").category("Food").valueTags(List.of("effects"))
                .listEntry("$ref1").listArrays(ArrayLayout.ENTRIES));
        registerTrait(stats, TraitDefinition.traitList("food", List.of("Food"), ExtraLorePosition.afterTraits()));
        fireServerLoad();
        ItemStack item = new ItemStack(Material.BREAD);
        ItemMeta meta = item.getItemMeta();
        ItemData.from(meta).setTraitsText("brew;food");
        meta.getPersistentDataContainer().set(ItemKeys.named("effects"), PersistentDataType.LIST.strings(), List.of("Haste", "Speed"));
        item.setItemMeta(meta);
        PrintableTrait stew = (PrintableTrait) plugin.getTraitRegistry().get("stew");

        assertFalse(results.contains(false));
        assertEquals(List.of(true, false), Stream.of("effects", "level").map(SkysongItemsApi.get().tags()::isDistinct).toList(),
                "distinct only holds for arrays");
        assertEquals(List.of("Effects:", " * Haste", " * Speed"), stew.printedLines(item));
        assertEquals(ExtraLorePosition.below(LoreSection.PHYSICAL), stew.getPlacement().position());
        assertEquals(List.of("Haste", "Speed"), SkysongItemsApi.get().traits().listed(item, "food"));
    }

    @Test
    void pluginEntriesSitNextToTheConfiguredOnes() {
        registerTag(stats, "mana", TagType.FLOAT);

        fireServerLoad();

        assertTrue(plugin.getTagRegistry().contains("arcrot"));
        assertTrue(plugin.getTagRegistry().contains(ItemKeys.CHARGES));
        assertTrue(plugin.getTraitRegistry().contains("charges"));
        assertEquals(PersistentDataType.FLOAT, plugin.getTagRegistry().getType(key("mana")));
    }

    @Test
    void readyEventFiresOnceTheNewRegistriesAreInUse() {
        registerTag(stats, "mana", TagType.INT);
        List<Boolean> seenWhenReady = new ArrayList<>();
        server.getPluginManager().registerEvents(new ReadyListener(
                () -> seenWhenReady.add(plugin.getTagRegistry().contains("mana"))), stats);

        fireServerLoad();

        assertEquals(List.of(true), seenWhenReady);
    }

    @Test
    void builtInTagsAreRefused() {
        registerTag(stats, "charges", TagType.INT);
        registerTag(stats, "model", TagType.STRING);

        fireServerLoad();

        assertEquals(List.of(false, false), results);
        assertNull(plugin.getTagRegistry().ownerOf(ItemKeys.CHARGES));
    }

    @Test
    void keysThePluginStoresDataUnderAreRefused() {
        registerTag(stats, "properties", TagType.STRING);
        registerTag(stats, "traits", TagType.STRING);

        fireServerLoad();

        assertEquals(List.of(false, false), results);
        assertFalse(plugin.getTagRegistry().contains(ItemKeys.LEGACY_TRAITS));
        assertFalse(plugin.getTagRegistry().contains(ItemKeys.TRAITS));
    }

    @Test
    void aConfiguredTagWithTheSameTypeIsAcceptedAndStaysConfigured() {
        registerTag(stats, "arcrot", TagType.INT);

        fireServerLoad();

        assertEquals(List.of(true), results);
        assertNull(plugin.getTagRegistry().ownerOf(key("arcrot")));
    }

    @Test
    void aConfiguredTagWithAnotherTypeIsRefused() {
        registerTag(stats, "arcrot", TagType.STRING);

        fireServerLoad();

        assertEquals(List.of(false), results);
        assertEquals(PersistentDataType.INTEGER, plugin.getTagRegistry().getType(key("arcrot")));
    }

    @Test
    void aTagAnotherPluginRegisteredIsRefused() {
        Plugin other = MockBukkit.createMockPlugin("OtherPlugin");
        registerTag(stats, "mana", TagType.INT);
        registerTag(other, "mana", TagType.INT);

        fireServerLoad();

        assertEquals(List.of(true, false), results);
        assertEquals("SkysongStats", plugin.getTagRegistry().ownerOf(key("mana")));
    }

    @Test
    void idsBreakingTheKeyRulesAreRefused() {
        registerTag(stats, "Mana", TagType.INT);
        registerTag(stats, "mana points", TagType.INT);
        registerTrait(stats, TraitDefinition.base("Bearer"));

        fireServerLoad();

        assertEquals(List.of(false, false, false), results);
    }

    @Test
    void aRefusalDoesNotStopTheOtherRegistrations() {
        registerTag(stats, "charges", TagType.INT);
        registerTag(stats, "mana", TagType.INT);

        fireServerLoad();

        assertEquals(List.of(false, true), results);
        assertTrue(plugin.getTagRegistry().contains("mana"));
    }

    @Test
    void printableTraitsPrintTheirValueTags() {
        onRegister(stats, event -> {
            results.add(event.registerTag(stats, "mana", TagType.INT));
            results.add(event.registerTrait(stats,
                    TraitDefinition.printable("mana_bar", "<blue>Mana: $1", List.of("mana")).weight(2)));
        });

        fireServerLoad();

        assertFalse(results.contains(false));
        assertInstanceOf(PrintableTrait.class, plugin.getTraitRegistry().get("mana_bar"));
    }

    @Test
    void printableTraitsWithAnUnknownValueTagAreRefused() {
        registerTrait(stats, TraitDefinition.printable("mana_bar", "Mana: $1", List.of("mana")));

        fireServerLoad();

        assertEquals(List.of(false), results);
        assertFalse(plugin.getTraitRegistry().contains("mana_bar"));
    }

    @Test
    void baseTraitsKeepTheTagsTheyReference() {
        onRegister(stats, event -> {
            results.add(event.registerTag(stats, "lethal_dice", TagType.STRING));
            results.add(event.registerTrait(stats, TraitDefinition.base("lethal").valueTags(List.of("lethal_dice"))));
            results.add(event.registerTrait(stats, TraitDefinition.base("deadly").valueTags(List.of("deadly_dice"))));
        });

        fireServerLoad();

        assertEquals(List.of(true, true, false), results, "an unregistered value tag is refused for any kind");
        assertEquals(List.of("lethal_dice"), plugin.getTraitRegistry().get("lethal").getValueTags());
    }

    @Test
    void registeredTraitListsDrawAndListLikeConfiguredOnes() {
        onRegister(stats, event -> {
            event.registerTag(stats, "lethal_dice", TagType.STRING);
            event.registerTrait(stats, TraitDefinition.base("lethal").name("Lethal").category("Weapon")
                    .valueTags(List.of("lethal_dice")));
            event.registerTrait(stats, TraitDefinition.base("agile").name("Agile").category("Weapon"));
            results.add(event.registerTrait(stats, TraitDefinition.traitList("weapon_traits", List.of("weapon"),
                    ExtraLorePosition.above(LoreSection.FUNCTIONAL)).entry("$name $ref1").inline(" / ").joined()));
        });
        fireServerLoad();
        ItemStack item = new ItemStack(Material.IRON_SWORD);
        ItemMeta meta = item.getItemMeta();
        ItemData.from(meta).setLoreSections(List.of("physical", "functional", "skill"));
        ItemData.from(meta).setTraitsText("lethal;agile;weapon_traits");
        meta.getPersistentDataContainer().set(ItemKeys.named("lethal_dice"), PersistentDataType.STRING, "1d6");
        item.setItemMeta(meta);

        ItemLoreRenderer.refresh(item);

        assertEquals(List.of(true), results);
        assertEquals(List.of("Lethal 1d6", "Agile"), SkysongItemsApi.get().traits().listed(item, "weapon_traits"));
        assertEquals("Lethal 1d6 / Agile", plain(item.getItemMeta().lore().get(2)));
        assertEquals("functional", plain(item.getItemMeta().lore().get(3)), "joined: no blank line");
        assertEquals(List.of(), SkysongItemsApi.get().traits().listed(item, "agile"), "not a trait list");
    }

    @Test
    void aRegisteredSameLineListGoesOnFromItsSectionAfterItsSeparator() {
        onRegister(stats, event -> {
            event.registerTrait(stats, TraitDefinition.base("agile").name("Agile").category("Weapon"));
            event.registerTrait(stats, TraitDefinition.traitList("weapon_traits", List.of("weapon"),
                    ExtraLorePosition.below(LoreSection.PHYSICAL)).joined().sameLine(" ~ "));
        });
        fireServerLoad();
        ItemStack item = new ItemStack(Material.IRON_SWORD);
        ItemMeta meta = item.getItemMeta();
        ItemData.from(meta).setLoreSections(List.of("physical", "functional", "skill"));
        ItemData.from(meta).setTraitsText("agile;weapon_traits");
        item.setItemMeta(meta);

        ItemLoreRenderer.refresh(item);

        assertEquals("physical ~ Agile", plain(item.getItemMeta().lore().getFirst()), "same line wins over joined");
    }

    private static String plain(Component line) {
        return PlainTextComponentSerializer.plainText().serialize(line);
    }

    @Test
    void renameTraitsKeepTheirPrefix() {
        registerTrait(stats, TraitDefinition.rename("cantrip", "<gray>[Cantrip]"));

        fireServerLoad();

        RenameTrait trait = assertInstanceOf(RenameTrait.class,
                plugin.getTraitRegistry().get("cantrip"));
        assertEquals("<gray>[Cantrip]", trait.getTag());
    }

    @Test
    void aConfiguredTraitIsKept() {
        registerTrait(stats, TraitDefinition.base("charges"));

        fireServerLoad();

        assertEquals(List.of(true), results);
        assertInstanceOf(PrintableTrait.class, plugin.getTraitRegistry().get("charges"));
        assertNull(plugin.getTraitRegistry().ownerOf("charges"));
    }

    @Test
    void aTraitAnotherPluginRegisteredIsRefused() {
        Plugin other = MockBukkit.createMockPlugin("OtherPlugin");
        registerTrait(stats, TraitDefinition.base("bearer"));
        registerTrait(other, TraitDefinition.base("bearer"));

        fireServerLoad();

        assertEquals(List.of(true, false), results);
        assertEquals("SkysongStats", plugin.getTraitRegistry().ownerOf("bearer"));
    }

    @Test
    void disablingAPluginDropsOnlyItsEntries() {
        registerTag(stats, "mana", TagType.INT);
        registerTrait(stats, TraitDefinition.base("bearer").category("Stats"));
        fireServerLoad();

        server.getPluginManager().callEvent(new PluginDisableEvent(stats));

        assertFalse(plugin.getTagRegistry().contains("mana"));
        assertFalse(plugin.getTraitRegistry().contains("bearer"));
        assertFalse(plugin.getTraitRegistry().getTraitTypes().contains("Stats"));
        assertTrue(plugin.getTagRegistry().contains("arcrot"));
        assertTrue(plugin.getTraitRegistry().contains("charges"));
    }

    @Test
    void everyLoadAsksThePluginsAgain() {
        RegisterListener listener = new RegisterListener(event -> event.registerTag(stats, "mana", TagType.INT));
        server.getPluginManager().registerEvents(listener, stats);
        fireServerLoad();

        HandlerList.unregisterAll(listener);
        plugin.reloadRegistries();

        assertFalse(plugin.getTagRegistry().contains("mana"));
    }

    @Test
    void siReloadKeepsPluginEntries() {
        registerTag(stats, "mana", TagType.INT);
        fireServerLoad();
        PlayerMock player = server.addPlayer();
        player.addAttachment(plugin, "skysongitems.reload", true);
        Command command = plugin.getCommand("skysongitems");

        new ReloadCommand().onCommand(player, command, "si", new String[0]);

        assertTrue(plugin.getTagRegistry().contains("mana"));
        assertFalse(results.contains(false));
    }

    /** Hands each register event to a test's registration code. */
    private static final class RegisterListener implements Listener {
        private final Consumer<SkysongItemsRegisterEvent> registration;

        RegisterListener(Consumer<SkysongItemsRegisterEvent> registration) {
            this.registration = registration;
        }

        @EventHandler
        public void onRegister(SkysongItemsRegisterEvent event) {
            registration.accept(event);
        }
    }

    /** Runs a check on each ready event. */
    private static final class ReadyListener implements Listener {
        private final Runnable check;

        ReadyListener(Runnable check) {
            this.check = check;
        }

        @EventHandler
        public void onReady(SkysongItemsReadyEvent event) {
            check.run();
        }
    }
}
