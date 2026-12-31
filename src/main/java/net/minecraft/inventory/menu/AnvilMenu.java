package net.minecraft.inventory.menu;

import java.util.Map;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.living.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.ResultInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AnvilMenu extends InventoryMenu {
    private static final Logger LOGGER = LogManager.getLogger();
    private Inventory resultInventory = new ResultInventory();
    private Inventory repairInventory = new SimpleInventory("Repair", true, 2) {
        @Override
        public void markDirty() {
            super.markDirty();
            AnvilMenu.this.onContentsChanged(this);
        }
    };
    private World world;
    private BlockPos pos;
    public int repairCost;
    private int minRepairItemCount;
    private String itemName;
    private final PlayerEntity player;

    public AnvilMenu(PlayerInventory playerInventory, World world, PlayerEntity player) {
        this(playerInventory, world, BlockPos.ORIGIN, player);
    }

    public AnvilMenu(PlayerInventory playerInventory, World world, BlockPos pos, PlayerEntity player) {
        this.pos = pos;
        this.world = world;
        this.player = player;
        this.addSlot(new InventorySlot(this.repairInventory, 0, 27, 47));
        this.addSlot(new InventorySlot(this.repairInventory, 1, 76, 47));
        this.addSlot(new InventorySlot(this.resultInventory, 2, 134, 47) {
            @Override
            public boolean isItemAllowed(ItemStack item) {
                return false;
            }

            @Override
            public boolean canPickUp(PlayerEntity player) {
                return (player.abilities.creativeMode || player.xpLevel >= AnvilMenu.this.repairCost) && AnvilMenu.this.repairCost > 0 && this.hasItem();
            }

            @Override
            public void onItemRemoved(PlayerEntity player, ItemStack item) {
                if (!player.abilities.creativeMode) {
                    player.addXp(-AnvilMenu.this.repairCost);
                }

                AnvilMenu.this.repairInventory.setItem(0, null);
                if (AnvilMenu.this.minRepairItemCount > 0) {
                    ItemStack itemStack = AnvilMenu.this.repairInventory.getItem(1);
                    if (itemStack != null && itemStack.size > AnvilMenu.this.minRepairItemCount) {
                        itemStack.size = itemStack.size - AnvilMenu.this.minRepairItemCount;
                        AnvilMenu.this.repairInventory.setItem(1, itemStack);
                    } else {
                        AnvilMenu.this.repairInventory.setItem(1, null);
                    }
                } else {
                    AnvilMenu.this.repairInventory.setItem(1, null);
                }

                AnvilMenu.this.repairCost = 0;
                BlockState blockState = world.getBlockState(pos);
                if (!player.abilities.creativeMode && !world.isClient && blockState.getBlock() == Blocks.ANVIL && player.getRandom().nextFloat() < 0.12F) {
                    int i = blockState.get(AnvilBlock.DAMAGE);
                    if (++i > 2) {
                        world.removeBlock(pos);
                        world.doEvent(1020, pos, 0);
                    } else {
                        world.setBlockState(pos, blockState.set(AnvilBlock.DAMAGE, i), SetBlockFlags.NOTIFY_LISTENERS);
                        world.doEvent(1021, pos, 0);
                    }
                } else if (!world.isClient) {
                    world.doEvent(1021, pos, 0);
                }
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
    public void onContentsChanged(Inventory inventory) {
        super.onContentsChanged(inventory);
        if (inventory == this.repairInventory) {
            this.updateResult();
        }
    }

    public void updateResult() {
        int i = 0;
        int j = 1;
        int k = 1;
        int l = 1;
        int m = 2;
        int n = 1;
        int o = 1;
        ItemStack itemStack = this.repairInventory.getItem(0);
        this.repairCost = 1;
        int p = 0;
        int q = 0;
        int r = 0;
        if (itemStack == null) {
            this.resultInventory.setItem(0, null);
            this.repairCost = 0;
        } else {
            ItemStack itemStack2 = itemStack.copy();
            ItemStack itemStack3 = this.repairInventory.getItem(1);
            Map<Integer, Integer> map = EnchantmentHelper.getEnchantments(itemStack2);
            boolean bl = false;
            q += itemStack.getRepairCost() + (itemStack3 == null ? 0 : itemStack3.getRepairCost());
            this.minRepairItemCount = 0;
            if (itemStack3 != null) {
                bl = itemStack3.getItem() == Items.ENCHANTED_BOOK && Items.ENCHANTED_BOOK.getStoredEnchantments(itemStack3).size() > 0;
                if (itemStack2.isDamageable() && itemStack2.getItem().isRepairable(itemStack, itemStack3)) {
                    int s = Math.min(itemStack2.getDamage(), itemStack2.getMaxDamage() / 4);
                    if (s <= 0) {
                        this.resultInventory.setItem(0, null);
                        this.repairCost = 0;
                        return;
                    }

                    int t;
                    for (t = 0; s > 0 && t < itemStack3.size; t++) {
                        int u = itemStack2.getDamage() - s;
                        itemStack2.setDamage(u);
                        p++;
                        s = Math.min(itemStack2.getDamage(), itemStack2.getMaxDamage() / 4);
                    }

                    this.minRepairItemCount = t;
                } else {
                    if (!bl && (itemStack2.getItem() != itemStack3.getItem() || !itemStack2.isDamageable())) {
                        this.resultInventory.setItem(0, null);
                        this.repairCost = 0;
                        return;
                    }

                    if (itemStack2.isDamageable() && !bl) {
                        int v = itemStack.getMaxDamage() - itemStack.getDamage();
                        int w = itemStack3.getMaxDamage() - itemStack3.getDamage();
                        int x = w + itemStack2.getMaxDamage() * 12 / 100;
                        int y = v + x;
                        int z = itemStack2.getMaxDamage() - y;
                        if (z < 0) {
                            z = 0;
                        }

                        if (z < itemStack2.getMetadata()) {
                            itemStack2.setDamage(z);
                            p += 2;
                        }
                    }

                    Map<Integer, Integer> map2 = EnchantmentHelper.getEnchantments(itemStack3);

                    for (int aa : map2.keySet()) {
                        Enchantment enchantment = Enchantment.byId(aa);
                        if (enchantment != null) {
                            int ab = map.containsKey(aa) ? map.get(aa) : 0;
                            int ac = map2.get(aa);
                            ac = ab == ac ? ++ac : Math.max(ac, ab);
                            boolean bl2 = enchantment.canEnchant(itemStack);
                            if (this.player.abilities.creativeMode || itemStack.getItem() == Items.ENCHANTED_BOOK) {
                                bl2 = true;
                            }

                            for (int ad : map.keySet()) {
                                if (ad != aa && !enchantment.isCompatible(Enchantment.byId(ad))) {
                                    bl2 = false;
                                    p++;
                                }
                            }

                            if (bl2) {
                                if (ac > enchantment.getMaxLevel()) {
                                    ac = enchantment.getMaxLevel();
                                }

                                map.put(aa, ac);
                                int ae = 0;
                                switch (enchantment.getType()) {
                                    case 1:
                                        ae = 8;
                                        break;
                                    case 2:
                                        ae = 4;
                                    case 3:
                                    case 4:
                                    case 6:
                                    case 7:
                                    case 8:
                                    case 9:
                                    default:
                                        break;
                                    case 5:
                                        ae = 2;
                                        break;
                                    case 10:
                                        ae = 1;
                                }

                                if (bl) {
                                    ae = Math.max(1, ae / 2);
                                }

                                p += ae * ac;
                            }
                        }
                    }
                }
            }

            if (StringUtils.isBlank(this.itemName)) {
                if (itemStack.hasCustomHoverName()) {
                    r = 1;
                    p += r;
                    itemStack2.resetHoverName();
                }
            } else if (!this.itemName.equals(itemStack.getHoverName())) {
                r = 1;
                p += r;
                itemStack2.setHoverName(this.itemName);
            }

            this.repairCost = q + p;
            if (p <= 0) {
                itemStack2 = null;
            }

            if (r == p && r > 0 && this.repairCost >= 40) {
                this.repairCost = 39;
            }

            if (this.repairCost >= 40 && !this.player.abilities.creativeMode) {
                itemStack2 = null;
            }

            if (itemStack2 != null) {
                int af = itemStack2.getRepairCost();
                if (itemStack3 != null && af < itemStack3.getRepairCost()) {
                    af = itemStack3.getRepairCost();
                }

                af = af * 2 + 1;
                itemStack2.setRepairCost(af);
                EnchantmentHelper.setEnchantments(map, itemStack2);
            }

            this.resultInventory.setItem(0, itemStack2);
            this.updateListeners();
        }
    }

    @Override
    public void addListener(InventoryMenuListener listener) {
        super.addListener(listener);
        listener.onDataChanged(this, 0, this.repairCost);
    }

    @Override
    public void setData(int id, int value) {
        if (id == 0) {
            this.repairCost = value;
        }
    }

    @Override
    public void close(PlayerEntity player) {
        super.close(player);
        if (!this.world.isClient) {
            for (int i = 0; i < this.repairInventory.getSize(); i++) {
                ItemStack itemStack = this.repairInventory.removeItemQuietly(i);
                if (itemStack != null) {
                    player.dropItem(itemStack, false);
                }
            }
        }
    }

    @Override
    public boolean isValid(PlayerEntity player) {
        return this.world.getBlockState(this.pos).getBlock() != Blocks.ANVIL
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
            if (slot == 2) {
                if (!this.moveItem(itemStack2, 3, 39, true)) {
                    return null;
                }

                inventorySlot.onQuickMoved(itemStack2, itemStack);
            } else if (slot != 0 && slot != 1) {
                if (slot >= 3 && slot < 39 && !this.moveItem(itemStack2, 0, 2, false)) {
                    return null;
                }
            } else if (!this.moveItem(itemStack2, 3, 39, false)) {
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

    public void setItemName(String name) {
        this.itemName = name;
        if (this.getSlot(2).hasItem()) {
            ItemStack itemStack = this.getSlot(2).getItem();
            if (StringUtils.isBlank(name)) {
                itemStack.resetHoverName();
            } else {
                itemStack.setHoverName(this.itemName);
            }
        }

        this.updateResult();
    }
}
