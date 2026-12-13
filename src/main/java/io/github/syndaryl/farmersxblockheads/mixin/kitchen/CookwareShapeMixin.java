package io.github.syndaryl.farmersxblockheads.mixin.kitchen;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenProcessors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vectorwing.farmersdelight.common.block.CookingPotBlock;
import vectorwing.farmersdelight.common.block.SkilletBlock;

/** Seats the pot and skillet outline 1px down on CFB blocks (not cooking tables). */
@Mixin({SkilletBlock.class, CookingPotBlock.class})
public abstract class CookwareShapeMixin {
    @ModifyReturnValue(method = "getShape", at = @At("RETURN"))
    private VoxelShape farmers_x_blockheads$seatOnCfb(VoxelShape shape, BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return FdKitchenProcessors.seatsCookware(level, pos) ? shape.move(0, -1.0 / 16.0, 0) : shape;
    }
}
