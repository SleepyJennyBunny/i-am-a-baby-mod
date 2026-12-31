package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.DiaperDesign.Pattern;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Рецепты, которые сохраняют вид предмета. */
public final class LookRecipes {
    private LookRecipes() {}

    private static boolean canWear(ItemStack stack) {
        return stack.is(MyMod.DIAPER) || stack.is(MyMod.DIAPER_PACK) || stack.is(MyMod.PACIFIER) || stack.is(MyMod.RATTLE) || stack.is(MyMod.TEETHER)
                || stack.is(MyMod.BODYSUIT) || stack.is(MyMod.TUTU) || stack.is(MyMod.TIGHTS)
                || stack.is(MyMod.SUNDRESS) || stack.is(MyMod.WARM_HAT) || stack.is(MyMod.OVERALLS) || stack.is(MyMod.RUBBER_BOOTS)
                || stack.is(MyMod.BABY_BOTTLE) || stack.is(MyMod.EMPTY_BABY_BOTTLE);
    }

    /** Предмет + угощение персонажа = предмет с персонажем. */
    public static class Decorate extends CustomRecipe {
        public Decorate(CraftingBookCategory category) {
            super(category);
        }

        private static ItemStack result(CraftingInput input) {
            ItemStack item = ItemStack.EMPTY;
            Pattern hero = null;
            for (ItemStack stack : input.items()) {
                if (stack.isEmpty()) {
                    continue;
                }
                if (canWear(stack) && item.isEmpty()) {
                    item = stack;
                    continue;
                }
                Pattern found = Pattern.HEROES.stream().filter(h -> stack.is(h.ingredient)).findFirst().orElse(null);
                if (found == null || hero != null) {
                    return ItemStack.EMPTY;
                }
                hero = found;
            }
            if (item.isEmpty() || hero == null || DiaperDesign.heroOf(item) == hero) {
                return ItemStack.EMPTY;
            }
            ItemStack out = item.copyWithCount(1);
            out.set(MyMod.DESIGN, hero);
            out.remove(MyMod.ART);
            return out;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return !result(input).isEmpty();
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            return result(input);
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return MyMod.DECORATE.get();
        }
    }

    /** Подгузник + рисунок мелками: рисунок переводится и остаётся у художника. */
    public static class DrawOn extends CustomRecipe {
        public DrawOn(CraftingBookCategory category) {
            super(category);
        }

        private static ItemStack result(CraftingInput input) {
            ItemStack diaper = ItemStack.EMPTY, drawing = ItemStack.EMPTY;
            for (ItemStack stack : input.items()) {
                if (stack.is(MyMod.DIAPER) && diaper.isEmpty()) {
                    diaper = stack;
                } else if (stack.has(MyMod.DRAWING) && drawing.isEmpty()) {
                    drawing = stack;
                } else if (!stack.isEmpty()) {
                    return ItemStack.EMPTY;
                }
            }
            return diaper.isEmpty() || drawing.isEmpty() ? ItemStack.EMPTY : com.iamababymod.diaper.DiaperArt.put(diaper.copyWithCount(1), drawing.get(MyMod.DRAWING).cells());
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return !result(input).isEmpty();
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            return result(input);
        }

        @Override
        public net.minecraft.core.NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            var left = net.minecraft.core.NonNullList.withSize(input.size(), ItemStack.EMPTY);
            for (int i = 0; i < left.size(); i++) {
                if (input.getItem(i).has(MyMod.DRAWING)) {
                    left.set(i, input.getItem(i).copyWithCount(1));
                }
            }
            return left;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return MyMod.DRAW_ON.get();
        }
    }

    /** Три пустые бутылочки + ведро молока. Если они одинаковые, вид сохраняется. */
    public static class FillBottles extends CustomRecipe {
        public FillBottles(CraftingBookCategory category) {
            super(category);
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            int bottles = 0, milk = 0;
            for (ItemStack stack : input.items()) {
                if (stack.is(MyMod.EMPTY_BABY_BOTTLE)) {
                    bottles++;
                } else if (stack.is(Items.MILK_BUCKET)) {
                    milk++;
                } else if (!stack.isEmpty()) {
                    return false;
                }
            }
            return bottles == 3 && milk == 1;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack out = new ItemStack(MyMod.BABY_BOTTLE.get(), 3);
            var empty = input.items().stream().filter(s -> s.is(MyMod.EMPTY_BABY_BOTTLE)).toList();
            return empty.stream().allMatch(s -> DiaperDesign.sameLook(s, empty.getFirst())) ? DiaperDesign.like(out, empty.getFirst()) : out;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 4;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return MyMod.FILL_BOTTLES.get();
        }
    }
}
