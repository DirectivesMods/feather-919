package net.minecraft.crafting.recipe;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class ShapelessRecipe implements Recipe {
    private final ItemStack result;
    private final List<ItemStack> ingredients;

    public ShapelessRecipe(ItemStack result, List<ItemStack> ingredients) {
        this.result = result;
        this.ingredients = ingredients;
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
        List<ItemStack> list = Lists.newArrayList(this.ingredients);

        for (int i = 0; i < inventory.getHeight(); i++) {
            for (int j = 0; j < inventory.getWidth(); j++) {
                ItemStack itemStack = inventory.getItem(j, i);
                if (itemStack != null) {
                    boolean bl = false;

                    for (ItemStack itemStack2 : list) {
                        if (itemStack.getItem() == itemStack2.getItem()
                            && (itemStack2.getMetadata() == 32767 || itemStack.getMetadata() == itemStack2.getMetadata())) {
                            bl = true;
                            list.remove(itemStack2);
                            break;
                        }
                    }

                    if (!bl) {
                        return false;
                    }
                }
            }
        }

        return list.isEmpty();
    }

    @Override
    public ItemStack getResult(CraftingInventory inventory) {
        return this.result.copy();
    }

    @Override
    public int size() {
        return this.ingredients.size();
    }
}
