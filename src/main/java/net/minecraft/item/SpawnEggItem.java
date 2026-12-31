package net.minecraft.item;

import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.LiquidBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.spawner.MobSpawner;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.Entities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.mob.MobEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.locale.I18n;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.HitResult;
import net.minecraft.world.World;

public class SpawnEggItem extends Item {
    public SpawnEggItem() {
        this.setHasCustomData(true);
        this.setCreativeModeTab(CreativeModeTab.MISC);
    }

    @Override
    public String getName(ItemStack stack) {
        String string = ("" + I18n.translate(this.getTranslationKey() + ".name")).trim();
        String string2 = Entities.getKey(stack.getMetadata());
        if (string2 != null) {
            string = string + " " + I18n.translate("entity." + string2 + ".name");
        }

        return string;
    }

    @Override
    public int getColorTint(ItemStack stack, int tint) {
        Entities.SpawnEggData spawnEggData = Entities.SPAWN_EGG_DATA.get(stack.getMetadata());
        if (spawnEggData != null) {
            return tint == 0 ? spawnEggData.baseColor : spawnEggData.spotsColor;
        } else {
            return 16777215;
        }
    }

    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        if (world.isClient) {
            return true;
        }

        if (!player.canUseItemOn(pos.offset(face), face, stack)) {
            return false;
        }

        BlockState blockState = world.getBlockState(pos);
        if (blockState.getBlock() == Blocks.MOB_SPAWNER) {
            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (blockEntity instanceof MobSpawnerBlockEntity) {
                MobSpawner mobSpawner = ((MobSpawnerBlockEntity)blockEntity).getSpawner();
                mobSpawner.setType(Entities.getKey(stack.getMetadata()));
                blockEntity.markDirty();
                world.notifyBlockChanged(pos);
                if (!player.abilities.creativeMode) {
                    stack.size--;
                }

                return true;
            }
        }

        pos = pos.offset(face);
        double d = 0.0;
        if (face == Direction.UP && blockState instanceof FenceBlock) {
            d = 0.5;
        }

        Entity entity = spawnEntity(world, stack.getMetadata(), pos.getX() + 0.5, pos.getY() + d, pos.getZ() + 0.5);
        if (entity != null) {
            if (entity instanceof LivingEntity && stack.hasCustomHoverName()) {
                entity.setCustomName(stack.getHoverName());
            }

            if (!player.abilities.creativeMode) {
                stack.size--;
            }
        }

        return true;
    }

    @Override
    public ItemStack startUsing(ItemStack stack, World world, PlayerEntity player) {
        if (world.isClient) {
            return stack;
        }

        HitResult hitResult = this.getUseTarget(world, player, true);
        if (hitResult == null) {
            return stack;
        }

        if (hitResult.type == HitResult.Type.BLOCK) {
            BlockPos blockPos = hitResult.getPos();
            if (!world.canModify(player, blockPos)) {
                return stack;
            }

            if (!player.canUseItemOn(blockPos, hitResult.face, stack)) {
                return stack;
            }

            if (world.getBlockState(blockPos).getBlock() instanceof LiquidBlock) {
                Entity entity = spawnEntity(world, stack.getMetadata(), blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5);
                if (entity != null) {
                    if (entity instanceof LivingEntity && stack.hasCustomHoverName()) {
                        ((MobEntity)entity).setCustomName(stack.getHoverName());
                    }

                    if (!player.abilities.creativeMode) {
                        stack.size--;
                    }

                    player.incrementStat(Stats.ITEMS_USED[Item.getId(this)]);
                }
            }
        }

        return stack;
    }

    public static Entity spawnEntity(World world, int id, double x, double y, double z) {
        if (!Entities.SPAWN_EGG_DATA.containsKey(id)) {
            return null;
        }

        Entity entity = null;

        for (int i = 0; i < 1; i++) {
            entity = Entities.create(id, world);
            if (entity instanceof LivingEntity) {
                MobEntity mobEntity = (MobEntity)entity;
                entity.setPositionAndAngles(x, y, z, MathHelper.wrapDegrees(world.random.nextFloat() * 360.0F), 0.0F);
                mobEntity.headYaw = mobEntity.yaw;
                mobEntity.bodyYaw = mobEntity.yaw;
                mobEntity.initialize(world.getLocalDifficulty(new BlockPos(mobEntity)), null);
                world.addEntity(entity);
                mobEntity.playAmbientSound();
            }
        }

        return entity;
    }

    @Override
    public void addToCreativeMenu(Item item, CreativeModeTab tab, List<ItemStack> inventory) {
        for (Entities.SpawnEggData spawnEggData : Entities.SPAWN_EGG_DATA.values()) {
            inventory.add(new ItemStack(item, 1, spawnEggData.id));
        }
    }
}
