package io.github.syndaryl.farmersxblockheads.mixin.kitchen;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenProcessors;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vectorwing.farmersdelight.client.renderer.CuttingBoardRenderer;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;

/** Drops items on a counter-mounted cutting board 1px, matching the seated block. */
@Mixin(CuttingBoardRenderer.class)
public abstract class CuttingBoardRendererMixin {
    @Inject(method = "render(Lvectorwing/farmersdelight/common/block/entity/CuttingBoardBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At("HEAD"))
    private void farmers_x_blockheads$seat(CuttingBoardBlockEntity board, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        if (board.getLevel() != null && FdKitchenProcessors.onCounter(board.getLevel(), board.getBlockPos())) {
            poseStack.translate(0.0f, -1.0f / 16.0f, 0.0f);
        }
    }
}
