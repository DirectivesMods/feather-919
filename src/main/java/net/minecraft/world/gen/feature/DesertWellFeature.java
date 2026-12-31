package net.minecraft.world.gen.feature;

import com.google.common.base.Predicates;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.SandBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StoneSlabBlock;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.predicate.BlockStatePredicate;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class DesertWellFeature extends Feature {
    private static final BlockStatePredicate REPLACEABLE = BlockStatePredicate.of(Blocks.SAND)
        .with(SandBlock.VARIANT, Predicates.equalTo(SandBlock.Variant.SAND));
    private final BlockState base = Blocks.STONE_SLAB
        .defaultState()
        .set(StoneSlabBlock.VARIANT, StoneSlabBlock.Variant.SAND)
        .set(SlabBlock.HALF, SlabBlock.Half.BOTTOM);
    private final BlockState slab = Blocks.SANDSTONE.defaultState();
    private final BlockState liquid = Blocks.FLOWING_WATER.defaultState();

    @Override
    public boolean place(World world, Random random, BlockPos pos) {
        while (world.isAir(pos) && pos.getY() > 2) {
            pos = pos.down();
        }

        if (!REPLACEABLE.apply(world.getBlockState(pos))) {
            return false;
        }

        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                if (world.isAir(pos.add(i, -1, j)) && world.isAir(pos.add(i, -2, j))) {
                    return false;
                }
            }
        }

        for (int k = -1; k <= 0; k++) {
            for (int l = -2; l <= 2; l++) {
                for (int m = -2; m <= 2; m++) {
                    world.setBlockState(pos.add(l, k, m), this.slab, SetBlockFlags.NOTIFY_LISTENERS);
                }
            }
        }

        world.setBlockState(pos, this.liquid, SetBlockFlags.NOTIFY_LISTENERS);

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            world.setBlockState(pos.offset(direction), this.liquid, SetBlockFlags.NOTIFY_LISTENERS);
        }

        for (int n = -2; n <= 2; n++) {
            for (int o = -2; o <= 2; o++) {
                if (n == -2 || n == 2 || o == -2 || o == 2) {
                    world.setBlockState(pos.add(n, 1, o), this.slab, SetBlockFlags.NOTIFY_LISTENERS);
                }
            }
        }

        world.setBlockState(pos.add(2, 1, 0), this.base, SetBlockFlags.NOTIFY_LISTENERS);
        world.setBlockState(pos.add(-2, 1, 0), this.base, SetBlockFlags.NOTIFY_LISTENERS);
        world.setBlockState(pos.add(0, 1, 2), this.base, SetBlockFlags.NOTIFY_LISTENERS);
        world.setBlockState(pos.add(0, 1, -2), this.base, SetBlockFlags.NOTIFY_LISTENERS);

        for (int p = -1; p <= 1; p++) {
            for (int q = -1; q <= 1; q++) {
                if (p == 0 && q == 0) {
                    world.setBlockState(pos.add(p, 4, q), this.slab, SetBlockFlags.NOTIFY_LISTENERS);
                } else {
                    world.setBlockState(pos.add(p, 4, q), this.base, SetBlockFlags.NOTIFY_LISTENERS);
                }
            }
        }

        for (int r = 1; r <= 3; r++) {
            world.setBlockState(pos.add(-1, r, -1), this.slab, SetBlockFlags.NOTIFY_LISTENERS);
            world.setBlockState(pos.add(-1, r, 1), this.slab, SetBlockFlags.NOTIFY_LISTENERS);
            world.setBlockState(pos.add(1, r, -1), this.slab, SetBlockFlags.NOTIFY_LISTENERS);
            world.setBlockState(pos.add(1, r, 1), this.slab, SetBlockFlags.NOTIFY_LISTENERS);
        }

        return true;
    }
}
