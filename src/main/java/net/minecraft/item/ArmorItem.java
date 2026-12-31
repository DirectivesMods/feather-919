package net.minecraft.item;

import com.google.common.base.Predicates;
import java.util.List;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.dispenser.DispenseBehavior;
import net.minecraft.block.dispenser.DispenseItemBehavior;
import net.minecraft.entity.EntityFilter;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.mob.MobEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.IBlockSource;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;

public class ArmorItem extends Item {
    private static final int[] BASE_DURABILITY = new int[]{11, 16, 15, 13};
    public static final String[] EMPTY_SLOTS = new String[]{
        "minecraft:items/empty_armor_slot_helmet",
        "minecraft:items/empty_armor_slot_chestplate",
        "minecraft:items/empty_armor_slot_leggings",
        "minecraft:items/empty_armor_slot_boots"
    };
    private static final DispenseBehavior DISPENSE_BEHAVIOR = new DispenseItemBehavior() {
        @Override
        protected ItemStack dispenseItem(IBlockSource source, ItemStack item) {
            BlockPos blockPos = source.getPos().offset(DispenserBlock.getDirection(source.getBlockMetadata()));
            int i = blockPos.getX();
            int j = blockPos.getY();
            int k = blockPos.getZ();
            Box box = new Box(i, j, k, i + 1, j + 1, k + 1);
            List<LivingEntity> list = source.getWorld()
                .getEntitiesOfType(LivingEntity.class, box, Predicates.and(EntityFilter.NOT_SPECTATOR, new EntityFilter.CanPickUpItemsFilter(item)));
            if (list.size() > 0) {
                LivingEntity livingEntity = list.get(0);
                int l = livingEntity instanceof PlayerEntity ? 1 : 0;
                int m = MobEntity.getEquipmentSlot(item);
                ItemStack itemStack = item.copy();
                itemStack.size = 1;
                livingEntity.setEquipment(m - l, itemStack);
                if (livingEntity instanceof MobEntity) {
                    ((MobEntity)livingEntity).setInventoryDropChances(m, 2.0F);
                }

                item.size--;
                return item;
            } else {
                return super.dispenseItem(source, item);
            }
        }
    };
    public final int slot;
    public final int protection;
    public final int material;
    private final ArmorItem.Tier tier;

    public ArmorItem(ArmorItem.Tier material, int materialId, int slot) {
        this.tier = material;
        this.slot = slot;
        this.material = materialId;
        this.protection = material.getProtection(slot);
        this.setMaxDamage(material.getDurability(slot));
        this.maxStackSize = 1;
        this.setCreativeModeTab(CreativeModeTab.COMBAT);
        DispenserBlock.BEHAVIORS.put(this, DISPENSE_BEHAVIOR);
    }

    @Override
    public int getColorTint(ItemStack stack, int tint) {
        if (tint > 0) {
            return 16777215;
        }

        int i = this.getColor(stack);
        if (i < 0) {
            i = 16777215;
        }

        return i;
    }

    @Override
    public int getEnchantability() {
        return this.tier.getEnchantability();
    }

    public ArmorItem.Tier getTier() {
        return this.tier;
    }

    public boolean hasColor(ItemStack stack) {
        if (this.tier != ArmorItem.Tier.CLOTH) {
            return false;
        } else if (!stack.hasNbt()) {
            return false;
        } else {
            return !stack.getNbt().contains("display", NbtTypes.COMPOUND) ? false : stack.getNbt().getCompound("display").contains("color", NbtTypes.INT);
        }
    }

    public int getColor(ItemStack stack) {
        if (this.tier != ArmorItem.Tier.CLOTH) {
            return -1;
        }

        NbtCompound nbtCompound = stack.getNbt();
        if (nbtCompound != null) {
            NbtCompound nbtCompound2 = nbtCompound.getCompound("display");
            if (nbtCompound2 != null && nbtCompound2.contains("color", NbtTypes.INT)) {
                return nbtCompound2.getInt("color");
            }
        }

        return 10511680;
    }

    public void removeColor(ItemStack stack) {
        if (this.tier == ArmorItem.Tier.CLOTH) {
            NbtCompound nbtCompound = stack.getNbt();
            if (nbtCompound != null) {
                NbtCompound nbtCompound2 = nbtCompound.getCompound("display");
                if (nbtCompound2.contains("color")) {
                    nbtCompound2.remove("color");
                }
            }
        }
    }

    public void setColor(ItemStack stack, int color) {
        if (this.tier != ArmorItem.Tier.CLOTH) {
            throw new UnsupportedOperationException("Can't dye non-leather!");
        }

        NbtCompound nbtCompound = stack.getNbt();
        if (nbtCompound == null) {
            nbtCompound = new NbtCompound();
            stack.setNbt(nbtCompound);
        }

        NbtCompound nbtCompound2 = nbtCompound.getCompound("display");
        if (!nbtCompound.contains("display", NbtTypes.COMPOUND)) {
            nbtCompound.put("display", nbtCompound2);
        }

        nbtCompound2.putInt("color", color);
    }

    @Override
    public boolean isRepairable(ItemStack stack, ItemStack ingredient) {
        return this.tier.getRepairIngredient() == ingredient.getItem() ? true : super.isRepairable(stack, ingredient);
    }

    @Override
    public ItemStack startUsing(ItemStack stack, World world, PlayerEntity player) {
        int i = MobEntity.getEquipmentSlot(stack) - 1;
        ItemStack itemStack = player.getArmor(i);
        if (itemStack == null) {
            player.setEquipment(i, stack.copy());
            stack.size = 0;
        }

        return stack;
    }

    public enum Tier {
        CLOTH("leather", 5, new int[]{1, 3, 2, 1}, 15),
        CHAIN("chainmail", 15, new int[]{2, 5, 4, 1}, 12),
        IRON("iron", 15, new int[]{2, 6, 5, 2}, 9),
        GOLD("gold", 7, new int[]{2, 5, 3, 1}, 25),
        DIAMOND("diamond", 33, new int[]{3, 8, 6, 3}, 10);

        private final String key;
        private final int durability;
        private final int[] protection;
        private final int enchantability;

        Tier(String id, int durability, int[] protection, int enchantability) {
            this.key = id;
            this.durability = durability;
            this.protection = protection;
            this.enchantability = enchantability;
        }

        public int getDurability(int slot) {
            return ArmorItem.BASE_DURABILITY[slot] * this.durability;
        }

        public int getProtection(int slot) {
            return this.protection[slot];
        }

        public int getEnchantability() {
            return this.enchantability;
        }

        public Item getRepairIngredient() {
            if (this == CLOTH) {
                return Items.LEATHER;
            } else if (this == CHAIN) {
                return Items.IRON_INGOT;
            } else if (this == GOLD) {
                return Items.GOLD_INGOT;
            } else if (this == IRON) {
                return Items.IRON_INGOT;
            } else {
                return this == DIAMOND ? Items.DIAMOND : null;
            }
        }

        public String getKey() {
            return this.key;
        }
    }
}
