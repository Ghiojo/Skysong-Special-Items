package org.skysongdev.skysongitems.integration;

import dev.jsinco.brewery.api.brew.Brew;
import dev.jsinco.brewery.api.breweries.Cauldron;
import dev.jsinco.brewery.api.structure.SinglePositionStructure;
import dev.jsinco.brewery.api.vector.BreweryLocation;
import dev.jsinco.brewery.bukkit.api.transaction.ItemSource;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Reaches TheBrewingProject's cauldrons through its own classes, which it doesn't publish,
 * as its glass bottle handling does: {@code getBreweryRegistry().getActiveSinglePositionStructure},
 * then the cauldron's {@code getUpdatedBrew}, {@code extractBrew} and {@code decrementLevel},
 * and {@code ListenerUtil.removeActiveSinglePositionStructure} once it is empty.
 * Checked against TheBrewingProject 3.5.3.
 */
final class ReflectiveBrewingCauldrons implements BrewingCauldrons {
    private static final String CAULDRON_CLASS = "dev.jsinco.brewery.bukkit.breweries.BukkitCauldron";
    private static final String LISTENER_UTIL_CLASS = "dev.jsinco.brewery.bukkit.listener.ListenerUtil";

    private final Object registry;
    private final Method activeStructure;
    private final Method updatedBrew;
    private final Method extractBrew;
    private final Method decrementLevel;
    private final Method removeStructure;

    private ReflectiveBrewingCauldrons(Object registry, Method activeStructure, Method updatedBrew, Method extractBrew,
                                       Method decrementLevel, Method removeStructure) {
        this.registry = registry;
        this.activeStructure = activeStructure;
        this.updatedBrew = updatedBrew;
        this.extractBrew = extractBrew;
        this.decrementLevel = decrementLevel;
        this.removeStructure = removeStructure;
    }

    /**
     * Finds TheBrewingProject's cauldron methods on its plugin object.
     *
     * @throws ReflectiveOperationException when this version of TheBrewingProject doesn't have them
     */
    static ReflectiveBrewingCauldrons of(Object theBrewingProject) throws ReflectiveOperationException {
        ClassLoader loader = theBrewingProject.getClass().getClassLoader();
        Object registry = theBrewingProject.getClass().getMethod("getBreweryRegistry").invoke(theBrewingProject);
        Class<?> cauldron = Class.forName(CAULDRON_CLASS, false, loader);
        Class<?> listenerUtil = Class.forName(LISTENER_UTIL_CLASS, false, loader);
        return new ReflectiveBrewingCauldrons(registry,
                registry.getClass().getMethod("getActiveSinglePositionStructure", BreweryLocation.class),
                cauldron.getMethod("getUpdatedBrew"),
                cauldron.getMethod("extractBrew", ItemSource.class),
                cauldron.getMethod("decrementLevel"),
                listenerUtil.getMethod("removeActiveSinglePositionStructure", SinglePositionStructure.class));
    }

    @Override
    public Optional<Scoopable> at(Block block) {
        BreweryLocation location = new BreweryLocation(block.getX(), block.getY(), block.getZ(), block.getWorld().getUID());
        Optional<?> found = (Optional<?>) invoke(activeStructure, registry, location);
        return found.filter(updatedBrew.getDeclaringClass()::isInstance)
                .map(structure -> new ReflectiveCauldron((Cauldron) structure));
    }

    private static Object invoke(Method method, Object target, Object... arguments) {
        try {
            return method.invoke(target, arguments);
        } catch (InvocationTargetException e) {
            throw e.getCause() instanceof RuntimeException runtime ? runtime : new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("TheBrewingProject's " + method.getName() + " can't be called", e);
        }
    }

    private final class ReflectiveCauldron implements Scoopable {
        private final Cauldron cauldron;

        private ReflectiveCauldron(Cauldron cauldron) {
            this.cauldron = cauldron;
        }

        @Override
        public Cauldron cauldron() {
            return cauldron;
        }

        @Override
        public Brew updatedBrew() {
            return (Brew) invoke(updatedBrew, cauldron);
        }

        @Override
        public ItemStack extract(ItemSource source) {
            return (ItemStack) invoke(extractBrew, cauldron, source);
        }

        @Override
        public void lowerLevel() {
            if (Boolean.TRUE.equals(invoke(decrementLevel, cauldron))) {
                invoke(removeStructure, null, cauldron);
            }
        }
    }
}
