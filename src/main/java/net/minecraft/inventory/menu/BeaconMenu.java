package net.minecraft.inventory.menu;

import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class BeaconMenu extends InventoryMenu {
    private Inventory inventory;
    private final BeaconMenu.PaymentSlot paymentSlot;

    public BeaconMenu(Inventory player, Inventory inventory) {
        this.inventory = inventory;
        this.addSlot(this.paymentSlot = new BeaconMenu.PaymentSlot(inventory, 0, 136, 110));
        int i = 36;
        int j = 137;

        for (int k = 0; k < 3; k++) {
            for (int l = 0; l < 9; l++) {
                this.addSlot(new InventorySlot(player, l + k * 9 + 9, i + l * 18, j + k * 18));
            }
        }

        for (int m = 0; m < 9; m++) {
            this.addSlot(new InventorySlot(player, m, i + m * 18, 58 + j));
        }
    }

    @Override
    public void addListener(InventoryMenuListener listener) {
        super.addListener(listener);
        listener.updateData(this, this.inventory);
    }

    @Override
    public void setData(int id, int value) {
        this.inventory.setData(id, value);
    }

    public Inventory getBeacon() {
        return this.inventory;
    }

    @Override
    public void close(PlayerEntity player) {
        super.close(player);
        if (player != null && !player.world.isClient) {
            ItemStack itemStack = this.paymentSlot.removeItem(this.paymentSlot.getMaxStackSize());
            if (itemStack != null) {
                player.dropItem(itemStack, false);
            }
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
            if (slot == 0) {
                if (!this.moveItem(itemStack2, 1, 37, true)) {
                    return null;
                }

                inventorySlot.onQuickMoved(itemStack2, itemStack);
            } else if (!this.paymentSlot.hasItem() && this.paymentSlot.isItemAllowed(itemStack2) && itemStack2.size == 1) {
                if (!this.moveItem(itemStack2, 0, 1, false)) {
                    return null;
                }
            } else if (slot >= 1 && slot < 28) {
                if (!this.moveItem(itemStack2, 28, 37, false)) {
                    return null;
                }
            } else if (slot >= 28 && slot < 37) {
                if (!this.moveItem(itemStack2, 1, 28, false)) {
                    return null;
                }
            } else if (!this.moveItem(itemStack2, 1, 37, false)) {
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

    class PaymentSlot extends InventorySlot {
        public PaymentSlot(Inventory inventory, int slot, int x, int y) {
            super(inventory, slot, x, y);
        }

        @Override
        public boolean isItemAllowed(ItemStack item) {
            return item == null
                ? false
                : item.getItem() == Items.EMERALD
                    || item.getItem() == Items.DIAMOND
                    || item.getItem() == Items.GOLD_INGOT
                    || item.getItem() == Items.IRON_INGOT;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
