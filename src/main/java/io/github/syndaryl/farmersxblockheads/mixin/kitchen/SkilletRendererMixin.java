package io.github.syndaryl.farmersxblockheads.mixin.kitchen;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.syndaryl.farmersxblockheads.kitchen.FdKitchenProcessors;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vectorwing.farmersdelight.client.renderer.SkilletRenderer;
import vectorwing.farmersdelight.common.block.entity.SkilletBlockEntity;

/** Drops the skillet's contents 1px on CFB blocks (not cooking tables), matching the seated shape. */
@Mixin(SkilletRenderer.class)
public abstract class SkilletRendererMixin {
    @Inject(method = "render(Lvectorwing/farmersdelight/common/block/entity/SkilletBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At("HEAD"))
    private void farmers_x_blockheads$seat(SkilletBlockEntity skillet, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        if (skillet.getLevel() != null && FdKitchenProcessors.seatsCookware(skillet.getLevel(), skillet.getBlockPos())) {
            poseStack.translate(0.0f, -1.0f / 16.0f, 0.0f);
        }
    }
}
