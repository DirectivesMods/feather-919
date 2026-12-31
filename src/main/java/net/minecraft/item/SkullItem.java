package net.minecraft.item;

import com.mojang.authlib.GameProfile;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.SkullBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SkullBlockEntity;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.locale.I18n;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;
import net.ornithemc.feather.constants.SetBlockFlags;

public class SkullItem extends Item {
    private static final String[] SKULL_TYPES = new String[]{"skeleton", "wither", "zombie", "char", "creeper"};

    public SkullItem() {
        this.setCreativeModeTab(CreativeModeTab.DECORATIONS);
        this.setMaxDamage(0);
        this.setHasCustomData(true);
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        if (face == Direction.DOWN) {
            return false;
        }

        BlockState blockState = world.getBlockState(pos);
        Block block = blockState.getBlock();
        boolean bl = block.canBeReplaced(world, pos);
        if (!bl) {
            if (!world.getBlockState(pos).getBlock().getMaterial().isSolid()) {
                return false;
            }

            pos = pos.offset(face);
        }

        if (!player.canUseItemOn(pos, face, stack)) {
            return false;
        }

        if (!Blocks.SKULL.canBePlaced(world, pos)) {
            return false;
        }

        if (!world.isClient) {
            world.setBlockState(pos, Blocks.SKULL.defaultState().set(SkullBlock.FACING, face), SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS);
            int i = 0;
            if (face == Direction.UP) {
                i = MathHelper.floor(player.yaw * 16.0F / 360.0F + 0.5) & 15;
            }

            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (blockEntity instanceof SkullBlockEntity) {
                SkullBlockEntity skullBlockEntity = (SkullBlockEntity)blockEntity;
                if (stack.getMetadata() == 3) {
                    GameProfile gameProfile = null;
                    if (stack.hasNbt()) {
                        NbtCompound nbtCompound = stack.getNbt();
                        if (nbtCompound.contains("SkullOwner", NbtTypes.COMPOUND)) {
                            gameProfile = NbtUtils.readProfile(nbtCompound.getCompound("SkullOwner"));
                        } else if (nbtCompound.contains("SkullOwner", NbtTypes.STRING) && nbtCompound.getString("SkullOwner").length() > 0) {
                            gameProfile = new GameProfile(null, nbtCompound.getString("SkullOwner"));
                        }
                    }

                    skullBlockEntity.setProfile(gameProfile);
                } else {
                    skullBlockEntity.setSkullType(stack.getMetadata());
                }

                skullBlockEntity.setRotation(i);
                Blocks.SKULL.trySpawn(world, pos, skullBlockEntity);
            }

            stack.size--;
        }

        return true;
    }

    @Override
    public void addToCreativeMenu(Item item, CreativeModeTab tab, List<ItemStack> inventory) {
        for (int i = 0; i < SKULL_TYPES.length; i++) {
            inventory.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    public int getBlockMetadata(int metadata) {
        return metadata;
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        int i = stack.getMetadata();
        if (i < 0 || i >= SKULL_TYPES.length) {
            i = 0;
        }

        return super.getTranslationKey() + "." + SKULL_TYPES[i];
    }

    @Override
    public String getName(ItemStack stack) {
        if (stack.getMetadata() == 3 && stack.hasNbt()) {
            if (stack.getNbt().contains("SkullOwner", NbtTypes.STRING)) {
                return I18n.translate("item.skull.player.name", stack.getNbt().getString("SkullOwner"));
            }

            if (stack.getNbt().contains("SkullOwner", NbtTypes.COMPOUND)) {
                NbtCompound nbtCompound = stack.getNbt().getCompound("SkullOwner");
                if (nbtCompound.contains("Name", NbtTypes.STRING)) {
                    return I18n.translate("item.skull.player.name", nbtCompound.getString("Name"));
                }
            }
        }

        return super.getName(stack);
    }

    @Override
    public boolean validateNbt(NbtCompound nbt) {
        super.validateNbt(nbt);
        if (nbt.contains("SkullOwner", NbtTypes.STRING) && nbt.getString("SkullOwner").length() > 0) {
            GameProfile gameProfile = new GameProfile(null, nbt.getString("SkullOwner"));
            gameProfile = SkullBlockEntity.updateProfile(gameProfile);
            nbt.put("SkullOwner", NbtUtils.writeProfile(new NbtCompound(), gameProfile));
            return true;
        } else {
            return false;
        }
    }
}
