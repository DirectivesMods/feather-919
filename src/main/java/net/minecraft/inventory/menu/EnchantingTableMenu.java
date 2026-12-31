package net.minecraft.inventory.menu;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.EnchantmentEntry;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.living.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.item.DyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class EnchantingTableMenu extends InventoryMenu {
    public Inventory inventory = new SimpleInventory("Enchant", true, 2) {
        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public void markDirty() {
            super.markDirty();
            EnchantingTableMenu.this.onContentsChanged(this);
        }
    };
    private World world;
    private BlockPos pos;
    private Random random = new Random();
    public int seed;
    public int[] enchantingCosts = new int[3];
    public int[] enchantmentClues = new int[]{-1, -1, -1};

    public EnchantingTableMenu(PlayerInventory playerInventory, World world) {
        this(playerInventory, world, BlockPos.ORIGIN);
    }

    public EnchantingTableMenu(PlayerInventory playerInventory, World world, BlockPos pos) {
        this.world = world;
        this.pos = pos;
        this.seed = playerInventory.player.getEnchantingSeed();
        this.addSlot(new InventorySlot(this.inventory, 0, 15, 47) {
            @Override
            public boolean isItemAllowed(ItemStack item) {
                return true;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        this.addSlot(new InventorySlot(this.inventory, 1, 35, 47) {
            @Override
            public boolean isItemAllowed(ItemStack item) {
                return item.getItem() == Items.DYE && DyeColor.byMetadata(item.getMetadata()) == DyeColor.BLUE;
            }
        });

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) {
                this.addSlot(new InventorySlot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
            }
        }

        for (int k = 0; k < 9; k++) {
            this.addSlot(new InventorySlot(playerInventory, k, 8 + k * 18, 142));
        }
    }

    @Override
    public void addListener(InventoryMenuListener listener) {
        super.addListener(listener);
        listener.onDataChanged(this, 0, this.enchantingCosts[0]);
        listener.onDataChanged(this, 1, this.enchantingCosts[1]);
        listener.onDataChanged(this, 2, this.enchantingCosts[2]);
        listener.onDataChanged(this, 3, this.seed & -16);
        listener.onDataChanged(this, 4, this.enchantmentClues[0]);
        listener.onDataChanged(this, 5, this.enchantmentClues[1]);
        listener.onDataChanged(this, 6, this.enchantmentClues[2]);
    }

    @Override
    public void updateListeners() {
        super.updateListeners();

        for (int i = 0; i < this.listeners.size(); i++) {
            InventoryMenuListener inventoryMenuListener = this.listeners.get(i);
            inventoryMenuListener.onDataChanged(this, 0, this.enchantingCosts[0]);
            inventoryMenuListener.onDataChanged(this, 1, this.enchantingCosts[1]);
            inventoryMenuListener.onDataChanged(this, 2, this.enchantingCosts[2]);
            inventoryMenuListener.onDataChanged(this, 3, this.seed & -16);
            inventoryMenuListener.onDataChanged(this, 4, this.enchantmentClues[0]);
            inventoryMenuListener.onDataChanged(this, 5, this.enchantmentClues[1]);
            inventoryMenuListener.onDataChanged(this, 6, this.enchantmentClues[2]);
        }
    }

    @Override
    public void setData(int id, int value) {
        if (id >= 0 && id <= 2) {
            this.enchantingCosts[id] = value;
        } else if (id == 3) {
            this.seed = value;
        } else if (id >= 4 && id <= 6) {
            this.enchantmentClues[id - 4] = value;
        } else {
            super.setData(id, value);
        }
    }

    @Override
    public void onContentsChanged(Inventory inventory) {
        if (inventory == this.inventory) {
            ItemStack itemStack = inventory.getItem(0);
            if (itemStack != null && itemStack.isEnchantable()) {
                if (!this.world.isClient) {
                    int j = 0;

                    for (int k = -1; k <= 1; k++) {
                        for (int l = -1; l <= 1; l++) {
                            if ((k != 0 || l != 0) && this.world.isAir(this.pos.add(l, 0, k)) && this.world.isAir(this.pos.add(l, 1, k))) {
                                if (this.world.getBlockState(this.pos.add(l * 2, 0, k * 2)).getBlock() == Blocks.BOOKSHELF) {
                                    j++;
                                }

                                if (this.world.getBlockState(this.pos.add(l * 2, 1, k * 2)).getBlock() == Blocks.BOOKSHELF) {
                                    j++;
                                }

                                if (l != 0 && k != 0) {
                                    if (this.world.getBlockState(this.pos.add(l * 2, 0, k)).getBlock() == Blocks.BOOKSHELF) {
                                        j++;
                                    }

                                    if (this.world.getBlockState(this.pos.add(l * 2, 1, k)).getBlock() == Blocks.BOOKSHELF) {
                                        j++;
                                    }

                                    if (this.world.getBlockState(this.pos.add(l, 0, k * 2)).getBlock() == Blocks.BOOKSHELF) {
                                        j++;
                                    }

                                    if (this.world.getBlockState(this.pos.add(l, 1, k * 2)).getBlock() == Blocks.BOOKSHELF) {
                                        j++;
                                    }
                                }
                            }
                        }
                    }

                    this.random.setSeed(this.seed);

                    for (int m = 0; m < 3; m++) {
                        this.enchantingCosts[m] = EnchantmentHelper.getRequiredXpLevel(this.random, m, j, itemStack);
                        this.enchantmentClues[m] = -1;
                        if (this.enchantingCosts[m] < m + 1) {
                            this.enchantingCosts[m] = 0;
                        }
                    }

                    for (int n = 0; n < 3; n++) {
                        if (this.enchantingCosts[n] > 0) {
                            List<EnchantmentEntry> list = this.getEnchantments(itemStack, n, this.enchantingCosts[n]);
                            if (list != null && !list.isEmpty()) {
                                EnchantmentEntry enchantmentEntry = list.get(this.random.nextInt(list.size()));
                                this.enchantmentClues[n] = enchantmentEntry.enchantment.id | enchantmentEntry.level << 8;
                            }
                        }
                    }

                    this.updateListeners();
                }
            } else {
                for (int i = 0; i < 3; i++) {
                    this.enchantingCosts[i] = 0;
                    this.enchantmentClues[i] = -1;
                }
            }
        }
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        ItemStack itemStack = this.inventory.getItem(0);
        ItemStack itemStack2 = this.inventory.getItem(1);
        int i = id + 1;
        if ((itemStack2 == null || itemStack2.size < i) && !player.abilities.creativeMode) {
            return false;
        }

        if (this.enchantingCosts[id] > 0
            && itemStack != null
            && (player.xpLevel >= i && player.xpLevel >= this.enchantingCosts[id] || player.abilities.creativeMode)) {
            if (!this.world.isClient) {
                List<EnchantmentEntry> list = this.getEnchantments(itemStack, id, this.enchantingCosts[id]);
                boolean bl = itemStack.getItem() == Items.BOOK;
                if (list != null) {
                    player.applyEnchantmentCosts(i);
                    if (bl) {
                        itemStack.setItem(Items.ENCHANTED_BOOK);
                    }

                    for (int j = 0; j < list.size(); j++) {
                        EnchantmentEntry enchantmentEntry = list.get(j);
                        if (bl) {
                            Items.ENCHANTED_BOOK.addEnchantment(itemStack, enchantmentEntry);
                        } else {
                            itemStack.addEnchantment(enchantmentEntry.enchantment, enchantmentEntry.level);
                        }
                    }

                    if (!player.abilities.creativeMode) {
                        itemStack2.size -= i;
                        if (itemStack2.size <= 0) {
                            this.inventory.setItem(1, null);
                        }
                    }

                    player.incrementStat(Stats.ITEMS_ENCHANTED);
                    this.inventory.markDirty();
                    this.seed = player.getEnchantingSeed();
                    this.onContentsChanged(this.inventory);
                }
            }

            return true;
        } else {
            return false;
        }
    }

    private List<EnchantmentEntry> getEnchantments(ItemStack item, int id, int level) {
        this.random.setSeed(this.seed + id);
        List<EnchantmentEntry> list = EnchantmentHelper.getEnchantmentEntries(this.random, item, level);
        if (item.getItem() == Items.BOOK && list != null && list.size() > 1) {
            list.remove(this.random.nextInt(list.size()));
        }

        return list;
    }

    public int getLapisCount() {
        ItemStack itemStack = this.inventory.getItem(1);
        return itemStack == null ? 0 : itemStack.size;
    }

    @Override
    public void close(PlayerEntity player) {
        super.close(player);
        if (!this.world.isClient) {
            for (int i = 0; i < this.inventory.getSize(); i++) {
                ItemStack itemStack = this.inventory.removeItemQuietly(i);
                if (itemStack != null) {
                    player.dropItem(itemStack, false);
                }
            }
        }
    }

    @Override
    public boolean isValid(PlayerEntity player) {
        return this.world.getBlockState(this.pos).getBlock() != Blocks.ENCHANTING_TABLE
            ? false
            : !(player.squaredDistanceTo(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) > 64.0);
    }

    @Override
    public ItemStack quickMoveItem(PlayerEntity player, int slot) {
        ItemStack itemStack = null;
        InventorySlot inventorySlot = this.slots.get(slot);
        if (inventorySlot != null && inventorySlot.hasItem()) {
            ItemStack itemStack2 = inventorySlot.getItem();
            itemStack = itemStack2.copy();
            if (slot == 0) {
                if (!this.moveItem(itemStack2, 2, 38, true)) {
                    return null;
                }
            } else if (slot == 1) {
                if (!this.moveItem(itemStack2, 2, 38, true)) {
                    return null;
                }
            } else if (itemStack2.getItem() == Items.DYE && DyeColor.byMetadata(itemStack2.getMetadata()) == DyeColor.BLUE) {
                if (!this.moveItem(itemStack2, 1, 2, true)) {
                    return null;
                }
            } else {
                if (this.slots.get(0).hasItem() || !this.slots.get(0).isItemAllowed(itemStack2)) {
                    return null;
                }

                if (itemStack2.hasNbt() && itemStack2.size == 1) {
                    this.slots.get(0).setItem(itemStack2.copy());
                    itemStack2.size = 0;
                } else if (itemStack2.size >= 1) {
                    this.slots.get(0).setItem(new ItemStack(itemStack2.getItem(), 1, itemStack2.getMetadata()));
                    itemStack2.size--;
                }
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
