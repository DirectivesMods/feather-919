package net.minecraft.world.gen.feature.decorator;

import java.util.Random;
import net.minecraft.block.Blocks;
import net.minecraft.block.FlowerBlock;
import net.minecraft.block.StoneBlock;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.OverworldGeneratorOptions;
import net.minecraft.world.gen.feature.AbstractTreeFeature;
import net.minecraft.world.gen.feature.BlockPatchFeature;
import net.minecraft.world.gen.feature.CactusFeature;
import net.minecraft.world.gen.feature.ClayPatchFeature;
import net.minecraft.world.gen.feature.DeadBushFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.FlowerFeature;
import net.minecraft.world.gen.feature.HugeMushroomFeature;
import net.minecraft.world.gen.feature.LilyPadFeature;
import net.minecraft.world.gen.feature.LiquidFallFeature;
import net.minecraft.world.gen.feature.PlantFeature;
import net.minecraft.world.gen.feature.PumpkinPatchFeature;
import net.minecraft.world.gen.feature.SugarcaneFeature;
import net.minecraft.world.gen.feature.VeinFeature;

public class FeatureDecorator {
    protected World world;
    protected Random random;
    protected BlockPos pos;
    protected OverworldGeneratorOptions options;
    protected Feature clayPatch = new ClayPatchFeature(4);
    protected Feature sandPatch = new BlockPatchFeature(Blocks.SAND, 7);
    protected Feature gravelPatch = new BlockPatchFeature(Blocks.GRAVEL, 6);
    protected Feature dirtVein;
    protected Feature gravelVein;
    protected Feature graniteVein;
    protected Feature dioriteVein;
    protected Feature andesiteVein;
    protected Feature coalOreVein;
    protected Feature ironOreVein;
    protected Feature goldOreVein;
    protected Feature redstoneOreVein;
    protected Feature diamondOreVein;
    protected Feature lapisOreVein;
    protected FlowerFeature flower = new FlowerFeature(Blocks.YELLOW_FLOWER, FlowerBlock.Type.DANDELION);
    protected Feature brownMushroom = new PlantFeature(Blocks.BROWN_MUSHROOM);
    protected Feature redMushroom = new PlantFeature(Blocks.RED_MUSHROOM);
    protected Feature hugeRedMushroom = new HugeMushroomFeature();
    protected Feature sugarcane = new SugarcaneFeature();
    protected Feature cactus = new CactusFeature();
    protected Feature lilyPad = new LilyPadFeature();
    public int lilyPadAttempts;
    public int treeAttempts;
    public int flowerAttempts = 2;
    public int grassAttempts = 1;
    public int deadBushAttempts;
    public int mushroomAttempts;
    public int sugarcaneAttempts;
    public int cactusAttempts;
    public int gravelPatchAttempts = 1;
    public int sandPatchAttempts = 3;
    public int clayPatchAttempts = 1;
    public int hugeMushroomAttempts;
    public boolean placeLakes = true;

    public void decorate(World world, Random random, Biome biome, BlockPos pos) {
        if (this.world != null) {
            throw new RuntimeException("Already decorating");
        }

        this.world = world;
        String string = world.getData().getGeneratorOptions();
        if (string != null) {
            this.options = OverworldGeneratorOptions.Builder.fromJson(string).build();
        } else {
            this.options = OverworldGeneratorOptions.Builder.fromJson("").build();
        }

        this.random = random;
        this.pos = pos;
        this.dirtVein = new VeinFeature(Blocks.DIRT.defaultState(), this.options.dirtSize);
        this.gravelVein = new VeinFeature(Blocks.GRAVEL.defaultState(), this.options.gravelSize);
        this.graniteVein = new VeinFeature(Blocks.STONE.defaultState().set(StoneBlock.VARIANT, StoneBlock.Variant.GRANITE), this.options.graniteSize);
        this.dioriteVein = new VeinFeature(Blocks.STONE.defaultState().set(StoneBlock.VARIANT, StoneBlock.Variant.DIORITE), this.options.dioriteSize);
        this.andesiteVein = new VeinFeature(Blocks.STONE.defaultState().set(StoneBlock.VARIANT, StoneBlock.Variant.ANDESITE), this.options.andesiteSize);
        this.coalOreVein = new VeinFeature(Blocks.COAL_ORE.defaultState(), this.options.coalSize);
        this.ironOreVein = new VeinFeature(Blocks.IRON_ORE.defaultState(), this.options.ironSize);
        this.goldOreVein = new VeinFeature(Blocks.GOLD_ORE.defaultState(), this.options.goldSize);
        this.redstoneOreVein = new VeinFeature(Blocks.REDSTONE_ORE.defaultState(), this.options.redstoneSize);
        this.diamondOreVein = new VeinFeature(Blocks.DIAMOND_ORE.defaultState(), this.options.diamondSize);
        this.lapisOreVein = new VeinFeature(Blocks.LAPIS_ORE.defaultState(), this.options.lapisSize);
        this.decorate(biome);
        this.world = null;
        this.random = null;
    }

    protected void decorate(Biome biome) {
        this.placeVeins();

        for (int i = 0; i < this.sandPatchAttempts; i++) {
            int j = this.random.nextInt(16) + 8;
            int k = this.random.nextInt(16) + 8;
            this.sandPatch.place(this.world, this.random, this.world.getSurfaceHeight(this.pos.add(j, 0, k)));
        }

        for (int l = 0; l < this.clayPatchAttempts; l++) {
            int m = this.random.nextInt(16) + 8;
            int n = this.random.nextInt(16) + 8;
            this.clayPatch.place(this.world, this.random, this.world.getSurfaceHeight(this.pos.add(m, 0, n)));
        }

        for (int o = 0; o < this.gravelPatchAttempts; o++) {
            int p = this.random.nextInt(16) + 8;
            int q = this.random.nextInt(16) + 8;
            this.gravelPatch.place(this.world, this.random, this.world.getSurfaceHeight(this.pos.add(p, 0, q)));
        }

        int r = this.treeAttempts;
        if (this.random.nextInt(10) == 0) {
            r++;
        }

        for (int s = 0; s < r; s++) {
            int t = this.random.nextInt(16) + 8;
            int u = this.random.nextInt(16) + 8;
            AbstractTreeFeature abstractTreeFeature = biome.pickTree(this.random);
            abstractTreeFeature.prepare();
            BlockPos blockPos = this.world.getHeight(this.pos.add(t, 0, u));
            if (abstractTreeFeature.place(this.world, this.random, blockPos)) {
                abstractTreeFeature.placeSoil(this.world, this.random, blockPos);
            }
        }

        for (int v = 0; v < this.hugeMushroomAttempts; v++) {
            int w = this.random.nextInt(16) + 8;
            int x = this.random.nextInt(16) + 8;
            this.hugeRedMushroom.place(this.world, this.random, this.world.getHeight(this.pos.add(w, 0, x)));
        }

        for (int y = 0; y < this.flowerAttempts; y++) {
            int z = this.random.nextInt(16) + 8;
            int aa = this.random.nextInt(16) + 8;
            int ab = this.world.getHeight(this.pos.add(z, 0, aa)).getY() + 32;
            if (ab > 0) {
                int ac = this.random.nextInt(ab);
                BlockPos blockPos2 = this.pos.add(z, ac, aa);
                FlowerBlock.Type type = biome.getRandomFlower(this.random, blockPos2);
                FlowerBlock flowerBlock = type.getGroup().getBlock();
                if (flowerBlock.getMaterial() != Material.AIR) {
                    this.flower.set(flowerBlock, type);
                    this.flower.place(this.world, this.random, blockPos2);
                }
            }
        }

        for (int ad = 0; ad < this.grassAttempts; ad++) {
            int ae = this.random.nextInt(16) + 8;
            int af = this.random.nextInt(16) + 8;
            int ag = this.world.getHeight(this.pos.add(ae, 0, af)).getY() * 2;
            if (ag > 0) {
                int ah = this.random.nextInt(ag);
                biome.pickPlant(this.random).place(this.world, this.random, this.pos.add(ae, ah, af));
            }
        }

        for (int ai = 0; ai < this.deadBushAttempts; ai++) {
            int aj = this.random.nextInt(16) + 8;
            int ak = this.random.nextInt(16) + 8;
            int al = this.world.getHeight(this.pos.add(aj, 0, ak)).getY() * 2;
            if (al > 0) {
                int am = this.random.nextInt(al);
                new DeadBushFeature().place(this.world, this.random, this.pos.add(aj, am, ak));
            }
        }

        for (int an = 0; an < this.lilyPadAttempts; an++) {
            int ao = this.random.nextInt(16) + 8;
            int ap = this.random.nextInt(16) + 8;
            int aq = this.world.getHeight(this.pos.add(ao, 0, ap)).getY() * 2;
            if (aq > 0) {
                int ar = this.random.nextInt(aq);
                BlockPos blockPos3 = this.pos.add(ao, ar, ap);

                while (blockPos3.getY() > 0) {
                    BlockPos blockPos4 = blockPos3.down();
                    if (!this.world.isAir(blockPos4)) {
                        break;
                    }

                    blockPos3 = blockPos4;
                }

                this.lilyPad.place(this.world, this.random, blockPos3);
            }
        }

        for (int as = 0; as < this.mushroomAttempts; as++) {
            if (this.random.nextInt(4) == 0) {
                int at = this.random.nextInt(16) + 8;
                int au = this.random.nextInt(16) + 8;
                BlockPos blockPos5 = this.world.getHeight(this.pos.add(at, 0, au));
                this.brownMushroom.place(this.world, this.random, blockPos5);
            }

            if (this.random.nextInt(8) == 0) {
                int av = this.random.nextInt(16) + 8;
                int aw = this.random.nextInt(16) + 8;
                int ax = this.world.getHeight(this.pos.add(av, 0, aw)).getY() * 2;
                if (ax > 0) {
                    int ay = this.random.nextInt(ax);
                    BlockPos blockPos6 = this.pos.add(av, ay, aw);
                    this.redMushroom.place(this.world, this.random, blockPos6);
                }
            }
        }

        if (this.random.nextInt(4) == 0) {
            int az = this.random.nextInt(16) + 8;
            int ba = this.random.nextInt(16) + 8;
            int bb = this.world.getHeight(this.pos.add(az, 0, ba)).getY() * 2;
            if (bb > 0) {
                int bc = this.random.nextInt(bb);
                this.brownMushroom.place(this.world, this.random, this.pos.add(az, bc, ba));
            }
        }

        if (this.random.nextInt(8) == 0) {
            int bd = this.random.nextInt(16) + 8;
            int be = this.random.nextInt(16) + 8;
            int bf = this.world.getHeight(this.pos.add(bd, 0, be)).getY() * 2;
            if (bf > 0) {
                int bg = this.random.nextInt(bf);
                this.redMushroom.place(this.world, this.random, this.pos.add(bd, bg, be));
            }
        }

        for (int bh = 0; bh < this.sugarcaneAttempts; bh++) {
            int bi = this.random.nextInt(16) + 8;
            int bj = this.random.nextInt(16) + 8;
            int bk = this.world.getHeight(this.pos.add(bi, 0, bj)).getY() * 2;
            if (bk > 0) {
                int bl = this.random.nextInt(bk);
                this.sugarcane.place(this.world, this.random, this.pos.add(bi, bl, bj));
            }
        }

        for (int bm = 0; bm < 10; bm++) {
            int bn = this.random.nextInt(16) + 8;
            int bo = this.random.nextInt(16) + 8;
            int bp = this.world.getHeight(this.pos.add(bn, 0, bo)).getY() * 2;
            if (bp > 0) {
                int bq = this.random.nextInt(bp);
                this.sugarcane.place(this.world, this.random, this.pos.add(bn, bq, bo));
            }
        }

        if (this.random.nextInt(32) == 0) {
            int br = this.random.nextInt(16) + 8;
            int bs = this.random.nextInt(16) + 8;
            int bt = this.world.getHeight(this.pos.add(br, 0, bs)).getY() * 2;
            if (bt > 0) {
                int bu = this.random.nextInt(bt);
                new PumpkinPatchFeature().place(this.world, this.random, this.pos.add(br, bu, bs));
            }
        }

        for (int bv = 0; bv < this.cactusAttempts; bv++) {
            int bw = this.random.nextInt(16) + 8;
            int bx = this.random.nextInt(16) + 8;
            int by = this.world.getHeight(this.pos.add(bw, 0, bx)).getY() * 2;
            if (by > 0) {
                int bz = this.random.nextInt(by);
                this.cactus.place(this.world, this.random, this.pos.add(bw, bz, bx));
            }
        }

        if (this.placeLakes) {
            for (int ca = 0; ca < 50; ca++) {
                int cb = this.random.nextInt(16) + 8;
                int cc = this.random.nextInt(16) + 8;
                int cd = this.random.nextInt(248) + 8;
                if (cd > 0) {
                    int ce = this.random.nextInt(cd);
                    BlockPos blockPos7 = this.pos.add(cb, ce, cc);
                    new LiquidFallFeature(Blocks.FLOWING_WATER).place(this.world, this.random, blockPos7);
                }
            }

            for (int cf = 0; cf < 20; cf++) {
                int cg = this.random.nextInt(16) + 8;
                int ch = this.random.nextInt(16) + 8;
                int ci = this.random.nextInt(this.random.nextInt(this.random.nextInt(240) + 8) + 8);
                BlockPos blockPos8 = this.pos.add(cg, ci, ch);
                new LiquidFallFeature(Blocks.FLOWING_LAVA).place(this.world, this.random, blockPos8);
            }
        }
    }

    protected void placeVeinLinear(int count, Feature vein, int minHeight, int maxHeight) {
        if (maxHeight < minHeight) {
            int i = minHeight;
            minHeight = maxHeight;
            maxHeight = i;
        } else if (maxHeight == minHeight) {
            if (minHeight < 255) {
                maxHeight++;
            } else {
                minHeight--;
            }
        }

        for (int j = 0; j < count; j++) {
            BlockPos blockPos = this.pos.add(this.random.nextInt(16), this.random.nextInt(maxHeight - minHeight) + minHeight, this.random.nextInt(16));
            vein.place(this.world, this.random, blockPos);
        }
    }

    protected void placeVeinTriangular(int count, Feature vein, int minHeight, int maxHeight) {
        for (int i = 0; i < count; i++) {
            BlockPos blockPos = this.pos
                .add(this.random.nextInt(16), this.random.nextInt(maxHeight) + this.random.nextInt(maxHeight) + minHeight - maxHeight, this.random.nextInt(16));
            vein.place(this.world, this.random, blockPos);
        }
    }

    protected void placeVeins() {
        this.placeVeinLinear(this.options.dirtCount, this.dirtVein, this.options.dirtMinHeight, this.options.dirtMaxHeight);
        this.placeVeinLinear(this.options.gravelCount, this.gravelVein, this.options.gravelMinHeight, this.options.gravelMaxHeight);
        this.placeVeinLinear(this.options.dioriteCount, this.dioriteVein, this.options.dioriteMinHeight, this.options.dioriteMaxHeight);
        this.placeVeinLinear(this.options.graniteCount, this.graniteVein, this.options.graniteMinHeight, this.options.graniteMaxHeight);
        this.placeVeinLinear(this.options.andesiteCount, this.andesiteVein, this.options.andesiteMinHeight, this.options.andesiteMaxHeight);
        this.placeVeinLinear(this.options.coalCount, this.coalOreVein, this.options.coalMinHeight, this.options.coalMaxHeight);
        this.placeVeinLinear(this.options.ironCount, this.ironOreVein, this.options.ironMinHeight, this.options.ironMaxHeight);
        this.placeVeinLinear(this.options.goldCount, this.goldOreVein, this.options.goldMinHeight, this.options.goldMaxHeight);
        this.placeVeinLinear(this.options.redstoneCount, this.redstoneOreVein, this.options.redstoneMinHeight, this.options.redstoneMaxHeight);
        this.placeVeinLinear(this.options.diamondCount, this.diamondOreVein, this.options.diamondMinHeight, this.options.diamondMaxHeight);
        this.placeVeinTriangular(this.options.lapisCount, this.lapisOreVein, this.options.lapisMinHeight, this.options.lapisMaxHeight);
    }
}
