package net.minecraft.item;

import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.block.StandingSignBlock;
import net.minecraft.block.WallSignBlock;
import net.minecraft.block.entity.BannerBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.locale.I18n;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;
import net.ornithemc.feather.constants.SetBlockFlags;

public class BannerItem extends BlockItem {
    public BannerItem() {
        super(Blocks.STANDING_BANNER);
        this.maxStackSize = 16;
        this.setCreativeModeTab(CreativeModeTab.DECORATIONS);
        this.setHasCustomData(true);
        this.setMaxDamage(0);
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        if (face == Direction.DOWN) {
            return false;
        }

        if (!world.getBlockState(pos).getBlock().getMaterial().isSolid()) {
            return false;
        }

        pos = pos.offset(face);
        if (!player.canUseItemOn(pos, face, stack)) {
            return false;
        }

        if (!Blocks.STANDING_BANNER.canBePlaced(world, pos)) {
            return false;
        }

        if (world.isClient) {
            return true;
        }

        if (face == Direction.UP) {
            int i = MathHelper.floor((player.yaw + 180.0F) * 16.0F / 360.0F + 0.5) & 15;
            world.setBlockState(
                pos, Blocks.STANDING_BANNER.defaultState().set(StandingSignBlock.ROTATION, i), SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS
            );
        } else {
            world.setBlockState(
                pos, Blocks.WALL_BANNER.defaultState().set(WallSignBlock.FACING, face), SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS
            );
        }

        stack.size--;
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (blockEntity instanceof BannerBlockEntity) {
            ((BannerBlockEntity)blockEntity).set(stack);
        }

        return true;
    }

    @Override
    public String getName(ItemStack stack) {
        String string = "item.banner.";
        DyeColor dyeColor = this.getBaseColor(stack);
        string = string + dyeColor.getName() + ".name";
        return I18n.translate(string);
    }

    @Override
    public void addHoverText(ItemStack stack, PlayerEntity player, List<String> tooltip, boolean advanced) {
        NbtCompound nbtCompound = stack.getNbt("BlockEntityTag", false);
        if (nbtCompound != null && nbtCompound.contains("Patterns")) {
            NbtList nbtList = nbtCompound.getList("Patterns", NbtTypes.COMPOUND);

            for (int i = 0; i < nbtList.size() && i < 6; i++) {
                NbtCompound nbtCompound2 = nbtList.getCompound(i);
                DyeColor dyeColor = DyeColor.byMetadata(nbtCompound2.getInt("Color"));
                BannerBlockEntity.Pattern pattern = BannerBlockEntity.Pattern.byHash(nbtCompound2.getString("Pattern"));
                if (pattern != null) {
                    tooltip.add(I18n.translate("item.banner." + pattern.getKey() + "." + dyeColor.getName()));
                }
            }
        }
    }

    @Override
    public int getColorTint(ItemStack stack, int tint) {
        if (tint == 0) {
            return 16777215;
        }

        DyeColor dyeColor = this.getBaseColor(stack);
        return dyeColor.getMapColor().color;
    }

    @Override
    public void addToCreativeMenu(Item item, CreativeModeTab tab, List<ItemStack> inventory) {
        for (DyeColor dyeColor : DyeColor.values()) {
            NbtCompound nbtCompound = new NbtCompound();
            BannerBlockEntity.writeNbt(nbtCompound, dyeColor.getMetadata(), null);
            NbtCompound nbtCompound2 = new NbtCompound();
            nbtCompound2.put("BlockEntityTag", nbtCompound);
            ItemStack itemStack = new ItemStack(item, 1, dyeColor.getMetadata());
            itemStack.setNbt(nbtCompound2);
            inventory.add(itemStack);
        }
    }

    @Override
    public CreativeModeTab getCreativeModeTab() {
        return CreativeModeTab.DECORATIONS;
    }

    private DyeColor getBaseColor(ItemStack stack) {
        NbtCompound nbtCompound = stack.getNbt("BlockEntityTag", false);
        DyeColor dyeColor = null;
        if (nbtCompound != null && nbtCompound.contains("Base")) {
            dyeColor = DyeColor.byMetadata(nbtCompound.getInt("Base"));
        } else {
            dyeColor = DyeColor.byMetadata(stack.getMetadata());
        }

        return dyeColor;
    }
}
