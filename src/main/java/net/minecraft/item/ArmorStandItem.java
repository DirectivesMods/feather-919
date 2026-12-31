package net.minecraft.item;

import java.util.List;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.ArmorStandEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Rotation;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;

public class ArmorStandItem extends Item {
    public ArmorStandItem() {
        this.setCreativeModeTab(CreativeModeTab.DECORATIONS);
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        if (face == Direction.DOWN) {
            return false;
        }

        boolean bl = world.getBlockState(pos).getBlock().canBeReplaced(world, pos);
        BlockPos blockPos = bl ? pos : pos.offset(face);
        if (!player.canUseItemOn(blockPos, face, stack)) {
            return false;
        }

        BlockPos blockPos2 = blockPos.up();
        boolean bl2 = !world.isAir(blockPos) && !world.getBlockState(blockPos).getBlock().canBeReplaced(world, blockPos);
        bl2 |= !world.isAir(blockPos2) && !world.getBlockState(blockPos2).getBlock().canBeReplaced(world, blockPos2);
        if (bl2) {
            return false;
        }

        double d = blockPos.getX();
        double e = blockPos.getY();
        double f = blockPos.getZ();
        List<Entity> list = world.getEntities(null, Box.of(d, e, f, d + 1.0, e + 2.0, f + 1.0));
        if (list.size() > 0) {
            return false;
        }

        if (!world.isClient) {
            world.removeBlock(blockPos);
            world.removeBlock(blockPos2);
            ArmorStandEntity armorStandEntity = new ArmorStandEntity(world, d + 0.5, e, f + 0.5);
            float g = MathHelper.floor((MathHelper.wrapDegrees(player.yaw - 180.0F) + 22.5F) / 45.0F) * 45.0F;
            armorStandEntity.setPositionAndAngles(d + 0.5, e, f + 0.5, g, 0.0F);
            this.pickRotation(armorStandEntity, world.random);
            NbtCompound nbtCompound = stack.getNbt();
            if (nbtCompound != null && nbtCompound.contains("EntityTag", NbtTypes.COMPOUND)) {
                NbtCompound nbtCompound2 = new NbtCompound();
                armorStandEntity.writeNbtIfNotMount(nbtCompound2);
                nbtCompound2.merge(nbtCompound.getCompound("EntityTag"));
                armorStandEntity.readNbt(nbtCompound2);
            }

            world.addEntity(armorStandEntity);
        }

        stack.size--;
        return true;
    }

    private void pickRotation(ArmorStandEntity armorStand, Random random) {
        Rotation rotation = armorStand.getHeadRotation();
        float f = random.nextFloat() * 5.0F;
        float g = random.nextFloat() * 20.0F - 10.0F;
        Rotation rotation2 = new Rotation(rotation.getPitch() + f, rotation.getYaw() + g, rotation.getRoll());
        armorStand.setHeadRotation(rotation2);
        rotation = armorStand.getBodyRotation();
        f = random.nextFloat() * 10.0F - 5.0F;
        rotation2 = new Rotation(rotation.getPitch(), rotation.getYaw() + f, rotation.getRoll());
        armorStand.setBodyRotation(rotation2);
    }
}
