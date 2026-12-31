package net.minecraft.inventory.menu;

import net.minecraft.block.Blocks;
import net.minecraft.crafting.CraftingManager;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.living.player.PlayerInventory;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.ResultInventory;
import net.minecraft.inventory.slot.CraftingResultSlot;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class PlayerMenu extends InventoryMenu {
    public CraftingInventory craftingInventory = new CraftingInventory(this, 2, 2);
    public Inventory resultInventory = new ResultInventory();
    public boolean active;
    private final PlayerEntity player;

    public PlayerMenu(PlayerInventory playerInventory, boolean active, PlayerEntity player) {
        this.active = active;
        this.player = player;
        this.addSlot(new CraftingResultSlot(playerInventory.player, this.craftingInventory, this.resultInventory, 0, 144, 36));

        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                this.addSlot(new InventorySlot(this.craftingInventory, j + i * 2, 88 + j * 18, 26 + i * 18));
            }
        }

        for (int k = 0; k < 4; k++) {
            final int l = k;
            this.addSlot(new InventorySlot(playerInventory, playerInventory.getSize() - 1 - k, 8, 8 + k * 18) {
                @Override
                public int getMaxStackSize() {
                    return 1;
                }

                @Override
                public boolean isItemAllowed(ItemStack item) {
                    if (item == null) {
                        return false;
                    } else if (item.getItem() instanceof ArmorItem) {
                        return ((ArmorItem)item.getItem()).slot == l;
                    } else {
                        return item.getItem() != Item.byBlock(Blocks.PUMPKIN) && item.getItem() != Items.SKULL ? false : l == 0;
                    }
                }

                @Override
                public String getTexture() {
                    return ArmorItem.EMPTY_SLOTS[l];
                }
            });
        }

        for (int m = 0; m < 3; m++) {
            for (int n = 0; n < 9; n++) {
                this.addSlot(new InventorySlot(playerInventory, n + (m + 1) * 9, 8 + n * 18, 84 + m * 18));
            }
        }

        for (int o = 0; o < 9; o++) {
            this.addSlot(new InventorySlot(playerInventory, o, 8 + o * 18, 142));
        }

        this.onContentsChanged(this.craftingInventory);
    }

    @Override
    public void onContentsChanged(Inventory inventory) {
        this.resultInventory.setItem(0, CraftingManager.getInstance().getResult(this.craftingInventory, this.player.world));
    }

    @Override
    public void close(PlayerEntity player) {
        super.close(player);

        for (int i = 0; i < 4; i++) {
            ItemStack itemStack = this.craftingInventory.removeItemQuietly(i);
            if (itemStack != null) {
                player.dropItem(itemStack, false);
            }
        }

        this.resultInventory.setItem(0, null);
    }

    @Override
    public boolean isValid(PlayerEntity player) {
        return true;
    }

    @Override
    public ItemStack quickMoveItem(PlayerEntity player, int slot) {
        ItemStack itemStack = null;
        InventorySlot inventorySlot = this.slots.get(slot);
        if (inventorySlot != null && inventorySlot.hasItem()) {
            ItemStack itemStack2 = inventorySlot.getItem();
            itemStack = itemStack2.copy();
            if (slot == 0) {
                if (!this.moveItem(itemStack2, 9, 45, true)) {
                    return null;
                }

                inventorySlot.onQuickMoved(itemStack2, itemStack);
            } else if (slot >= 1 && slot < 5) {
                if (!this.moveItem(itemStack2, 9, 45, false)) {
                    return null;
                }
            } else if (slot >= 5 && slot < 9) {
                if (!this.moveItem(itemStack2, 9, 45, false)) {
                    return null;
                }
            } else if (itemStack.getItem() instanceof ArmorItem && !this.slots.get(5 + ((ArmorItem)itemStack.getItem()).slot).hasItem()) {
                int i = 5 + ((ArmorItem)itemStack.getItem()).slot;
                if (!this.moveItem(itemStack2, i, i + 1, false)) {
                    return null;
                }
            } else if (slot >= 9 && slot < 36) {
                if (!this.moveItem(itemStack2, 36, 45, false)) {
                    return null;
                }
            } else if (slot >= 36 && slot < 45) {
                if (!this.moveItem(itemStack2, 9, 36, false)) {
                    return null;
                }
            } else if (!this.moveItem(itemStack2, 9, 45, false)) {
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

    @Override
    public boolean canRemoveForPickupAll(ItemStack item, InventorySlot slot) {
        return slot.inventory != this.resultInventory && super.canRemoveForPickupAll(item, slot);
    }
}
