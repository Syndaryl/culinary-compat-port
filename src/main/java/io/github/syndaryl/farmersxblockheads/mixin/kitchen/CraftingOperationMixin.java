package io.github.syndaryl.farmersxblockheads.mixin.kitchen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.syndaryl.farmersxblockheads.kitchen.KitchenIngredients;
import net.blay09.mods.cookingforblockheads.crafting.CraftingOperation;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Server side: the kitchen looks for the cutting tool as well as the item to cut. */
@Mixin(CraftingOperation.class)
public abstract class CraftingOperationMixin {
    @WrapOperation(
            method = "prepare(Z)Lnet/blay09/mods/cookingforblockheads/crafting/CraftingOperation;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/Recipe;getIngredients()Lnet/minecraft/core/NonNullList;"))
    private NonNullList<Ingredient> farmers_x_blockheads$withTool(Recipe<?> recipe, Operation<NonNullList<Ingredient>> original) {
        return KitchenIngredients.extend(recipe, original.call(recipe));
    }
}
