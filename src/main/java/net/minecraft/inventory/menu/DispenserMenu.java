package net.minecraft.inventory.menu;

import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.item.ItemStack;

public class DispenserMenu extends InventoryMenu {
    private Inventory inventory;

    public DispenserMenu(Inventory playerInventory, Inventory inventory) {
        this.inventory = inventory;

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                this.addSlot(new InventorySlot(inventory, j + i * 3, 62 + j * 18, 17 + i * 18));
            }
        }

        for (int k = 0; k < 3; k++) {
            for (int l = 0; l < 9; l++) {
                this.addSlot(new InventorySlot(playerInventory, l + k * 9 + 9, 8 + l * 18, 84 + k * 18));
            }
        }

        for (int m = 0; m < 9; m++) {
            this.addSlot(new InventorySlot(playerInventory, m, 8 + m * 18, 142));
        }
    }

    @Override
    public boolean isValid(PlayerEntity player) {
        return this.inventory.isValid(player);
    }

    @Override
    public ItemStack quickMoveItem(PlayerEntity player, int slot) {
        ItemStack itemStack = null;
        InventorySlot inventorySlot = this.slots.get(slot);
        if (inventorySlot != null && inventorySlot.hasItem()) {
            ItemStack itemStack2 = inventorySlot.getItem();
            itemStack = itemStack2.copy();
            if (slot < 9) {
                if (!this.moveItem(itemStack2, 9, 45, true)) {
                    return null;
                }
            } else if (!this.moveItem(itemStack2, 0, 9, false)) {
                return null;
            }

            if (itemStack2.size == 0) {
                inventorySlot.setItem(null);
            } else {
                inventorySlot.markDirty();
            }

            if (itemStack2.size == itemStack.size) {
                return null;
            }

            inventorySlot.onItemRemoved(player, itemStack2);
        }

        return itemStack;
    }
}
