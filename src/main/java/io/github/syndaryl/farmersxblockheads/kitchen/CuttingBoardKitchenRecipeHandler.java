package io.github.syndaryl.farmersxblockheads.kitchen;

import io.github.syndaryl.farmersxblockheads.mixin.kitchen.CraftingContextAccessor;
import net.blay09.mods.cookingforblockheads.api.CacheHint;
import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProvider;
import org.jetbrains.annotations.Nullable;
import net.blay09.mods.cookingforblockheads.api.KitchenRecipeHandler;
import net.blay09.mods.cookingforblockheads.crafting.CraftingContext;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.Tags;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;
import vectorwing.farmersdelight.common.registry.ModSounds;
import vectorwing.farmersdelight.common.tag.CommonTags;

import java.util.List;

/**
 * Crafts an FD cutting board recipe straight from the kitchen, as if the player had used the board:
 * takes one input item, rolls the recipe's results (with the tool's Fortune, like FD does), gives the
 * first result as the crafted item and the rest to the player, and damages the tool by 1.
 */
public class CuttingBoardKitchenRecipeHandler implements KitchenRecipeHandler<CuttingBoardRecipe> {

    @Override
    public int mapToMatrixSlot(CuttingBoardRecipe recipe, int ingredientIndex) {
        // Item to cut in the centre, tool to its right.
        return ingredientIndex == KitchenIngredients.CUTTING_TOOL ? 5 : 4;
    }

    @Override
    public ItemStack assemble(CraftingContext context, CuttingBoardRecipe recipe, List<IngredientToken> ingredientTokens, RegistryAccess registryAccess) {
        if (ingredientTokens.size() <= KitchenIngredients.CUTTING_TOOL) {
            return ItemStack.EMPTY;
        }

        final Player player = ((CraftingContextAccessor) context).farmers_x_blockheads$getPlayer();
        final IngredientToken inputToken = ingredientTokens.get(KitchenIngredients.CUTTING_INPUT);
        final IngredientToken toolToken = kitchenToolFirst(context, player, recipe, ingredientTokens.get(KitchenIngredients.CUTTING_TOOL));

        final ItemStack input = inputToken.consume();
        if (input.isEmpty()) {
            return ItemStack.EMPTY;
        }

        // Take the tool out of its slot, wear it, and put it back where it came from.
        final ItemStack tool = toolToken.consume();
        final int fortune = fortuneLevel(registryAccess, tool);
        final ItemStack toolForSound = tool.copy();
        damageTool(tool, player);
        returnItem(context, toolToken, tool);

        // Items like buckets left over from the input.
        if (input.hasCraftingRemainingItem()) {
            returnItem(context, inputToken, input.getCraftingRemainingItem());
        }

        final RandomSource random = player != null ? player.getRandom() : RandomSource.create();
        final List<ItemStack> results = recipe.rollResults(random, fortune, null);
        playSound(player, recipe, toolForSound);
        if (results.isEmpty()) {
            return ItemStack.EMPTY;
        }

        // The first result is the craft; any extra outputs go to the player's inventory.
        for (int i = 1; i < results.size(); i++) {
            context.restore(results.get(i));
        }
        return results.get(0);
    }

    /**
     * CFB searches the player's inventory first, which would wear the player's own knife while one sits
     * on the kitchen's tool rack. Prefer any matching tool stored in the kitchen; fall back to CFB's pick.
     */
    private static IngredientToken kitchenToolFirst(CraftingContext context, @Nullable Player player, CuttingBoardRecipe recipe, IngredientToken found) {
        final List<KitchenItemProvider> providers = context.getItemProviders();
        // With a player, CFB puts their inventory at index 0; everything after it is kitchen storage.
        for (int i = player != null ? 1 : 0; i < providers.size(); i++) {
            final IngredientToken token = providers.get(i).findIngredient(recipe.getTool(), List.of(), CacheHint.NONE);
            if (token != IngredientToken.EMPTY && !token.peek().isEmpty()) {
                return token;
            }
        }
        return found;
    }

    private static void returnItem(CraftingContext context, IngredientToken token, ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return;
        }
        final ItemStack rest = token.restore(itemStack);
        if (!rest.isEmpty()) {
            context.restore(rest);
        }
    }

    private static void damageTool(ItemStack tool, Player player) {
        if (!tool.isDamageableItem() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        // Applies Unbreaking; empties the stack if the tool breaks.
        tool.hurtAndBreak(1, (ServerLevel) serverPlayer.level(), serverPlayer,
                item -> serverPlayer.level().playSound(null, serverPlayer.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8f, 1f));
    }

    private static int fortuneLevel(RegistryAccess registryAccess, ItemStack tool) {
        return registryAccess.registryOrThrow(Registries.ENCHANTMENT).getHolder(Enchantments.FORTUNE)
                .map(fortune -> EnchantmentHelper.getItemEnchantmentLevel(fortune, tool))
                .orElse(0);
    }

    /** Same choice of sound as FD's cutting board, minus the block-break sounds. */
    private static void playSound(Player player, CuttingBoardRecipe recipe, ItemStack tool) {
        if (player == null) {
            return;
        }
        SoundEvent sound = recipe.getSoundEvent().orElse(null);
        float volume = 1f;
        if (sound == null) {
            if (tool.is(Tags.Items.TOOLS_SHEAR)) {
                sound = SoundEvents.SHEEP_SHEAR;
            } else if (tool.is(CommonTags.Items.TOOLS_KNIFE)) {
                sound = ModSounds.BLOCK_CUTTING_BOARD_KNIFE.get();
                volume = 0.8f;
            }
        }
        if (sound != null) {
            player.level().playSound(null, player.blockPosition(), sound, SoundSource.BLOCKS, volume, 1f);
        }
    }
}
