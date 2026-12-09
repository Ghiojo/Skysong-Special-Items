package org.skysongdev.skysongitems.components;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import io.papermc.paper.registry.set.RegistrySet;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.EquipmentSlot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * {@code equippable}: lets the item be worn in a slot, typed as named values where
 * {@code slot=} is required, such as {@code slot=head asset=skysong:crown}.
 */
public final class EquippableComponent extends ValuedComponent<Equippable> {
    private static final String SLOT = "slot";
    private static final String ASSET = "asset";
    private static final String SOUND = "sound";
    private static final String OVERLAY = "overlay";
    private static final String DISPENSABLE = "dispensable";
    private static final String SWAPPABLE = "swappable";
    private static final String DAMAGE_ON_HURT = "damage_on_hurt";
    private static final String EQUIP_ON_INTERACT = "equip_on_interact";
    private static final String SHEARABLE = "shearable";
    private static final String SHEAR_SOUND = "shear_sound";
    private static final String ENTITIES = "entities";
    private static final List<String> KEYS = List.of(SLOT, ASSET, SOUND, OVERLAY, DISPENSABLE, SWAPPABLE,
            DAMAGE_ON_HURT, EQUIP_ON_INTERACT, SHEARABLE, SHEAR_SOUND, ENTITIES);
    private static final Map<String, EquipmentSlot> SLOTS = slots();

    public EquippableComponent() {
        super("equippable", DataComponentTypes.EQUIPPABLE, "slot=<" + String.join("|", SLOTS.keySet())
                + "> and optionally asset= sound= overlay= shear_sound= (ids), dispensable= swappable= damage_on_hurt="
                + " equip_on_interact= shearable= (true|false), entities=<type,type>");
    }

    private static Map<String, EquipmentSlot> slots() {
        Map<String, EquipmentSlot> slots = new LinkedHashMap<>();
        slots.put("head", EquipmentSlot.HEAD);
        slots.put("chest", EquipmentSlot.CHEST);
        slots.put("legs", EquipmentSlot.LEGS);
        slots.put("feet", EquipmentSlot.FEET);
        slots.put("body", EquipmentSlot.BODY);
        slots.put("saddle", EquipmentSlot.SADDLE);
        slots.put("mainhand", EquipmentSlot.HAND);
        slots.put("offhand", EquipmentSlot.OFF_HAND);
        return slots;
    }

    @Override
    public Equippable parse(List<String> words) {
        NamedValues values = NamedValues.read(KEYS, words, this::invalid);
        List<EquipmentSlot> slot = new ArrayList<>();
        values.word(SLOT, word -> slot.add(SLOTS.get(word.toLowerCase(Locale.ROOT))));
        if (slot.isEmpty() || slot.get(0) == null) {
            throw invalid();
        }
        Equippable.Builder builder = Equippable.equippable(slot.get(0));
        values.key(ASSET, builder::assetId);
        values.key(SOUND, builder::equipSound);
        values.key(OVERLAY, builder::cameraOverlay);
        values.key(SHEAR_SOUND, builder::shearSound);
        values.bool(DISPENSABLE, builder::dispensable);
        values.bool(SWAPPABLE, builder::swappable);
        values.bool(DAMAGE_ON_HURT, builder::damageOnHurt);
        values.bool(EQUIP_ON_INTERACT, builder::equipOnInteract);
        values.bool(SHEARABLE, builder::canBeSheared);
        values.word(ENTITIES, word -> builder.allowedEntities(entities(word)));
        return builder.build();
    }

    private RegistryKeySet<EntityType> entities(String word) {
        List<TypedKey<EntityType>> keys = Arrays.stream(word.split(",")).map(this::entityKey).toList();
        return RegistrySet.keySet(RegistryKey.ENTITY_TYPE, keys);
    }

    private TypedKey<EntityType> entityKey(String word) {
        Key key = Values.key(word).orElseThrow(this::invalid);
        if (Registry.ENTITY_TYPE.get(new NamespacedKey(key.namespace(), key.value())) == null) {
            throw new InvalidComponentValue("equippable: there is no entity type called " + word);
        }
        return TypedKey.create(RegistryKey.ENTITY_TYPE, key);
    }

    @Override
    public String describe(Equippable value) {
        List<String> words = new ArrayList<>();
        words.add(SLOT + "=" + slotWord(value.slot()));
        addKey(words, ASSET, value.assetId());
        addKey(words, SOUND, value.equipSound());
        addKey(words, OVERLAY, value.cameraOverlay());
        words.add(DISPENSABLE + "=" + value.dispensable());
        words.add(SWAPPABLE + "=" + value.swappable());
        words.add(DAMAGE_ON_HURT + "=" + value.damageOnHurt());
        words.add(EQUIP_ON_INTERACT + "=" + value.equipOnInteract());
        words.add(SHEARABLE + "=" + value.canBeSheared());
        addKey(words, SHEAR_SOUND, value.shearSound());
        if (value.allowedEntities() != null) {
            words.add(ENTITIES + "=" + value.allowedEntities().values().stream()
                    .map(key -> key.key().value()).collect(Collectors.joining(",")));
        }
        return String.join(" ", words);
    }

    private static String slotWord(EquipmentSlot slot) {
        return SLOTS.entrySet().stream().filter(entry -> entry.getValue().equals(slot))
                .map(Map.Entry::getKey).findFirst().orElse(slot.name());
    }

    private static void addKey(List<String> words, String name, Key key) {
        if (key != null) {
            words.add(name + "=" + key.asString());
        }
    }

    @Override
    public List<String> suggestions(List<String> typed) {
        return NamedValues.suggestions(KEYS, typed);
    }
}
