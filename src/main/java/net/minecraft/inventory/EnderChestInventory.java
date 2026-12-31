package net.minecraft.inventory;

import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

public class EnderChestInventory extends SimpleInventory {
    private EnderChestBlockEntity enderChest;

    public EnderChestInventory() {
        super("container.enderchest", false, 27);
    }

    public void setCurrentBlockEntity(EnderChestBlockEntity enderChest) {
        this.enderChest = enderChest;
    }

    public void readNbt(NbtList list) {
        for (int i = 0; i < this.getSize(); i++) {
            this.setItem(i, null);
        }

        for (int j = 0; j < list.size(); j++) {
            NbtCompound nbtCompound = list.getCompound(j);
            int k = nbtCompound.getByte("Slot") & 255;
            if (k >= 0 && k < this.getSize()) {
                this.setItem(k, ItemStack.fromNbt(nbtCompound));
            }
        }
    }

    public NbtList toNbt() {
        NbtList nbtList = new NbtList();

        for (int i = 0; i < this.getSize(); i++) {
            ItemStack itemStack = this.getItem(i);
            if (itemStack != null) {
                NbtCompound nbtCompound = new NbtCompound();
                nbtCompound.putByte("Slot", (byte)i);
                itemStack.writeNbt(nbtCompound);
                nbtList.addElement(nbtCompound);
            }
        }

        return nbtList;
    }

    @Override
    public boolean isValid(PlayerEntity player) {
        return this.enderChest != null && !this.enderChest.isValid(player) ? false : super.isValid(player);
    }

    @Override
    public void onOpen(PlayerEntity player) {
        if (this.enderChest != null) {
            this.enderChest.onOpen();
        }

        super.onOpen(player);
    }

    @Override
    public void onClose(PlayerEntity player) {
        if (this.enderChest != null) {
            this.enderChest.onClose();
        }

        super.onClose(player);
        this.enderChest = null;
    }
}
