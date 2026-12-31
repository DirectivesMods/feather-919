package net.minecraft.client.render.block;

import net.minecraft.block.LiquidBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.texture.TextureAtlas;
import net.minecraft.client.render.texture.TextureAtlasSprite;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldView;

public class LiquidRenderer {
    private TextureAtlasSprite[] lavaSprites = new TextureAtlasSprite[2];
    private TextureAtlasSprite[] waterSprites = new TextureAtlasSprite[2];

    public LiquidRenderer() {
        this.reload();
    }

    protected void reload() {
        TextureAtlas textureAtlas = Minecraft.getInstance().getBlocksAtlas();
        this.lavaSprites[0] = textureAtlas.getSprite("minecraft:blocks/lava_still");
        this.lavaSprites[1] = textureAtlas.getSprite("minecraft:blocks/lava_flow");
        this.waterSprites[0] = textureAtlas.getSprite("minecraft:blocks/water_still");
        this.waterSprites[1] = textureAtlas.getSprite("minecraft:blocks/water_flow");
    }

    public boolean render(WorldView world, BlockState state, BlockPos pos, BufferBuilder bufferBuilder) {
        LiquidBlock liquidBlock = (LiquidBlock)state.getBlock();
        liquidBlock.updateShape(world, pos);
        TextureAtlasSprite[] textureAtlasSprites = liquidBlock.getMaterial() == Material.LAVA ? this.lavaSprites : this.waterSprites;
        int i = liquidBlock.getColorTint(world, pos);
        float f = (i >> 16 & 0xFF) / 255.0F;
        float g = (i >> 8 & 0xFF) / 255.0F;
        float h = (i & 0xFF) / 255.0F;
        boolean bl = liquidBlock.shouldRenderFace(world, pos.up(), Direction.UP);
        boolean bl2 = liquidBlock.shouldRenderFace(world, pos.down(), Direction.DOWN);
        boolean[] bls = new boolean[]{
            liquidBlock.shouldRenderFace(world, pos.north(), Direction.NORTH),
            liquidBlock.shouldRenderFace(world, pos.south(), Direction.SOUTH),
            liquidBlock.shouldRenderFace(world, pos.west(), Direction.WEST),
            liquidBlock.shouldRenderFace(world, pos.east(), Direction.EAST)
        };
        if (!bl && !bl2 && !bls[0] && !bls[1] && !bls[2] && !bls[3]) {
            return false;
        }

        boolean bl3 = false;
        float j = 0.5F;
        float k = 1.0F;
        float l = 0.8F;
        float m = 0.6F;
        Material material = liquidBlock.getMaterial();
        float n = this.getLiquidHeight(world, pos, material);
        float o = this.getLiquidHeight(world, pos.south(), material);
        float p = this.getLiquidHeight(world, pos.east().south(), material);
        float q = this.getLiquidHeight(world, pos.east(), material);
        double d = pos.getX();
        double e = pos.getY();
        double r = pos.getZ();
        float s = 0.001F;
        if (bl) {
            bl3 = true;
            TextureAtlasSprite textureAtlasSprite = textureAtlasSprites[0];
            float t = (float)LiquidBlock.getFlowAngle(world, pos, material);
            if (t > -999.0F) {
                textureAtlasSprite = textureAtlasSprites[1];
            }

            n -= s;
            o -= s;
            p -= s;
            q -= s;
            float u;
            float w;
            float y;
            float aa;
            float v;
            float x;
            float z;
            float ab;
            if (t < -999.0F) {
                u = textureAtlasSprite.getU(0.0);
                v = textureAtlasSprite.getV(0.0);
                w = u;
                x = textureAtlasSprite.getV(16.0);
                y = textureAtlasSprite.getU(16.0);
                z = x;
                aa = y;
                ab = v;
            } else {
                float ac = MathHelper.sin(t) * 0.25F;
                float ad = MathHelper.cos(t) * 0.25F;
                float ae = 8.0F;
                u = textureAtlasSprite.getU(8.0F + (-ad - ac) * 16.0F);
                v = textureAtlasSprite.getV(8.0F + (-ad + ac) * 16.0F);
                w = textureAtlasSprite.getU(8.0F + (-ad + ac) * 16.0F);
                x = textureAtlasSprite.getV(8.0F + (ad + ac) * 16.0F);
                y = textureAtlasSprite.getU(8.0F + (ad + ac) * 16.0F);
                z = textureAtlasSprite.getV(8.0F + (ad - ac) * 16.0F);
                aa = textureAtlasSprite.getU(8.0F + (ad - ac) * 16.0F);
                ab = textureAtlasSprite.getV(8.0F + (-ad - ac) * 16.0F);
            }

            int an = liquidBlock.getLightColor(world, pos);
            int ao = an >> 16 & 65535;
            int ap = an & 65535;
            float aq = k * f;
            float ar = k * g;
            float as = k * h;
            bufferBuilder.vertex(d + 0.0, e + n, r + 0.0).color(aq, ar, as, 1.0F).texture(u, v).texture(ao, ap).nextVertex();
            bufferBuilder.vertex(d + 0.0, e + o, r + 1.0).color(aq, ar, as, 1.0F).texture(w, x).texture(ao, ap).nextVertex();
            bufferBuilder.vertex(d + 1.0, e + p, r + 1.0).color(aq, ar, as, 1.0F).texture(y, z).texture(ao, ap).nextVertex();
            bufferBuilder.vertex(d + 1.0, e + q, r + 0.0).color(aq, ar, as, 1.0F).texture(aa, ab).texture(ao, ap).nextVertex();
            if (liquidBlock.isNeighboringGap(world, pos.up())) {
                bufferBuilder.vertex(d + 0.0, e + n, r + 0.0).color(aq, ar, as, 1.0F).texture(u, v).texture(ao, ap).nextVertex();
                bufferBuilder.vertex(d + 1.0, e + q, r + 0.0).color(aq, ar, as, 1.0F).texture(aa, ab).texture(ao, ap).nextVertex();
                bufferBuilder.vertex(d + 1.0, e + p, r + 1.0).color(aq, ar, as, 1.0F).texture(y, z).texture(ao, ap).nextVertex();
                bufferBuilder.vertex(d + 0.0, e + o, r + 1.0).color(aq, ar, as, 1.0F).texture(w, x).texture(ao, ap).nextVertex();
            }
        }

        if (bl2) {
            float at = textureAtlasSprites[0].getUMin();
            float au = textureAtlasSprites[0].getUMax();
            float av = textureAtlasSprites[0].getVMin();
            float aw = textureAtlasSprites[0].getVMax();
            int ax = liquidBlock.getLightColor(world, pos.down());
            int ay = ax >> 16 & 65535;
            int az = ax & 65535;
            bufferBuilder.vertex(d, e, r + 1.0).color(j, j, j, 1.0F).texture(at, aw).texture(ay, az).nextVertex();
            bufferBuilder.vertex(d, e, r).color(j, j, j, 1.0F).texture(at, av).texture(ay, az).nextVertex();
            bufferBuilder.vertex(d + 1.0, e, r).color(j, j, j, 1.0F).texture(au, av).texture(ay, az).nextVertex();
            bufferBuilder.vertex(d + 1.0, e, r + 1.0).color(j, j, j, 1.0F).texture(au, aw).texture(ay, az).nextVertex();
            bl3 = true;
        }

        for (int ba = 0; ba < 4; ba++) {
            int bb = 0;
            int bc = 0;
            if (ba == 0) {
                bc--;
            }

            if (ba == 1) {
                bc++;
            }

            if (ba == 2) {
                bb--;
            }

            if (ba == 3) {
                bb++;
            }

            BlockPos blockPos = pos.add(bb, 0, bc);
            TextureAtlasSprite textureAtlasSprite2 = textureAtlasSprites[1];
            if (bls[ba]) {
                float bd;
                float be;
                double bf;
                double bh;
                double bg;
                double bi;
                if (ba == 0) {
                    bd = n;
                    be = q;
                    bf = d;
                    bg = d + 1.0;
                    bh = r + s;
                    bi = r + s;
                } else if (ba == 1) {
                    bd = p;
                    be = o;
                    bf = d + 1.0;
                    bg = d;
                    bh = r + 1.0 - s;
                    bi = r + 1.0 - s;
                } else if (ba == 2) {
                    bd = o;
                    be = n;
                    bf = d + s;
                    bg = d + s;
                    bh = r + 1.0;
                    bi = r;
                } else {
                    bd = q;
                    be = p;
                    bf = d + 1.0 - s;
                    bg = d + 1.0 - s;
                    bh = r;
                    bi = r + 1.0;
                }

                bl3 = true;
                float cc = textureAtlasSprite2.getU(0.0);
                float cd = textureAtlasSprite2.getU(8.0);
                float ce = textureAtlasSprite2.getV((1.0F - bd) * 16.0F * 0.5F);
                float cf = textureAtlasSprite2.getV((1.0F - be) * 16.0F * 0.5F);
                float cg = textureAtlasSprite2.getV(8.0);
                int ch = liquidBlock.getLightColor(world, blockPos);
                int ci = ch >> 16 & 65535;
                int cj = ch & 65535;
                float ck = ba < 2 ? l : m;
                float cl = k * ck * f;
                float cm = k * ck * g;
                float cn = k * ck * h;
                bufferBuilder.vertex(bf, e + bd, bh).color(cl, cm, cn, 1.0F).texture(cc, ce).texture(ci, cj).nextVertex();
                bufferBuilder.vertex(bg, e + be, bi).color(cl, cm, cn, 1.0F).texture(cd, cf).texture(ci, cj).nextVertex();
                bufferBuilder.vertex(bg, e + 0.0, bi).color(cl, cm, cn, 1.0F).texture(cd, cg).texture(ci, cj).nextVertex();
                bufferBuilder.vertex(bf, e + 0.0, bh).color(cl, cm, cn, 1.0F).texture(cc, cg).texture(ci, cj).nextVertex();
                bufferBuilder.vertex(bf, e + 0.0, bh).color(cl, cm, cn, 1.0F).texture(cc, cg).texture(ci, cj).nextVertex();
                bufferBuilder.vertex(bg, e + 0.0, bi).color(cl, cm, cn, 1.0F).texture(cd, cg).texture(ci, cj).nextVertex();
                bufferBuilder.vertex(bg, e + be, bi).color(cl, cm, cn, 1.0F).texture(cd, cf).texture(ci, cj).nextVertex();
                bufferBuilder.vertex(bf, e + bd, bh).color(cl, cm, cn, 1.0F).texture(cc, ce).texture(ci, cj).nextVertex();
            }
        }

        return bl3;
    }

    private float getLiquidHeight(WorldView world, BlockPos pos, Material material) {
        int i = 0;
        float f = 0.0F;

        for (int j = 0; j < 4; j++) {
            BlockPos blockPos = pos.add(-(j & 1), 0, -(j >> 1 & 1));
            if (world.getBlockState(blockPos.up()).getBlock().getMaterial() == material) {
                return 1.0F;
            }

            BlockState blockState = world.getBlockState(blockPos);
            Material material2 = blockState.getBlock().getMaterial();
            if (material2 == material) {
                int k = blockState.get(LiquidBlock.LEVEL);
                if (k >= 8 || k == 0) {
                    f += LiquidBlock.getHeightLoss(k) * 10.0F;
                    i += 10;
                }

                f += LiquidBlock.getHeightLoss(k);
                i++;
            } else if (!material2.isSolid()) {
                f++;
                i++;
            }
        }

        return 1.0F - f / i;
    }
}
