package io.github.syndaryl.farmersxblockheads.compat.minersdelight;

import com.sammy.minersdelight.content.block.copper_pot.CopperPotBlockEntity;
import com.sammy.minersdelight.content.data.CupConversionDataMap;
import com.sammy.minersdelight.setup.MDBlockEntities;
import io.github.syndaryl.farmersxblockheads.kitchen.CheckedPotItemProcessor;
import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenProcessors;
import io.github.syndaryl.farmersxblockheads.kitchen.PotProcessor;
import io.github.syndaryl.farmersxblockheads.kitchen.PotSlots;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProcessor;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

/**
 * Miner's Delight support. Only called when MD is loaded, so no MD class is touched otherwise.
 *
 * <ul>
 *   <li>Copper pot: a small FD pot (4 ingredient slots) that cooks FD's own pot recipes. Same join and
 *   heat rules as the FD pot. The kitchen's pot handler tries each pot, so 5 and 6 ingredient recipes go to
 *   an FD pot. Soups come out of the copper pot as MD's cup versions, served in copper cups.</li>
 *   <li>Sticky basket joins as storage through {@code data/cookingforblockheads}.</li>
 * </ul>
 */
public final class MinersDelightKitchen {
    public static final String MOD_ID = "minersdelight";
    private static final int INPUT_SLOTS = 4;

    private MinersDelightKitchen() {
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(FdKitchenProcessors.KITCHEN_ITEM_PROCESSOR, MDBlockEntities.COPPER_POT.get(), (pot, ctx) -> copperPot(pot));
        event.registerBlockEntity(FdKitchenProcessors.KITCHEN_ITEM_PROVIDER, MDBlockEntities.COPPER_POT.get(), (pot, ctx) -> pot.getLevel() != null
                && FdKitchenProcessors.cookwareJoins(pot.getLevel(), pot.getBlockPos(), pot.isHeated(pot.getLevel(), pot.getBlockPos()))
                ? FdKitchenProcessors.mealProvider(pot, slots(pot)) : null);
    }

    @Nullable
    private static KitchenItemProcessor copperPot(CopperPotBlockEntity pot) {
        final Level level = pot.getLevel();
        if (level == null) {
            return null;
        }
        final boolean heated = pot.isHeated(level, pot.getBlockPos());
        if (!FdKitchenProcessors.cookwareJoins(level, pot.getBlockPos(), heated)) {
            return null;
        }
        if (!heated) {
            return FdKitchenProcessors.INACTIVE;
        }
        // The UP side inserts into the four ingredient slots.
        final var itemHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, pot.getBlockPos(), Direction.UP);
        if (itemHandler == null) {
            return FdKitchenProcessors.INACTIVE;
        }
        return new PotProcessor(slots(pot), new CheckedPotItemProcessor(ModRecipeTypes.COOKING.get(), level, itemHandler, INPUT_SLOTS));
    }

    static PotSlots slots(CopperPotBlockEntity pot) {
        return PotSlots.of(pot, pot.getInventory(), pot::getContainer, CopperPotBlockEntity.MEAL_DISPLAY_SLOT,
                        CopperPotBlockEntity.CONTAINER_SLOT, CopperPotBlockEntity.OUTPUT_SLOT)
                .withMealFor(result -> CupConversionDataMap.getCupVariant(result).orElse(result));
    }
}
