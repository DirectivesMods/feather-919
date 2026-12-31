package net.minecraft.item;

import java.util.List;
import java.util.Random;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentEntry;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.world.gen.structure.LootEntry;
import net.ornithemc.feather.constants.NbtTypes;

public class EnchantedBookItem extends Item {
    @Override
    public boolean hasEnchantmentGlint(ItemStack stack) {
        return true;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public Rarity getRarity(ItemStack stack) {
        return this.getStoredEnchantments(stack).size() > 0 ? Rarity.UNCOMMON : super.getRarity(stack);
    }

    public NbtList getStoredEnchantments(ItemStack stack) {
        NbtCompound nbtCompound = stack.getNbt();
        return nbtCompound != null && nbtCompound.contains("StoredEnchantments", NbtTypes.LIST)
            ? (NbtList)nbtCompound.get("StoredEnchantments")
            : new NbtList();
    }

    @Override
    public void addHoverText(ItemStack stack, PlayerEntity player, List<String> tooltip, boolean advanced) {
        super.addHoverText(stack, player, tooltip, advanced);
        NbtList nbtList = this.getStoredEnchantments(stack);
        if (nbtList != null) {
            for (int i = 0; i < nbtList.size(); i++) {
                int j = nbtList.getCompound(i).getShort("id");
                int k = nbtList.getCompound(i).getShort("lvl");
                if (Enchantment.byId(j) != null) {
                    tooltip.add(Enchantment.byId(j).getName(k));
                }
            }
        }
    }

    public void addEnchantment(ItemStack stack, EnchantmentEntry enchantment) {
        NbtList nbtList = this.getStoredEnchantments(stack);
        boolean bl = true;

        for (int i = 0; i < nbtList.size(); i++) {
            NbtCompound nbtCompound = nbtList.getCompound(i);
            if (nbtCompound.getShort("id") == enchantment.enchantment.id) {
                if (nbtCompound.getShort("lvl") < enchantment.level) {
                    nbtCompound.putShort("lvl", (short)enchantment.level);
                }

                bl = false;
                break;
            }
        }

        if (bl) {
            NbtCompound nbtCompound2 = new NbtCompound();
            nbtCompound2.putShort("id", (short)enchantment.enchantment.id);
            nbtCompound2.putShort("lvl", (short)enchantment.level);
            nbtList.addElement(nbtCompound2);
        }

        if (!stack.hasNbt()) {
            stack.setNbt(new NbtCompound());
        }

        stack.getNbt().put("StoredEnchantments", nbtList);
    }

    public ItemStack withEnchantment(EnchantmentEntry enchantment) {
        ItemStack itemStack = new ItemStack(this);
        this.addEnchantment(itemStack, enchantment);
        return itemStack;
    }

    public void addToCreativeMenu(Enchantment enchantment, List<ItemStack> inventory) {
        for (int i = enchantment.getMinLevel(); i <= enchantment.getMaxLevel(); i++) {
            inventory.add(this.withEnchantment(new EnchantmentEntry(enchantment, i)));
        }
    }

    public LootEntry createLoot(Random random) {
        return this.createLoot(random, 1, 1, 1);
    }

    public LootEntry createLoot(Random random, int minItemChance, int maxItemChance, int weight) {
        ItemStack itemStack = new ItemStack(Items.BOOK, 1, 0);
        EnchantmentHelper.addRandomEnchantment(random, itemStack, 30);
        return new LootEntry(itemStack, minItemChance, maxItemChance, weight);
    }
}
