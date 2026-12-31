package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MushroomBlock;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class HugeMushroomFeature extends Feature {
    private Block mushroom;

    public HugeMushroomFeature(Block mushroom) {
        super(true);
        this.mushroom = mushroom;
    }

    public HugeMushroomFeature() {
        super(false);
    }

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        if (this.mushroom == null) {
            this.mushroom = random.nextBoolean() ? Blocks.BROWN_MUSHROOM_BLOCK : Blocks.RED_MUSHROOM_BLOCK;
        }

        int i = random.nextInt(3) + 4;
        boolean bl = true;
        if (pos.getY() >= 1 && pos.getY() + i + 1 < 256) {
            for (int j = pos.getY(); j <= pos.getY() + 1 + i; j++) {
                int k = 3;
                if (j <= pos.getY() + 3) {
                    k = 0;
                }

                BlockPos.Mutable mutable = new BlockPos.Mutable();

                for (int l = pos.getX() - k; l <= pos.getX() + k && bl; l++) {
                    for (int m = pos.getZ() - k; m <= pos.getZ() + k && bl; m++) {
                        if (j >= 0 && j < 256) {
                            Block block = world.getBlockState(mutable.set(l, j, m)).getBlock();
                            if (block.getMaterial() != Material.AIR && block.getMaterial() != Material.LEAVES) {
                                bl = false;
                            }
                        } else {
                            bl = false;
                        }
                    }
                }
            }

            if (!bl) {
                return false;
            }

            Block block2 = world.getBlockState(pos.down()).getBlock();
            if (block2 != Blocks.DIRT && block2 != Blocks.GRASS && block2 != Blocks.MYCELIUM) {
                return false;
            }

            int n = pos.getY() + i;
            if (this.mushroom == Blocks.RED_MUSHROOM_BLOCK) {
                n = pos.getY() + i - 3;
            }

            for (int o = n; o <= pos.getY() + i; o++) {
                int p = 1;
                if (o < pos.getY() + i) {
                    p++;
                }

                if (this.mushroom == Blocks.BROWN_MUSHROOM_BLOCK) {
                    p = 3;
                }

                int q = pos.getX() - p;
                int r = pos.getX() + p;
                int s = pos.getZ() - p;
                int t = pos.getZ() + p;

                for (int u = q; u <= r; u++) {
                    for (int v = s; v <= t; v++) {
                        int w = 5;
                        if (u == q) {
                            w--;
                        } else if (u == r) {
                            w++;
                        }

                        if (v == s) {
                            w -= 3;
                        } else if (v == t) {
                            w += 3;
                        }

                        MushroomBlock.Variant variant = MushroomBlock.Variant.byId(w);
                        if (this.mushroom == Blocks.BROWN_MUSHROOM_BLOCK || o < pos.getY() + i) {
                            if ((u == q || u == r) && (v == s || v == t)) {
                                continue;
                            }

                            if (u == pos.getX() - (p - 1) && v == s) {
                                variant = MushroomBlock.Variant.NORTH_WEST;
                            }

                            if (u == q && v == pos.getZ() - (p - 1)) {
                                variant = MushroomBlock.Variant.NORTH_WEST;
                            }

                            if (u == pos.getX() + (p - 1) && v == s) {
                                variant = MushroomBlock.Variant.NORTH_EAST;
                            }

                            if (u == r && v == pos.getZ() - (p - 1)) {
                                variant = MushroomBlock.Variant.NORTH_EAST;
                            }

                            if (u == pos.getX() - (p - 1) && v == t) {
                                variant = MushroomBlock.Variant.SOUTH_WEST;
                            }

                            if (u == q && v == pos.getZ() + (p - 1)) {
                                variant = MushroomBlock.Variant.SOUTH_WEST;
                            }

                            if (u == pos.getX() + (p - 1) && v == t) {
                                variant = MushroomBlock.Variant.SOUTH_EAST;
                            }

                            if (u == r && v == pos.getZ() + (p - 1)) {
                                variant = MushroomBlock.Variant.SOUTH_EAST;
                            }
                        }

                        if (variant == MushroomBlock.Variant.CENTER && o < pos.getY() + i) {
                            variant = MushroomBlock.Variant.ALL_INSIDE;
                        }

                        if (pos.getY() >= pos.getY() + i - 1 || variant != MushroomBlock.Variant.ALL_INSIDE) {
                            BlockPos blockPos = new BlockPos(u, o, v);
                            if (!world.getBlockState(blockPos).getBlock().isOpaque()) {
                                this.setBlockState(world, blockPos, this.mushroom.defaultState().set(MushroomBlock.VARIANT, variant));
                            }
                        }
                    }
                }
            }

            for (int x = 0; x < i; x++) {
                Block block3 = world.getBlockState(pos.up(x)).getBlock();
                if (!block3.isOpaque()) {
                    this.setBlockState(world, pos.up(x), this.mushroom.defaultState().set(MushroomBlock.VARIANT, MushroomBlock.Variant.STEM));
                }
            }

            return true;
        } else {
            return false;
        }
    }
}
