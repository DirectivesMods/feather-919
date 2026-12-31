package net.minecraft.block.entity;

import java.util.Arrays;
import java.util.List;
import net.minecraft.block.BrewingStandBlock;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.effect.PotionHelper;
import net.minecraft.entity.living.effect.StatusEffectInstance;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.living.player.PlayerInventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.inventory.menu.BrewingStandMenu;
import net.minecraft.inventory.menu.InventoryMenu;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PotionItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.Tickable;
import net.minecraft.util.math.Direction;
import net.ornithemc.feather.constants.NbtTypes;
import net.ornithemc.feather.constants.SetBlockFlags;

public class BrewingStandBlockEntity extends InventoryBlockEntity implements Tickable, SidedInventory {
    private static final int[] INGREDIENT_SLOTS = new int[]{3};
    private static final int[] POTION_SLOTS = new int[]{0, 1, 2};
    private ItemStack[] inventory = new ItemStack[4];
    private int timer;
    private boolean[] hasPotion;
    private Item ingredient;
    private String customName;

    @Override
    public String getName() {
        return this.hasCustomName() ? this.customName : "container.brewing";
    }

    @Override
    public boolean hasCustomName() {
        return this.customName != null && this.customName.length() > 0;
    }

    public void setCustomName(String name) {
        this.customName = name;
    }

    @Override
    public int getSize() {
        return this.inventory.length;
    }

    @Override
    public void tick() {
        if (this.timer > 0) {
            this.timer--;
            if (this.timer == 0) {
                this.brew();
                this.markDirty();
            } else if (!this.canBrew()) {
                this.timer = 0;
                this.markDirty();
            } else if (this.ingredient != this.inventory[3].getItem()) {
                this.timer = 0;
                this.markDirty();
            }
        } else if (this.canBrew()) {
            this.timer = 400;
            this.ingredient = this.inventory[3].getItem();
        }

        if (!this.world.isClient) {
            boolean[] bls = this.findHasPotion();
            if (!Arrays.equals(bls, this.hasPotion)) {
                this.hasPotion = bls;
                BlockState blockState = this.world.getBlockState(this.getPos());
                if (!(blockState.getBlock() instanceof BrewingStandBlock)) {
                    return;
                }

                for (int i = 0; i < BrewingStandBlock.HAS_BOTTLE.length; i++) {
                    blockState = blockState.set(BrewingStandBlock.HAS_BOTTLE[i], bls[i]);
                }

                this.world.setBlockState(this.pos, blockState, SetBlockFlags.NOTIFY_LISTENERS);
            }
        }
    }

    private boolean canBrew() {
        if (this.inventory[3] != null && this.inventory[3].size > 0) {
            ItemStack itemStack = this.inventory[3];
            if (!itemStack.getItem().isPotionIngredient(itemStack)) {
                return false;
            }

            boolean bl = false;

            for (int i = 0; i < 3; i++) {
                if (this.inventory[i] != null && this.inventory[i].getItem() == Items.POTION) {
                    int j = this.inventory[i].getMetadata();
                    int k = this.applyIngredient(j, itemStack);
                    if (!PotionItem.isSplashPotion(j) && PotionItem.isSplashPotion(k)) {
                        bl = true;
                        break;
                    }

                    List<StatusEffectInstance> list = Items.POTION.getPotionEffects(j);
                    List<StatusEffectInstance> list2 = Items.POTION.getPotionEffects(k);
                    if ((j <= 0 || list != list2) && (list == null || !list.equals(list2) && list2 != null) && j != k) {
                        bl = true;
                        break;
                    }
                }
            }

            return bl;
        } else {
            return false;
        }
    }

    private void brew() {
        if (this.canBrew()) {
            ItemStack itemStack = this.inventory[3];

            for (int i = 0; i < 3; i++) {
                if (this.inventory[i] != null && this.inventory[i].getItem() == Items.POTION) {
                    int j = this.inventory[i].getMetadata();
                    int k = this.applyIngredient(j, itemStack);
                    List<StatusEffectInstance> list = Items.POTION.getPotionEffects(j);
                    List<StatusEffectInstance> list2 = Items.POTION.getPotionEffects(k);
                    if (j > 0 && list == list2 || list != null && (list.equals(list2) || list2 == null)) {
                        if (!PotionItem.isSplashPotion(j) && PotionItem.isSplashPotion(k)) {
                            this.inventory[i].setDamage(k);
                        }
                    } else if (j != k) {
                        this.inventory[i].setDamage(k);
                    }
                }
            }

            if (itemStack.getItem().hasRecipeRemainder()) {
                this.inventory[3] = new ItemStack(itemStack.getItem().getRecipeRemainder());
            } else {
                this.inventory[3].size--;
                if (this.inventory[3].size <= 0) {
                    this.inventory[3] = null;
                }
            }
        }
    }

    private int applyIngredient(int metadata, ItemStack ingredient) {
        if (ingredient == null) {
            return metadata;
        } else {
            return ingredient.getItem().isPotionIngredient(ingredient)
                ? PotionHelper.applyIngredient(metadata, ingredient.getItem().asPotionIngredient(ingredient))
                : metadata;
        }
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        NbtList nbtList = nbt.getList("Items", NbtTypes.COMPOUND);
        this.inventory = new ItemStack[this.getSize()];

        for (int i = 0; i < nbtList.size(); i++) {
            NbtCompound nbtCompound = nbtList.getCompound(i);
            int j = nbtCompound.getByte("Slot");
            if (j >= 0 && j < this.inventory.length) {
                this.inventory[j] = ItemStack.fromNbt(nbtCompound);
            }
        }

        this.timer = nbt.getShort("BrewTime");
        if (nbt.contains("CustomName", NbtTypes.STRING)) {
            this.customName = nbt.getString("CustomName");
        }
    }

    @Override
    public void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putShort("BrewTime", (short)this.timer);
        NbtList nbtList = new NbtList();

        for (int i = 0; i < this.inventory.length; i++) {
            if (this.inventory[i] != null) {
                NbtCompound nbtCompound = new NbtCompound();
                nbtCompound.putByte("Slot", (byte)i);
                this.inventory[i].writeNbt(nbtCompound);
                nbtList.addElement(nbtCompound);
            }
        }

        nbt.put("Items", nbtList);
        if (this.hasCustomName()) {
            nbt.putString("CustomName", this.customName);
        }
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < this.inventory.length ? this.inventory[slot] : null;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot >= 0 && slot < this.inventory.length) {
            ItemStack itemStack = this.inventory[slot];
            this.inventory[slot] = null;
            return itemStack;
        } else {
            return null;
        }
    }

    @Override
    public ItemStack removeItemQuietly(int slot) {
        if (slot >= 0 && slot < this.inventory.length) {
            ItemStack itemStack = this.inventory[slot];
            this.inventory[slot] = null;
            return itemStack;
        } else {
            return null;
        }
    }

    @Override
    public void setItem(int slot, ItemStack item) {
        if (slot >= 0 && slot < this.inventory.length) {
            this.inventory[slot] = item;
        }
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public boolean isValid(PlayerEntity player) {
        return this.world.getBlockEntity(this.pos) != this
            ? false
            : !(player.squaredDistanceTo(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) > 64.0);
    }

    @Override
    public void onOpen(PlayerEntity player) {
    }

    @Override
    public void onClose(PlayerEntity player) {
    }

    @Override
    public boolean isItemAllowed(int slot, ItemStack item) {
        return slot == 3 ? item.getItem().isPotionIngredient(item) : item.getItem() == Items.POTION || item.getItem() == Items.GLASS_BOTTLE;
    }

    public boolean[] findHasPotion() {
        boolean[] bls = new boolean[3];

        for (int i = 0; i < 3; i++) {
            if (this.inventory[i] != null) {
                bls[i] = true;
            }
        }

        return bls;
    }

    @Override
    public int[] getSlots(Direction side) {
        return side == Direction.UP ? INGREDIENT_SLOTS : POTION_SLOTS;
    }

    @Override
    public boolean canPushItem(int slot, ItemStack item, Direction side) {
        return this.isItemAllowed(slot, item);
    }

    @Override
    public boolean canPullItem(int slot, ItemStack item, Direction side) {
        return true;
    }

    @Override
    public String getMenuType() {
        return "minecraft:brewing_stand";
    }

    @Override
    public InventoryMenu createMenu(PlayerInventory playerInventory, PlayerEntity player) {
        return new BrewingStandMenu(playerInventory, this);
    }

    @Override
    public int getData(int id) {
        switch (id) {
            case 0:
                return this.timer;
            default:
                return 0;
        }
    }

    @Override
    public void setData(int id, int value) {
        switch (id) {
            case 0:
                this.timer = value;
        }
    }

    @Override
    public int getDataSize() {
        return 1;
    }

    @Override
    public void clear() {
        for (int i = 0; i < this.inventory.length; i++) {
            this.inventory[i] = null;
        }
    }
}
