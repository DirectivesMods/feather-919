package net.minecraft.item;

import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.stat.Stats;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;

public class BookAndQuillItem extends Item {
    public BookAndQuillItem() {
        this.setMaxStackSize(1);
    }

    @Override
    public ItemStack startUsing(ItemStack stack, World world, PlayerEntity player) {
        player.openEditBookScreen(stack);
        player.incrementStat(Stats.ITEMS_USED[Item.getId(this)]);
        return stack;
    }

    public static boolean isValid(NbtCompound tag) {
        if (tag == null) {
            return false;
        }

        if (!tag.contains("pages", NbtTypes.LIST)) {
            return false;
        }

        NbtList nbtList = tag.getList("pages", NbtTypes.STRING);

        for (int i = 0; i < nbtList.size(); i++) {
            String string = nbtList.getString(i);
            if (string == null) {
                return false;
            }

            if (string.length() > 32767) {
                return false;
            }
        }

        return true;
    }
}
