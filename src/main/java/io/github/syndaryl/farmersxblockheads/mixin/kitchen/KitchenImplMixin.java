package io.github.syndaryl.farmersxblockheads.mixin.kitchen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenProcessors;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProcessor;
import net.blay09.mods.cookingforblockheads.crafting.KitchenImpl;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;

/**
 * Keeps a cooking pot that is neither heated nor on a CFB block out of the kitchen. Our capability
 * returns null for it, but CFB's fallback processor would add the pot anyway.
 */
@Mixin(KitchenImpl.class)
public abstract class KitchenImplMixin {
    @WrapOperation(
            method = "findNeighbourCraftingBlocks",
            at = @At(value = "INVOKE", target = "Lnet/blay09/mods/balm/api/provider/ProviderUtils;getProvider(Lnet/minecraft/world/level/block/entity/BlockEntity;Ljava/lang/Class;)Ljava/lang/Object;"))
    private Object farmers_x_blockheads$dropOffHeatPot(BlockEntity blockEntity, Class<?> clazz, Operation<Object> original) {
        if (clazz == KitchenItemProcessor.class && blockEntity instanceof CookingPotBlockEntity pot && pot.getLevel() != null
                && !FdKitchenProcessors.cookwareJoins(pot.getLevel(), pot.getBlockPos(), pot.isHeated(pot.getLevel(), pot.getBlockPos()))) {
            return null;
        }
        return original.call(blockEntity, clazz);
    }
}
