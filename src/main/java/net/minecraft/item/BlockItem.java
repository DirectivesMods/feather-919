package net.minecraft.item;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;
import net.ornithemc.feather.constants.SetBlockFlags;

public class BlockItem extends Item {
    protected final Block block;

    public BlockItem(Block block) {
        this.block = block;
    }

    public BlockItem setKey(String key) {
        super.setKey(key);
        return this;
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        BlockState blockState = world.getBlockState(pos);
        Block block = blockState.getBlock();
        if (!block.canBeReplaced(world, pos)) {
            pos = pos.offset(face);
        }

        if (stack.size == 0) {
            return false;
        }

        if (!player.canUseItemOn(pos, face, stack)) {
            return false;
        }

        if (world.canPlace(this.block, pos, false, face, null, stack)) {
            int i = this.getBlockMetadata(stack.getMetadata());
            BlockState blockState2 = this.block.getPlacementState(world, pos, face, faceX, faceY, faceZ, i, player);
            if (world.setBlockState(pos, blockState2, SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS)) {
                blockState2 = world.getBlockState(pos);
                if (blockState2.getBlock() == this.block) {
                    setBlockNbt(world, player, pos, stack);
                    this.block.onPlaced(world, pos, blockState2, player, stack);
                }

                world.playSound(
                    pos.getX() + 0.5F,
                    pos.getY() + 0.5F,
                    pos.getZ() + 0.5F,
                    this.block.sounds.getPlaceSound(),
                    (this.block.sounds.getVolume() + 1.0F) / 2.0F,
                    this.block.sounds.getPitch() * 0.8F
                );
                stack.size--;
            }

            return true;
        } else {
            return false;
        }
    }

    public static boolean setBlockNbt(World world, PlayerEntity player, BlockPos pos, ItemStack stack) {
        MinecraftServer minecraftServer = MinecraftServer.getInstance();
        if (minecraftServer == null) {
            return false;
        }

        if (stack.hasNbt() && stack.getNbt().contains("BlockEntityTag", NbtTypes.COMPOUND)) {
            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (blockEntity != null) {
                if (!world.isClient && blockEntity.requireOpForPlacingWithNbt() && !minecraftServer.getPlayerManager().isOp(player.getGameProfile())) {
                    return false;
                }

                NbtCompound nbtCompound = new NbtCompound();
                NbtCompound nbtCompound2 = (NbtCompound)nbtCompound.copy();
                blockEntity.writeNbt(nbtCompound);
                NbtCompound nbtCompound3 = (NbtCompound)stack.getNbt().get("BlockEntityTag");
                nbtCompound.merge(nbtCompound3);
                nbtCompound.putInt("x", pos.getX());
                nbtCompound.putInt("y", pos.getY());
                nbtCompound.putInt("z", pos.getZ());
                if (!nbtCompound.equals(nbtCompound2)) {
                    blockEntity.readNbt(nbtCompound);
                    blockEntity.markDirty();
                    return true;
                }
            }
        }

        return false;
    }

    public boolean onPlace(World world, BlockPos pos, Direction dir, PlayerEntity player, ItemStack stack) {
        Block block = world.getBlockState(pos).getBlock();
        if (block == Blocks.SNOW_LAYER) {
            dir = Direction.UP;
        } else if (!block.canBeReplaced(world, pos)) {
            pos = pos.offset(dir);
        }

        return world.canPlace(this.block, pos, false, dir, null, stack);
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        return this.block.getTranslationKey();
    }

    @Override
    public String getTranslationKey() {
        return this.block.getTranslationKey();
    }

    @Override
    public CreativeModeTab getCreativeModeTab() {
        return this.block.getCreativeModeTab();
    }

    @Override
    public void addToCreativeMenu(Item item, CreativeModeTab tab, List<ItemStack> inventory) {
        this.block.addToCreativeMenu(item, tab, inventory);
    }

    public Block getBlock() {
        return this.block;
    }
}
