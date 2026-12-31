package net.minecraft.crafting.recipe;

import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

public class ShapedRecipe implements Recipe {
    private final int width;
    private final int height;
    private final ItemStack[] ingredients;
    private final ItemStack result;
    private boolean copyNbt;

    public ShapedRecipe(int width, int height, ItemStack[] ingredients, ItemStack result) {
        this.width = width;
        this.height = height;
        this.ingredients = ingredients;
        this.result = result;
    }

    @Override
    public ItemStack getResult() {
        return this.result;
    }

    @Override
    public ItemStack[] getRemainder(CraftingInventory inventory) {
        ItemStack[] itemStacks = new ItemStack[inventory.getSize()];

        for (int i = 0; i < itemStacks.length; i++) {
            ItemStack itemStack = inventory.getItem(i);
            if (itemStack != null && itemStack.getItem().hasRecipeRemainder()) {
                itemStacks[i] = new ItemStack(itemStack.getItem().getRecipeRemainder());
            }
        }

        return itemStacks;
    }

    @Override
    public boolean matches(CraftingInventory inventory, World world) {
        for (int i = 0; i <= 3 - this.width; i++) {
            for (int j = 0; j <= 3 - this.height; j++) {
                if (this.matches(inventory, i, j, true)) {
                    return true;
                }

                if (this.matches(inventory, i, j, false)) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean matches(CraftingInventory inventory, int x, int y, boolean rotate) {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                int k = i - x;
                int l = j - y;
                ItemStack itemStack = null;
                if (k >= 0 && l >= 0 && k < this.width && l < this.height) {
                    if (rotate) {
                        itemStack = this.ingredients[this.width - k - 1 + l * this.width];
                    } else {
                        itemStack = this.ingredients[k + l * this.width];
                    }
                }

                ItemStack itemStack2 = inventory.getItem(i, j);
                if (itemStack2 != null || itemStack != null) {
                    if (itemStack2 == null && itemStack != null || itemStack2 != null && itemStack == null) {
                        return false;
                    }

                    if (itemStack.getItem() != itemStack2.getItem()) {
                        return false;
                    }

                    if (itemStack.getMetadata() != 32767 && itemStack.getMetadata() != itemStack2.getMetadata()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    @Override
    public ItemStack getResult(CraftingInventory inventory) {
        ItemStack itemStack = this.getResult().copy();
        if (this.copyNbt) {
            for (int i = 0; i < inventory.getSize(); i++) {
                ItemStack itemStack2 = inventory.getItem(i);
                if (itemStack2 != null && itemStack2.hasNbt()) {
                    itemStack.setNbt((NbtCompound)itemStack2.getNbt().copy());
                }
            }
        }

        return itemStack;
    }

    @Override
    public int size() {
        return this.width * this.height;
    }
}
