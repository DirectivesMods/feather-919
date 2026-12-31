package net.minecraft.inventory.menu;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.List;
import java.util.Set;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.living.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

public abstract class InventoryMenu {
    public List<ItemStack> items = Lists.newArrayList();
    public List<InventorySlot> slots = Lists.newArrayList();
    public int networkId;
    private short nextInteractionId;
    private int clickDragMode = -1;
    private int clickDragStage;
    private final Set<InventorySlot> clickDragSlots = Sets.newHashSet();
    protected List<InventoryMenuListener> listeners = Lists.newArrayList();
    private Set<PlayerEntity> restrictedPlayers = Sets.newHashSet();

    protected InventorySlot addSlot(InventorySlot slot) {
        slot.index = this.slots.size();
        this.slots.add(slot);
        this.items.add(null);
        return slot;
    }

    public void addListener(InventoryMenuListener listener) {
        if (this.listeners.contains(listener)) {
            throw new IllegalArgumentException("Listener already listening");
        }

        this.listeners.add(listener);
        listener.onMenuChanged(this, this.getItems());
        this.updateListeners();
    }

    public void removeListener(InventoryMenuListener listener) {
        this.listeners.remove(listener);
    }

    public List<ItemStack> getItems() {
        List<ItemStack> list = Lists.newArrayList();

        for (int i = 0; i < this.slots.size(); i++) {
            list.add(this.slots.get(i).getItem());
        }

        return list;
    }

    public void updateListeners() {
        for (int i = 0; i < this.slots.size(); i++) {
            ItemStack itemStack = this.slots.get(i).getItem();
            ItemStack itemStack2 = this.items.get(i);
            if (!ItemStack.matches(itemStack2, itemStack)) {
                itemStack2 = itemStack == null ? null : itemStack.copy();
                this.items.set(i, itemStack2);

                for (int j = 0; j < this.listeners.size(); j++) {
                    this.listeners.get(j).onSlotChanged(this, i, itemStack2);
                }
            }
        }
    }

    public boolean onButtonClick(PlayerEntity player, int id) {
        return false;
    }

    public InventorySlot getSlot(Inventory inventory, int slot) {
        for (int i = 0; i < this.slots.size(); i++) {
            InventorySlot inventorySlot = this.slots.get(i);
            if (inventorySlot.equals(inventory, slot)) {
                return inventorySlot;
            }
        }

        return null;
    }

    public InventorySlot getSlot(int slot) {
        return this.slots.get(slot);
    }

    public ItemStack quickMoveItem(PlayerEntity player, int slot) {
        InventorySlot inventorySlot = this.slots.get(slot);
        return inventorySlot != null ? inventorySlot.getItem() : null;
    }

    public ItemStack onClickSlot(int id, int clickData, int action, PlayerEntity player) {
        ItemStack itemStack = null;
        PlayerInventory playerInventory = player.inventory;
        if (action == 5) {
            int i = this.clickDragStage;
            this.clickDragStage = unpackClickDragStage(clickData);
            if ((i != 1 || this.clickDragStage != 2) && i != this.clickDragStage) {
                this.dropClickDragging();
            } else if (playerInventory.getCursorItem() == null) {
                this.dropClickDragging();
            } else if (this.clickDragStage == 0) {
                this.clickDragMode = unpackClickDragMode(clickData);
                if (isValidClickDragMode(this.clickDragMode, player)) {
                    this.clickDragStage = 1;
                    this.clickDragSlots.clear();
                } else {
                    this.dropClickDragging();
                }
            } else if (this.clickDragStage == 1) {
                InventorySlot inventorySlot = this.slots.get(id);
                if (inventorySlot != null
                    && canClickDragInto(inventorySlot, playerInventory.getCursorItem(), true)
                    && inventorySlot.isItemAllowed(playerInventory.getCursorItem())
                    && playerInventory.getCursorItem().size > this.clickDragSlots.size()
                    && this.canClickDragInto(inventorySlot)) {
                    this.clickDragSlots.add(inventorySlot);
                }
            } else if (this.clickDragStage == 2) {
                if (!this.clickDragSlots.isEmpty()) {
                    ItemStack itemStack2 = playerInventory.getCursorItem().copy();
                    int j = playerInventory.getCursorItem().size;

                    for (InventorySlot inventorySlot2 : this.clickDragSlots) {
                        if (inventorySlot2 != null
                            && canClickDragInto(inventorySlot2, playerInventory.getCursorItem(), true)
                            && inventorySlot2.isItemAllowed(playerInventory.getCursorItem())
                            && playerInventory.getCursorItem().size >= this.clickDragSlots.size()
                            && this.canClickDragInto(inventorySlot2)) {
                            ItemStack itemStack3 = itemStack2.copy();
                            int k = inventorySlot2.hasItem() ? inventorySlot2.getItem().size : 0;
                            updateClickDragStackSize(this.clickDragSlots, this.clickDragMode, itemStack3, k);
                            if (itemStack3.size > itemStack3.getMaxSize()) {
                                itemStack3.size = itemStack3.getMaxSize();
                            }

                            if (itemStack3.size > inventorySlot2.getMaxStackSize(itemStack3)) {
                                itemStack3.size = inventorySlot2.getMaxStackSize(itemStack3);
                            }

                            j -= itemStack3.size - k;
                            inventorySlot2.setItem(itemStack3);
                        }
                    }

                    itemStack2.size = j;
                    if (itemStack2.size <= 0) {
                        itemStack2 = null;
                    }

                    playerInventory.setCursorItem(itemStack2);
                }

                this.dropClickDragging();
            } else {
                this.dropClickDragging();
            }
        } else if (this.clickDragStage != 0) {
            this.dropClickDragging();
        } else if ((action == 0 || action == 1) && (clickData == 0 || clickData == 1)) {
            if (id == -999) {
                if (playerInventory.getCursorItem() != null) {
                    if (clickData == 0) {
                        player.dropItem(playerInventory.getCursorItem(), true);
                        playerInventory.setCursorItem(null);
                    }

                    if (clickData == 1) {
                        player.dropItem(playerInventory.getCursorItem().split(1), true);
                        if (playerInventory.getCursorItem().size == 0) {
                            playerInventory.setCursorItem(null);
                        }
                    }
                }
            } else if (action == 1) {
                if (id < 0) {
                    return null;
                }

                InventorySlot inventorySlot3 = this.slots.get(id);
                if (inventorySlot3 != null && inventorySlot3.canPickUp(player)) {
                    ItemStack itemStack4 = this.quickMoveItem(player, id);
                    if (itemStack4 != null) {
                        Item item = itemStack4.getItem();
                        itemStack = itemStack4.copy();
                        if (inventorySlot3.getItem() != null && inventorySlot3.getItem().getItem() == item) {
                            this.clickSlot(id, clickData, true, player);
                        }
                    }
                }
            } else {
                if (id < 0) {
                    return null;
                }

                InventorySlot inventorySlot4 = this.slots.get(id);
                if (inventorySlot4 != null) {
                    ItemStack itemStack5 = inventorySlot4.getItem();
                    ItemStack itemStack6 = playerInventory.getCursorItem();
                    if (itemStack5 != null) {
                        itemStack = itemStack5.copy();
                    }

                    if (itemStack5 == null) {
                        if (itemStack6 != null && inventorySlot4.isItemAllowed(itemStack6)) {
                            int l = clickData == 0 ? itemStack6.size : 1;
                            if (l > inventorySlot4.getMaxStackSize(itemStack6)) {
                                l = inventorySlot4.getMaxStackSize(itemStack6);
                            }

                            if (itemStack6.size >= l) {
                                inventorySlot4.setItem(itemStack6.split(l));
                            }

                            if (itemStack6.size == 0) {
                                playerInventory.setCursorItem(null);
                            }
                        }
                    } else if (inventorySlot4.canPickUp(player)) {
                        if (itemStack6 == null) {
                            int m = clickData == 0 ? itemStack5.size : (itemStack5.size + 1) / 2;
                            ItemStack itemStack7 = inventorySlot4.removeItem(m);
                            playerInventory.setCursorItem(itemStack7);
                            if (itemStack5.size == 0) {
                                inventorySlot4.setItem(null);
                            }

                            inventorySlot4.onItemRemoved(player, playerInventory.getCursorItem());
                        } else if (inventorySlot4.isItemAllowed(itemStack6)) {
                            if (itemStack5.getItem() == itemStack6.getItem()
                                && itemStack5.getMetadata() == itemStack6.getMetadata()
                                && ItemStack.matchesNbt(itemStack5, itemStack6)) {
                                int n = clickData == 0 ? itemStack6.size : 1;
                                if (n > inventorySlot4.getMaxStackSize(itemStack6) - itemStack5.size) {
                                    n = inventorySlot4.getMaxStackSize(itemStack6) - itemStack5.size;
                                }

                                if (n > itemStack6.getMaxSize() - itemStack5.size) {
                                    n = itemStack6.getMaxSize() - itemStack5.size;
                                }

                                itemStack6.split(n);
                                if (itemStack6.size == 0) {
                                    playerInventory.setCursorItem(null);
                                }

                                itemStack5.size += n;
                            } else if (itemStack6.size <= inventorySlot4.getMaxStackSize(itemStack6)) {
                                inventorySlot4.setItem(itemStack6);
                                playerInventory.setCursorItem(itemStack5);
                            }
                        } else if (itemStack5.getItem() == itemStack6.getItem()
                            && itemStack6.getMaxSize() > 1
                            && (!itemStack5.hasCustomData() || itemStack5.getMetadata() == itemStack6.getMetadata())
                            && ItemStack.matchesNbt(itemStack5, itemStack6)) {
                            int o = itemStack5.size;
                            if (o > 0 && o + itemStack6.size <= itemStack6.getMaxSize()) {
                                itemStack6.size += o;
                                itemStack5 = inventorySlot4.removeItem(o);
                                if (itemStack5.size == 0) {
                                    inventorySlot4.setItem(null);
                                }

                                inventorySlot4.onItemRemoved(player, playerInventory.getCursorItem());
                            }
                        }
                    }

                    inventorySlot4.markDirty();
                }
            }
        } else if (action == 2 && clickData >= 0 && clickData < 9) {
            InventorySlot inventorySlot5 = this.slots.get(id);
            if (inventorySlot5.canPickUp(player)) {
                ItemStack itemStack8 = playerInventory.getItem(clickData);
                boolean bl = itemStack8 == null || inventorySlot5.inventory == playerInventory && inventorySlot5.isItemAllowed(itemStack8);
                int p = -1;
                if (!bl) {
                    p = playerInventory.getEmptySlot();
                    bl |= p > -1;
                }

                if (inventorySlot5.hasItem() && bl) {
                    ItemStack itemStack9 = inventorySlot5.getItem();
                    playerInventory.setItem(clickData, itemStack9.copy());
                    if ((inventorySlot5.inventory != playerInventory || !inventorySlot5.isItemAllowed(itemStack8)) && itemStack8 != null) {
                        if (p > -1) {
                            playerInventory.addItem(itemStack8);
                            inventorySlot5.removeItem(itemStack9.size);
                            inventorySlot5.setItem(null);
                            inventorySlot5.onItemRemoved(player, itemStack9);
                        }
                    } else {
                        inventorySlot5.removeItem(itemStack9.size);
                        inventorySlot5.setItem(itemStack8);
                        inventorySlot5.onItemRemoved(player, itemStack9);
                    }
                } else if (!inventorySlot5.hasItem() && itemStack8 != null && inventorySlot5.isItemAllowed(itemStack8)) {
                    playerInventory.setItem(clickData, null);
                    inventorySlot5.setItem(itemStack8);
                }
            }
        } else if (action == 3 && player.abilities.creativeMode && playerInventory.getCursorItem() == null && id >= 0) {
            InventorySlot inventorySlot6 = this.slots.get(id);
            if (inventorySlot6 != null && inventorySlot6.hasItem()) {
                ItemStack itemStack10 = inventorySlot6.getItem().copy();
                itemStack10.size = itemStack10.getMaxSize();
                playerInventory.setCursorItem(itemStack10);
            }
        } else if (action == 4 && playerInventory.getCursorItem() == null && id >= 0) {
            InventorySlot inventorySlot7 = this.slots.get(id);
            if (inventorySlot7 != null && inventorySlot7.hasItem() && inventorySlot7.canPickUp(player)) {
                ItemStack itemStack11 = inventorySlot7.removeItem(clickData == 0 ? 1 : inventorySlot7.getItem().size);
                inventorySlot7.onItemRemoved(player, itemStack11);
                player.dropItem(itemStack11, true);
            }
        } else if (action == 6 && id >= 0) {
            InventorySlot inventorySlot8 = this.slots.get(id);
            ItemStack itemStack12 = playerInventory.getCursorItem();
            if (itemStack12 != null && (inventorySlot8 == null || !inventorySlot8.hasItem() || !inventorySlot8.canPickUp(player))) {
                int q = clickData == 0 ? 0 : this.slots.size() - 1;
                int r = clickData == 0 ? 1 : -1;

                for (int s = 0; s < 2; s++) {
                    for (int t = q; t >= 0 && t < this.slots.size() && itemStack12.size < itemStack12.getMaxSize(); t += r) {
                        InventorySlot inventorySlot9 = this.slots.get(t);
                        if (inventorySlot9.hasItem()
                            && canClickDragInto(inventorySlot9, itemStack12, true)
                            && inventorySlot9.canPickUp(player)
                            && this.canRemoveForPickupAll(itemStack12, inventorySlot9)
                            && (s != 0 || inventorySlot9.getItem().size != inventorySlot9.getItem().getMaxSize())) {
                            int u = Math.min(itemStack12.getMaxSize() - itemStack12.size, inventorySlot9.getItem().size);
                            ItemStack itemStack13 = inventorySlot9.removeItem(u);
                            itemStack12.size += u;
                            if (itemStack13.size <= 0) {
                                inventorySlot9.setItem(null);
                            }

                            inventorySlot9.onItemRemoved(player, itemStack13);
                        }
                    }
                }
            }

            this.updateListeners();
        }

        return itemStack;
    }

    public boolean canRemoveForPickupAll(ItemStack item, InventorySlot slot) {
        return true;
    }

    protected void clickSlot(int slot, int button, boolean quickMove, PlayerEntity player) {
        this.onClickSlot(slot, button, 1, player);
    }

    public void close(PlayerEntity player) {
        PlayerInventory playerInventory = player.inventory;
        if (playerInventory.getCursorItem() != null) {
            player.dropItem(playerInventory.getCursorItem(), false);
            playerInventory.setCursorItem(null);
        }
    }

    public void onContentsChanged(Inventory inventory) {
        this.updateListeners();
    }

    public void setItem(int slot, ItemStack item) {
        this.getSlot(slot).setItem(item);
    }

    public void setItems(ItemStack[] items) {
        for (int i = 0; i < items.length; i++) {
            this.getSlot(i).setItem(items[i]);
        }
    }

    public void setData(int id, int value) {
    }

    public short nextInteractionId(PlayerInventory inventory) {
        this.nextInteractionId++;
        return this.nextInteractionId;
    }

    public boolean isSynced(PlayerEntity player) {
        return !this.restrictedPlayers.contains(player);
    }

    public void setSynced(PlayerEntity player, boolean synced) {
        if (synced) {
            this.restrictedPlayers.remove(player);
        } else {
            this.restrictedPlayers.add(player);
        }
    }

    public abstract boolean isValid(PlayerEntity player);

    protected boolean moveItem(ItemStack item, int from, int to, boolean reverse) {
        boolean bl = false;
        int i = from;
        if (reverse) {
            i = to - 1;
        }

        if (item.isStackable()) {
            while (item.size > 0 && (!reverse && i < to || reverse && i >= from)) {
                InventorySlot inventorySlot = this.slots.get(i);
                ItemStack itemStack = inventorySlot.getItem();
                if (itemStack != null
                    && itemStack.getItem() == item.getItem()
                    && (!item.hasCustomData() || item.getMetadata() == itemStack.getMetadata())
                    && ItemStack.matchesNbt(item, itemStack)) {
                    int j = itemStack.size + item.size;
                    if (j <= item.getMaxSize()) {
                        item.size = 0;
                        itemStack.size = j;
                        inventorySlot.markDirty();
                        bl = true;
                    } else if (itemStack.size < item.getMaxSize()) {
                        item.size = item.size - (item.getMaxSize() - itemStack.size);
                        itemStack.size = item.getMaxSize();
                        inventorySlot.markDirty();
                        bl = true;
                    }
                }

                if (reverse) {
                    i--;
                } else {
                    i++;
                }
            }
        }

        if (item.size > 0) {
            if (reverse) {
                i = to - 1;
            } else {
                i = from;
            }

            while (!reverse && i < to || reverse && i >= from) {
                InventorySlot inventorySlot2 = this.slots.get(i);
                ItemStack itemStack2 = inventorySlot2.getItem();
                if (itemStack2 == null) {
                    inventorySlot2.setItem(item.copy());
                    inventorySlot2.markDirty();
                    item.size = 0;
                    bl = true;
                    break;
                }

                if (reverse) {
                    i--;
                } else {
                    i++;
                }
            }
        }

        return bl;
    }

    public static int unpackClickDragMode(int clickData) {
        return clickData >> 2 & 3;
    }

    public static int unpackClickDragStage(int clickData) {
        return clickData & 3;
    }

    public static int packClickData(int clickDragStage, int clickDragMode) {
        return clickDragStage & 3 | (clickDragMode & 3) << 2;
    }

    public static boolean isValidClickDragMode(int clickDragMode, PlayerEntity player) {
        if (clickDragMode == 0) {
            return true;
        } else {
            return clickDragMode == 1 ? true : clickDragMode == 2 && player.abilities.creativeMode;
        }
    }

    protected void dropClickDragging() {
        this.clickDragStage = 0;
        this.clickDragSlots.clear();
    }

    public static boolean canClickDragInto(InventorySlot slot, ItemStack item, boolean stackable) {
        boolean bl = slot == null || !slot.hasItem();
        if (slot != null && slot.hasItem() && item != null && item.matchesItem(slot.getItem()) && ItemStack.matchesNbt(slot.getItem(), item)) {
            int var10002 = stackable ? 0 : item.size;
            bl |= slot.getItem().size + var10002 <= item.getMaxSize();
        }

        return bl;
    }

    public static void updateClickDragStackSize(Set<InventorySlot> slots, int clickDragMode, ItemStack item, int stackSize) {
        switch (clickDragMode) {
            case 0:
                item.size = MathHelper.floor((float)item.size / slots.size());
                break;
            case 1:
                item.size = 1;
                break;
            case 2:
                item.size = item.getItem().getMaxStackSize();
        }

        item.size += stackSize;
    }

    public boolean canClickDragInto(InventorySlot invSlot) {
        return true;
    }

    public static int getAnalogSignal(BlockEntity blockEntity) {
        return blockEntity instanceof Inventory ? getAnalogSignal((Inventory)blockEntity) : 0;
    }

    public static int getAnalogSignal(Inventory inventory) {
        if (inventory == null) {
            return 0;
        }

        int i = 0;
        float f = 0.0F;

        for (int j = 0; j < inventory.getSize(); j++) {
            ItemStack itemStack = inventory.getItem(j);
            if (itemStack != null) {
                f += (float)itemStack.size / Math.min(inventory.getMaxStackSize(), itemStack.getMaxSize());
                i++;
            }
        }

        f /= inventory.getSize();
        return MathHelper.floor(f * 14.0F) + (i > 0 ? 1 : 0);
    }
}
