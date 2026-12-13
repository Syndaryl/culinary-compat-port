package io.github.syndaryl.farmersxblockheads.mixin.kitchen;

import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenProcessors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vectorwing.farmersdelight.common.block.CuttingBoardBlock;

/** Lets the cutting board sit on a CFB counter, seated 1px down into it. */
@Mixin(CuttingBoardBlock.class)
public abstract class CuttingBoardBlockMixin {
    @Unique
    private static final VoxelShape FARMERS_X_BLOCKHEADS$SEATED = Block.box(1.0, -1.0, 1.0, 15.0, 0.0, 15.0);

    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void farmers_x_blockheads$allowOnCounter(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (FdKitchenProcessors.onCounter(level, pos)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getShape", at = @At("HEAD"), cancellable = true)
    private void farmers_x_blockheads$seatOnCounter(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx, CallbackInfoReturnable<VoxelShape> cir) {
        if (FdKitchenProcessors.onCounter(level, pos)) {
            cir.setReturnValue(FARMERS_X_BLOCKHEADS$SEATED);
        }
    }
}
