package net.minecraft.server.world;

import com.google.common.collect.Lists;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.PortalBlock;
import net.minecraft.block.pattern.BlockPattern;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.Long2ObjectHashMap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.ornithemc.feather.constants.Dimensions;
import net.ornithemc.feather.constants.SetBlockFlags;

public class PortalForcer {
    private final ServerWorld world;
    private final Random random;
    private final Long2ObjectHashMap<PortalForcer.PortalPos> portalCache = new Long2ObjectHashMap<>();
    private final List<Long> portalCacheKeys = Lists.newArrayList();

    public PortalForcer(ServerWorld world) {
        this.world = world;
        this.random = new Random(world.getSeed());
    }

    public void onDimensionChanged(Entity entity, float yaw) {
        if (this.world.dimension.getId() != Dimensions.THE_END) {
            if (!this.findNetherPortal(entity, yaw)) {
                this.generateNetherPortal(entity);
                this.findNetherPortal(entity, yaw);
            }
        } else {
            int i = MathHelper.floor(entity.x);
            int j = MathHelper.floor(entity.y) - 1;
            int k = MathHelper.floor(entity.z);
            int l = 1;
            int m = 0;

            for (int n = -2; n <= 2; n++) {
                for (int o = -2; o <= 2; o++) {
                    for (int p = -1; p < 3; p++) {
                        int q = i + o * l + n * m;
                        int r = j + p;
                        int s = k + o * m - n * l;
                        boolean bl = p < 0;
                        this.world.setBlockState(new BlockPos(q, r, s), bl ? Blocks.OBSIDIAN.defaultState() : Blocks.AIR.defaultState());
                    }
                }
            }

            entity.setPositionAndAngles(i, j, k, entity.yaw, 0.0F);
            entity.velocityX = entity.velocityY = entity.velocityZ = 0.0;
        }
    }

    public boolean findNetherPortal(Entity entity, float yaw) {
        int i = 128;
        double d = -1.0;
        int j = MathHelper.floor(entity.x);
        int k = MathHelper.floor(entity.z);
        boolean bl = true;
        BlockPos blockPos = BlockPos.ORIGIN;
        long l = ChunkPos.toLong(j, k);
        if (this.portalCache.contains(l)) {
            PortalForcer.PortalPos portalPos = this.portalCache.get(l);
            d = 0.0;
            blockPos = portalPos;
            portalPos.lastUseTime = this.world.getTime();
            bl = false;
        } else {
            BlockPos blockPos2 = new BlockPos(entity);

            for (int m = -128; m <= 128; m++) {
                for (int n = -128; n <= 128; n++) {
                    BlockPos blockPos3 = blockPos2.add(m, this.world.getDimensionHeight() - 1 - blockPos2.getY(), n);

                    while (blockPos3.getY() >= 0) {
                        BlockPos blockPos4 = blockPos3.down();
                        if (this.world.getBlockState(blockPos3).getBlock() == Blocks.NETHER_PORTAL) {
                            while (this.world.getBlockState(blockPos4 = blockPos3.down()).getBlock() == Blocks.NETHER_PORTAL) {
                                blockPos3 = blockPos4;
                            }

                            double e = blockPos3.squaredDistanceTo(blockPos2);
                            if (d < 0.0 || e < d) {
                                d = e;
                                blockPos = blockPos3;
                            }
                        }

                        blockPos3 = blockPos4;
                    }
                }
            }
        }

        if (d >= 0.0) {
            if (bl) {
                this.portalCache.put(l, new PortalForcer.PortalPos(blockPos, this.world.getTime()));
                this.portalCacheKeys.add(l);
            }

            double f = blockPos.getX() + 0.5;
            double g = blockPos.getY() + 0.5;
            double h = blockPos.getZ() + 0.5;
            BlockPattern.Match match = Blocks.NETHER_PORTAL.findPortalShape(this.world, blockPos);
            boolean bl2 = match.getForward().clockwiseY().getAxisDirection() == Direction.AxisDirection.NEGATIVE;
            double o = match.getForward().getAxis() == Direction.Axis.X ? match.getTopLeftFront().getZ() : match.getTopLeftFront().getX();
            g = match.getTopLeftFront().getY() + 1 - entity.getLastPortalOffset().y * match.getHeight();
            if (bl2) {
                o++;
            }

            if (match.getForward().getAxis() == Direction.Axis.X) {
                h = o + (1.0 - entity.getLastPortalOffset().x) * match.getWidth() * match.getForward().clockwiseY().getAxisDirection().getOffset();
            } else {
                f = o + (1.0 - entity.getLastPortalOffset().x) * match.getWidth() * match.getForward().clockwiseY().getAxisDirection().getOffset();
            }

            float p = 0.0F;
            float q = 0.0F;
            float r = 0.0F;
            float s = 0.0F;
            if (match.getForward().getOpposite() == entity.getLastPortalFacing()) {
                p = 1.0F;
                q = 1.0F;
            } else if (match.getForward().getOpposite() == entity.getLastPortalFacing().getOpposite()) {
                p = -1.0F;
                q = -1.0F;
            } else if (match.getForward().getOpposite() == entity.getLastPortalFacing().clockwiseY()) {
                r = 1.0F;
                s = -1.0F;
            } else {
                r = -1.0F;
                s = 1.0F;
            }

            double t = entity.velocityX;
            double u = entity.velocityZ;
            entity.velocityX = t * p + u * s;
            entity.velocityZ = t * r + u * q;
            entity.yaw = yaw - entity.getLastPortalFacing().getOpposite().getIdHorizontal() * 90 + match.getForward().getIdHorizontal() * 90;
            entity.setPositionAndAngles(f, g, h, entity.yaw, entity.pitch);
            return true;
        } else {
            return false;
        }
    }

    public boolean generateNetherPortal(Entity entity) {
        int i = 16;
        double d = -1.0;
        int j = MathHelper.floor(entity.x);
        int k = MathHelper.floor(entity.y);
        int l = MathHelper.floor(entity.z);
        int m = j;
        int n = k;
        int o = l;
        int p = 0;
        int q = this.random.nextInt(4);
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int r = j - i; r <= j + i; r++) {
            double e = r + 0.5 - entity.x;

            for (int s = l - i; s <= l + i; s++) {
                double f = s + 0.5 - entity.z;

                label296:
                for (int t = this.world.getDimensionHeight() - 1; t >= 0; t--) {
                    if (this.world.isAir(mutable.set(r, t, s))) {
                        while (t > 0 && this.world.isAir(mutable.set(r, t - 1, s))) {
                            t--;
                        }

                        for (int u = q; u < q + 4; u++) {
                            int v = u % 2;
                            int w = 1 - v;
                            if (u % 4 >= 2) {
                                v = -v;
                                w = -w;
                            }

                            for (int x = 0; x < 3; x++) {
                                for (int y = 0; y < 4; y++) {
                                    for (int z = -1; z < 4; z++) {
                                        int aa = r + (y - 1) * v + x * w;
                                        int ab = t + z;
                                        int ac = s + (y - 1) * w - x * v;
                                        mutable.set(aa, ab, ac);
                                        if (z < 0 && !this.world.getBlockState(mutable).getBlock().getMaterial().isSolid()
                                            || z >= 0 && !this.world.isAir(mutable)) {
                                            continue label296;
                                        }
                                    }
                                }
                            }

                            double g = t + 0.5 - entity.y;
                            double h = e * e + g * g + f * f;
                            if (d < 0.0 || h < d) {
                                d = h;
                                m = r;
                                n = t;
                                o = s;
                                p = u % 4;
                            }
                        }
                    }
                }
            }
        }

        if (d < 0.0) {
            for (int ad = j - i; ad <= j + i; ad++) {
                double ae = ad + 0.5 - entity.x;

                for (int af = l - i; af <= l + i; af++) {
                    double ag = af + 0.5 - entity.z;

                    label233:
                    for (int ah = this.world.getDimensionHeight() - 1; ah >= 0; ah--) {
                        if (this.world.isAir(mutable.set(ad, ah, af))) {
                            while (ah > 0 && this.world.isAir(mutable.set(ad, ah - 1, af))) {
                                ah--;
                            }

                            for (int ai = q; ai < q + 2; ai++) {
                                int aj = ai % 2;
                                int ak = 1 - aj;

                                for (int al = 0; al < 4; al++) {
                                    for (int am = -1; am < 4; am++) {
                                        int an = ad + (al - 1) * aj;
                                        int ao = ah + am;
                                        int ap = af + (al - 1) * ak;
                                        mutable.set(an, ao, ap);
                                        if (am < 0 && !this.world.getBlockState(mutable).getBlock().getMaterial().isSolid()
                                            || am >= 0 && !this.world.isAir(mutable)) {
                                            continue label233;
                                        }
                                    }
                                }

                                double aq = ah + 0.5 - entity.y;
                                double ar = ae * ae + aq * aq + ag * ag;
                                if (d < 0.0 || ar < d) {
                                    d = ar;
                                    m = ad;
                                    n = ah;
                                    o = af;
                                    p = ai % 2;
                                }
                            }
                        }
                    }
                }
            }
        }

        int as = p;
        int at = m;
        int au = n;
        int av = o;
        int aw = as % 2;
        int ax = 1 - aw;
        if (as % 4 >= 2) {
            aw = -aw;
            ax = -ax;
        }

        if (d < 0.0) {
            n = MathHelper.clamp(n, 70, this.world.getDimensionHeight() - 10);
            au = n;

            for (int ay = -1; ay <= 1; ay++) {
                for (int az = 1; az < 3; az++) {
                    for (int ba = -1; ba < 3; ba++) {
                        int bb = at + (az - 1) * aw + ay * ax;
                        int bc = au + ba;
                        int bd = av + (az - 1) * ax - ay * aw;
                        boolean bl = ba < 0;
                        this.world.setBlockState(new BlockPos(bb, bc, bd), bl ? Blocks.OBSIDIAN.defaultState() : Blocks.AIR.defaultState());
                    }
                }
            }
        }

        BlockState blockState = Blocks.NETHER_PORTAL.defaultState().set(PortalBlock.AXIS, aw != 0 ? Direction.Axis.X : Direction.Axis.Z);

        for (int be = 0; be < 4; be++) {
            for (int bf = 0; bf < 4; bf++) {
                for (int bg = -1; bg < 4; bg++) {
                    int bh = at + (bf - 1) * aw;
                    int bi = au + bg;
                    int bj = av + (bf - 1) * ax;
                    boolean bl2 = bf == 0 || bf == 3 || bg == -1 || bg == 3;
                    this.world.setBlockState(new BlockPos(bh, bi, bj), bl2 ? Blocks.OBSIDIAN.defaultState() : blockState, SetBlockFlags.NOTIFY_LISTENERS);
                }
            }

            for (int bk = 0; bk < 4; bk++) {
                for (int bm = -1; bm < 4; bm++) {
                    int bn = at + (bk - 1) * aw;
                    int bo = au + bm;
                    int bp = av + (bk - 1) * ax;
                    BlockPos blockPos = new BlockPos(bn, bo, bp);
                    this.world.updateNeighbors(blockPos, this.world.getBlockState(blockPos).getBlock());
                }
            }
        }

        return true;
    }

    public void tick(long time) {
        if (time % 100L == 0L) {
            Iterator<Long> iterator = this.portalCacheKeys.iterator();
            long l = time - 300L;

            while (iterator.hasNext()) {
                Long long_ = iterator.next();
                PortalForcer.PortalPos portalPos = this.portalCache.get(long_);
                if (portalPos == null || portalPos.lastUseTime < l) {
                    iterator.remove();
                    this.portalCache.remove(long_);
                }
            }
        }
    }

    public class PortalPos extends BlockPos {
        public long lastUseTime;

        public PortalPos(BlockPos x, long y) {
            super(x.getX(), x.getY(), x.getZ());
            this.lastUseTime = y;
        }
    }
}
