package net.minecraft.item;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.entity.FireworksEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.locale.I18n;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;

public class FireworksItem extends Item {
    @Override
    public boolean useOn(ItemStack stack, PlayerEntity player, World world, BlockPos pos, Direction face, float faceX, float faceY, float faceZ) {
        if (!world.isClient) {
            FireworksEntity fireworksEntity = new FireworksEntity(world, pos.getX() + faceX, pos.getY() + faceY, pos.getZ() + faceZ, stack);
            world.addEntity(fireworksEntity);
            if (!player.abilities.creativeMode) {
                stack.size--;
            }

            return true;
        } else {
            return false;
        }
    }

    @Override
    public void addHoverText(ItemStack stack, PlayerEntity player, List<String> tooltip, boolean advanced) {
        if (stack.hasNbt()) {
            NbtCompound nbtCompound = stack.getNbt().getCompound("Fireworks");
            if (nbtCompound != null) {
                if (nbtCompound.contains("Flight", 99)) {
                    tooltip.add(I18n.translate("item.fireworks.flight") + " " + nbtCompound.getByte("Flight"));
                }

                NbtList nbtList = nbtCompound.getList("Explosions", NbtTypes.COMPOUND);
                if (nbtList != null && nbtList.size() > 0) {
                    for (int i = 0; i < nbtList.size(); i++) {
                        NbtCompound nbtCompound2 = nbtList.getCompound(i);
                        List<String> list = Lists.newArrayList();
                        FireworksChargeItem.addExplosionInfo(nbtCompound2, list);
                        if (list.size() > 0) {
                            for (int j = 1; j < list.size(); j++) {
                                list.set(j, "  " + list.get(j));
                            }

                            tooltip.addAll(list);
                        }
                    }
                }
            }
        }
    }
}
