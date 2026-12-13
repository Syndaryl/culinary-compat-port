package io.github.syndaryl.farmersxblockheads.kitchen;

import net.blay09.mods.cookingforblockheads.api.IngredientToken;
import net.blay09.mods.cookingforblockheads.api.KitchenItemProcessor;
import net.blay09.mods.cookingforblockheads.api.KitchenOperation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import vectorwing.farmersdelight.common.block.AbstractStoveBlock;
import vectorwing.farmersdelight.common.block.SkilletBlock;
import vectorwing.farmersdelight.common.block.entity.SkilletBlockEntity;
import vectorwing.farmersdelight.common.block.entity.StoveBlockEntity;

import java.util.List;
import java.util.Optional;

/**
 * A heated skillet or a lit, uncovered FD stove, offered to the kitchen for furnace (smelting) recipes.
 * One click moves as much of the clicked item as fits: a stack into the skillet, one item per free stove
 * slot. FD then cooks it with its campfire recipe, so items with no campfire recipe are refused.
 */
public abstract sealed class FireCookingProcessor implements KitchenItemProcessor {
    public static final String MOVED = "gui.farmers_x_blockheads.moved_to";
    public static final String CANNOT_COOK = "gui.farmers_x_blockheads.cannot_fire_cook";
    public static final String BUSY = "gui.farmers_x_blockheads.fire_cooking_busy";

    /** Result of a click: {@code accepted} false lets the handler try the next skillet or stove. */
    public record Result(boolean accepted, KitchenOperation operation) {
    }

    abstract boolean active();

    abstract Level level();

    /** Moves items from the token; returns how many went in. */
    abstract int insert(IngredientToken token);

    abstract Component name();

    @Override
    public boolean canProcess(RecipeType<?> recipeType) {
        return recipeType == RecipeType.SMELTING && active();
    }

    @Override
    public KitchenOperation processRecipe(Recipe<?> recipe, List<IngredientToken> ingredientTokens) {
        return tryCook(ingredientTokens).operation();
    }

    public Result tryCook(List<IngredientToken> ingredientTokens) {
        if (ingredientTokens.isEmpty()) {
            return new Result(false, KitchenOperation.EMPTY);
        }
        final IngredientToken token = ingredientTokens.getFirst();
        final ItemStack item = token.peek();
        if (campfireRecipe(level(), item).isEmpty()) {
            return new Result(false, feedback(Component.translatable(CANNOT_COOK, item.getHoverName()).withStyle(ChatFormatting.RED)));
        }
        final int moved = insert(token);
        if (moved == 0) {
            return new Result(false, feedback(Component.translatable(BUSY).withStyle(ChatFormatting.RED)));
        }
        return new Result(true, feedback(Component.translatable(MOVED, moved, item.getHoverName(), name()).withStyle(ChatFormatting.YELLOW)));
    }

    static Optional<?> campfireRecipe(Level level, ItemStack item) {
        return level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, new net.minecraft.world.item.crafting.SingleRecipeInput(item), level);
    }

    static KitchenOperation feedback(Component message) {
        return new KitchenOperation() {
            @Override
            public Optional<Component> getFeedback() {
                return Optional.of(message);
            }
        };
    }

    public static final class Skillet extends FireCookingProcessor {
        private final SkilletBlockEntity skillet;

        public Skillet(SkilletBlockEntity skillet) {
            this.skillet = skillet;
        }

        @Override
        boolean active() {
            return skillet.getLevel() != null && skillet.isHeated(skillet.getLevel(), skillet.getBlockPos())
                    && !skillet.getBlockState().getValue(SkilletBlock.WATERLOGGED);
        }

        @Override
        Level level() {
            return skillet.getLevel();
        }

        @Override
        Component name() {
            return skillet.getBlockState().getBlock().getName();
        }

        @Override
        int insert(IngredientToken token) {
            final ItemStack stored = skillet.getStoredStack();
            if (!stored.isEmpty() && !ItemStack.isSameItemSameComponents(stored, token.peek())) {
                return 0;
            }
            // How many fit, then take that many from the kitchen slot, one at a time.
            final int room = token.peek().getMaxStackSize() - stored.getCount();
            ItemStack taken = ItemStack.EMPTY;
            while (taken.getCount() < room && !token.peek().isEmpty()) {
                final ItemStack one = token.consume();
                if (one.isEmpty()) {
                    break;
                }
                if (taken.isEmpty()) {
                    taken = one;
                } else {
                    taken.grow(one.getCount());
                }
            }
            if (taken.isEmpty()) {
                return 0;
            }
            final int count = taken.getCount();
            // addItemToCook starts the cooking timer; it only accepts into an empty skillet and
            // only uses the player for failure messages, which the checks above rule out.
            final ItemStack rest = stored.isEmpty()
                    ? skillet.addItemToCook(taken, null)
                    : skillet.getInventory().insertItem(0, taken, false);
            if (!rest.isEmpty()) {
                token.restore(rest);
            }
            return count - rest.getCount();
        }
    }

    public static final class Stove extends FireCookingProcessor {
        private final StoveBlockEntity stove;

        public Stove(StoveBlockEntity stove) {
            this.stove = stove;
        }

        @Override
        boolean active() {
            final Level level = stove.getLevel();
            return level != null && stove.getBlockState().getValue(AbstractStoveBlock.LIT)
                    && !AbstractStoveBlock.isStoveTopCovered(level, stove.getBlockPos(), stove.getBlockState());
        }

        @Override
        Level level() {
            return stove.getLevel();
        }

        @Override
        Component name() {
            return stove.getBlockState().getBlock().getName();
        }

        @Override
        int insert(IngredientToken token) {
            int moved = 0;
            while (stove.getNextEmptySlot() >= 0 && !token.peek().isEmpty()) {
                final var recipe = stove.getCookingRecipe(token.peek());
                if (recipe.isEmpty()) {
                    break;
                }
                final ItemStack one = token.consume();
                if (one.isEmpty()) {
                    break;
                }
                if (!stove.placeFood(null, one, recipe.get())) {
                    token.restore(one);
                    break;
                }
                moved++;
            }
            return moved;
        }
    }
}
