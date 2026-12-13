package io.github.syndaryl.farmersxblockheads;

import com.mojang.logging.LogUtils;
import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenCompat;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Entry point. Joins Farmer's Delight blocks to Cooking for Blockheads kitchens.
 *
 * <p>Kitchen membership for FD cabinets is data-driven (see
 * {@code data/cookingforblockheads/tags/block/kitchen_item_providers.json}).
 * Pot, skillet and cutting board join through a KitchenItemProcessor capability
 * (package {@code .kitchen}), because they only count when on a heat source or counter.
 */
@Mod(FarmersXBlockheads.MOD_ID)
public final class FarmersXBlockheads {
    public static final String MOD_ID = "farmers_x_blockheads";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FarmersXBlockheads(IEventBus modBus, ModContainer container) {
        LOGGER.info("Farmer's Delight x Cooking for Blockheads loading");
        FdKitchenCompat.init(modBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
