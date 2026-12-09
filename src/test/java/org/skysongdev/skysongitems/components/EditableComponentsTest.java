package org.skysongdev.skysongitems.components;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.skysongdev.skysongitems.testsupport.MockBukkitTest;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests how each kind of component value is typed, refused and shown again. */
class EditableComponentsTest extends MockBukkitTest {
    private final EditableComponents components = EditableComponents.builtIn();

    private static List<String> words(String typed) {
        return typed.isEmpty() ? List.of() : Arrays.asList(typed.split(" "));
    }

    /** Sets the typed value on a stick and returns it as the item now shows it. */
    private String setAndShow(String componentId, String typed) {
        ItemStack item = new ItemStack(Material.STICK);
        EditableComponent<?> component = components.find(componentId).orElseThrow();
        component.set(item, words(typed));
        return component.describeOn(item).orElseThrow();
    }

    private String refusal(String componentId, String typed) {
        EditableComponent<?> component = components.find(componentId).orElseThrow();
        return assertThrows(InvalidComponentValue.class, () -> component.parse(words(typed))).getMessage();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            max_stack_size             | 16                    | 16
            swing_animation            | stab 8                | stab 8
            tooltip_display            | hide enchantments     | hide enchantments
            rarity                     | EPIC                  | epic
            enchantment_glint_override | false                 | false
            tooltip_style              | skysong:dark          | skysong:dark
            unbreakable                | ''                    | on
            glider                     | ''                    | on
            intangible_projectile      | ''                    | on
            use_cooldown               | 2.5 skysong:wands     | 2.5 skysong:wands
            minimum_attack_charge      | 0.5                   | 0.5
            damage_type                | magic                 | minecraft:magic
            weapon                     | damage_per_attack=2 disable_blocking=1.5 | damage_per_attack=2 disable_blocking=1.5
            max_damage                 | 250                   | 250
            damage                     | 10                    | 10
            repair_cost                | 3                     | 3
            enchantable                | 15                    | 15
            consumable                 | seconds=0.8 animation=drink | seconds=0.8 animation=drink sound=minecraft:entity.generic.eat particles=true
            food                       | nutrition=6 saturation=7.2  | nutrition=6 saturation=7.2 always_eat=false
            equippable                 | slot=head asset=skysong:crown | slot=head asset=skysong:crown sound=minecraft:item.armor.equip_generic dispensable=true swappable=true damage_on_hurt=true equip_on_interact=false shearable=false shear_sound=minecraft:item.shears.snip
            tool                       | speed=2 damage_per_block=0  | speed=2 damage_per_block=0 creative_destroy=true
            """)
    void eachComponentShowsItsValueTheWayItIsTyped(String componentId, String typed, String shown) {
        assertEquals(shown, setAndShow(componentId, typed));
    }

    @Test
    void namedValuesCanComeInAnyOrderAndTheRestKeepTheirDefaults() {
        String shown = setAndShow("use_effects", "speed=0.5 can_sprint=true");

        assertEquals("can_sprint=true speed=0.5 vibrations=true", shown);
        assertEquals("min=0 max=4 creative_min=0 creative_max=5 margin=0.3 mob_factor=1",
                setAndShow("attack_range", "max=4"));
    }

    @Test
    void aSwingAnimationWithoutADurationKeepsTheDefault() {
        assertEquals("whack 6", setAndShow("swing_animation", "whack"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            max_stack_size        | 100           | max_stack_size takes a whole number from 1 to 99
            max_stack_size        | lots          | max_stack_size takes a whole number from 1 to 99
            minimum_attack_charge | 2             | minimum_attack_charge takes a number from 0 to 1
            rarity                | legendary     | rarity takes common / uncommon / rare / epic
            unbreakable           | yes           | unbreakable takes no value
            unbreakable           | on on         | unbreakable takes no value
            swing_animation       | spin          | swing_animation takes none / whack / stab, then optionally a duration in ticks
            use_effects           | speed=fast    | 'use_effects takes can_sprint=true|false speed=<0-1> vibrations=true|false'
            use_effects           | jump=true     | 'use_effects takes can_sprint=true|false speed=<0-1> vibrations=true|false'
            damage_type           | not:a_type    | damage_type takes a damage type id such as minecraft:magic
            equippable            | asset=skysong:crown | 'equippable takes slot=<head|chest|legs|feet|body|saddle|mainhand|offhand> and optionally asset= sound= overlay= shear_sound= (ids), dispensable= swappable= damage_on_hurt= equip_on_interact= shearable= (true|false), entities=<type,type>'
            """)
    void aValueTheComponentDoesNotTakeIsRefusedSayingWhatItTakes(String componentId, String typed, String message) {
        assertEquals(message, refusal(componentId, typed));
    }

    @Test
    void anUnknownComponentInTheTooltipListIsNamed() {
        assertEquals("tooltip_display: there is no component called sparkles", refusal("tooltip_display", "sparkles"));
    }

    @Test
    void componentsAreFoundIgnoringCase() {
        assertEquals("max_stack_size", components.find("MAX_STACK_SIZE").orElseThrow().name());
        assertEquals(23, components.ids().size());
    }
}
