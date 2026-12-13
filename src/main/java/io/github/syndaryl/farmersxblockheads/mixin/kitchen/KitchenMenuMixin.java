package io.github.syndaryl.farmersxblockheads.mixin.kitchen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.syndaryl.farmersxblockheads.kitchen.KitchenIngredients;
import net.blay09.mods.cookingforblockheads.menu.KitchenMenu;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Client side: shows the cutting tool and FD's water dough inputs in the 3x3 preview, and keeps
 * the locked-input list the same length as the server's ingredient list.
 */
@Mixin(KitchenMenu.class)
public abstract class KitchenMenuMixin {
    // Full descriptor: a bare "updateMatrixSlots" picks the no-argument overload, which never reads ingredients.
    @WrapOperation(
            method = {
                    "updateMatrixSlots(Lnet/minecraft/world/item/crafting/Recipe;Lnet/blay09/mods/cookingforblockheads/crafting/RecipeWithStatus;)V",
                    "setLockedInput"
            },
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/Recipe;getIngredients()Lnet/minecraft/core/NonNullList;"),
            require = 3)
    private NonNullList<Ingredient> farmers_x_blockheads$withExtraIngredients(Recipe<?> recipe, Operation<NonNullList<Ingredient>> original) {
        return KitchenIngredients.extend(recipe, original.call(recipe));
    }
}
