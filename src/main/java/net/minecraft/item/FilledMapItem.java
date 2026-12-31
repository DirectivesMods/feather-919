package net.minecraft.item;

import com.google.common.collect.HashMultiset;
import com.google.common.collect.Iterables;
import com.google.common.collect.Multiset;
import com.google.common.collect.Multisets;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.DirtBlock;
import net.minecraft.block.StoneBlock;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.map.SavedMapData;

public class FilledMapItem extends NetworkSyncedItem {
    protected FilledMapItem() {
        this.setHasCustomData(true);
    }

    public static SavedMapData getMapData(int id, World world) {
        String string = "map_" + id;
        SavedMapData savedMapData = (SavedMapData)world.loadSavedData(SavedMapData.class, string);
        if (savedMapData == null) {
            savedMapData = new SavedMapData(string);
            world.setSavedData(string, savedMapData);
        }

        return savedMapData;
    }

    public SavedMapData getSavedMapData(ItemStack item, World world) {
        String string = "map_" + item.getMetadata();
        SavedMapData savedMapData = (SavedMapData)world.loadSavedData(SavedMapData.class, string);
        if (savedMapData == null && !world.isClient) {
            item.setDamage(world.getSavedDataCount("map"));
            string = "map_" + item.getMetadata();
            savedMapData = new SavedMapData(string);
            savedMapData.scale = 3;
            savedMapData.updateCenter(world.getData().getSpawnX(), world.getData().getSpawnZ(), savedMapData.scale);
            savedMapData.dimension = (byte)world.dimension.getId();
            savedMapData.markDirty();
            world.setSavedData(string, savedMapData);
        }

        return savedMapData;
    }

    public void update(World world, Entity entity, SavedMapData data) {
        if (world.dimension.getId() == data.dimension && entity instanceof PlayerEntity) {
            int i = 1 << data.scale;
            int j = data.centerX;
            int k = data.centerZ;
            int l = MathHelper.floor(entity.x - j) / i + 64;
            int m = MathHelper.floor(entity.z - k) / i + 64;
            int n = 128 / i;
            if (world.dimension.hasNoSky()) {
                n /= 2;
            }

            SavedMapData.Holder holder = data.addHolder((PlayerEntity)entity);
            holder.step++;
            boolean bl = false;

            for (int o = l - n + 1; o < l + n; o++) {
                if ((o & 15) == (holder.step & 15) || bl) {
                    bl = false;
                    double d = 0.0;

                    for (int p = m - n - 1; p < m + n; p++) {
                        if (o >= 0 && p >= -1 && o < 128 && p < 128) {
                            int q = o - l;
                            int r = p - m;
                            boolean bl2 = q * q + r * r > (n - 2) * (n - 2);
                            int s = (j / i + o - 64) * i;
                            int t = (k / i + p - 64) * i;
                            Multiset<MapColor> multiset = HashMultiset.create();
                            WorldChunk worldChunk = world.getChunk(new BlockPos(s, 0, t));
                            if (!worldChunk.isEmpty()) {
                                int u = s & 15;
                                int v = t & 15;
                                int w = 0;
                                double e = 0.0;
                                if (world.dimension.hasNoSky()) {
                                    int x = s + t * 231871;
                                    x = x * x * 31287121 + x * 11;
                                    if ((x >> 20 & 1) == 0) {
                                        multiset.add(Blocks.DIRT.getMapColor(Blocks.DIRT.defaultState().set(DirtBlock.VARIANT, DirtBlock.Variant.DIRT)), 10);
                                    } else {
                                        multiset.add(
                                            Blocks.STONE.getMapColor(Blocks.STONE.defaultState().set(StoneBlock.VARIANT, StoneBlock.Variant.STONE)), 100
                                        );
                                    }

                                    e = 100.0;
                                } else {
                                    BlockPos.Mutable mutable = new BlockPos.Mutable();

                                    for (int y = 0; y < i; y++) {
                                        for (int z = 0; z < i; z++) {
                                            int aa = worldChunk.getHeight(y + u, z + v) + 1;
                                            BlockState blockState = Blocks.AIR.defaultState();
                                            if (aa > 1) {
                                                do {
                                                    blockState = worldChunk.getBlockState(mutable.set(y + u, --aa, z + v));
                                                } while (blockState.getBlock().getMapColor(blockState) == MapColor.AIR && aa > 0);

                                                if (aa > 0 && blockState.getBlock().getMaterial().isLiquid()) {
                                                    int ab = aa - 1;

                                                    Block block;
                                                    do {
                                                        block = worldChunk.getBlock(y + u, ab--, z + v);
                                                        w++;
                                                    } while (ab > 0 && block.getMaterial().isLiquid());
                                                }
                                            }

                                            e += (double)aa / (i * i);
                                            multiset.add(blockState.getBlock().getMapColor(blockState));
                                        }
                                    }
                                }

                                w /= i * i;
                                double f = (e - d) * 4.0 / (i + 4) + ((o + p & 1) - 0.5) * 0.4;
                                int ac = 1;
                                if (f > 0.6) {
                                    ac = 2;
                                }

                                if (f < -0.6) {
                                    ac = 0;
                                }

                                MapColor mapColor = Iterables.getFirst(Multisets.copyHighestCountFirst(multiset), MapColor.AIR);
                                if (mapColor == MapColor.WATER) {
                                    f = w * 0.1 + (o + p & 1) * 0.2;
                                    ac = 1;
                                    if (f < 0.5) {
                                        ac = 2;
                                    }

                                    if (f > 0.9) {
                                        ac = 0;
                                    }
                                }

                                d = e;
                                if (p >= 0 && q * q + r * r < n * n && (!bl2 || (o + p & 1) != 0)) {
                                    byte b = data.colors[o + p * 128];
                                    byte c = (byte)(mapColor.id * 4 + ac);
                                    if (b != c) {
                                        data.colors[o + p * 128] = c;
                                        data.markDirty(o, p);
                                        bl = true;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public void tick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient) {
            SavedMapData savedMapData = this.getSavedMapData(stack, world);
            if (entity instanceof PlayerEntity) {
                PlayerEntity playerEntity = (PlayerEntity)entity;
                savedMapData.tickHolder(playerEntity, stack);
            }

            if (selected) {
                this.update(world, entity, savedMapData);
            }
        }
    }

    @Override
    public Packet getUpdatePacket(ItemStack stack, World world, PlayerEntity player) {
        return this.getSavedMapData(stack, world).createUpdatePacket(stack, world, player);
    }

    @Override
    public void onResult(ItemStack stack, World world, PlayerEntity player) {
        if (stack.hasNbt() && stack.getNbt().getBoolean("map_is_scaling")) {
            SavedMapData savedMapData = Items.FILLED_MAP.getSavedMapData(stack, world);
            stack.setDamage(world.getSavedDataCount("map"));
            SavedMapData savedMapData2 = new SavedMapData("map_" + stack.getMetadata());
            savedMapData2.scale = (byte)(savedMapData.scale + 1);
            if (savedMapData2.scale > 4) {
                savedMapData2.scale = 4;
            }

            savedMapData2.updateCenter(savedMapData.centerX, savedMapData.centerZ, savedMapData2.scale);
            savedMapData2.dimension = savedMapData.dimension;
            savedMapData2.markDirty();
            world.setSavedData("map_" + stack.getMetadata(), savedMapData2);
        }
    }

    @Override
    public void addHoverText(ItemStack stack, PlayerEntity player, List<String> tooltip, boolean advanced) {
        SavedMapData savedMapData = this.getSavedMapData(stack, player.world);
        if (advanced) {
            if (savedMapData == null) {
                tooltip.add("Unknown map");
            } else {
                tooltip.add("Scaling at 1:" + (1 << savedMapData.scale));
                tooltip.add("(Level " + savedMapData.scale + "/" + 4 + ")");
            }
        }
    }
}
