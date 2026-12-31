package net.minecraft.client.render.texture;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class CompassSprite extends TextureAtlasSprite {
    public double angle;
    public double angleDelta;
    public static String name;

    public CompassSprite(String string) {
        super(string);
        name = string;
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.world != null && minecraft.player != null) {
            this.tick(minecraft.world, minecraft.player.x, minecraft.player.z, minecraft.player.yaw, false, false);
        } else {
            this.tick(null, 0.0, 0.0, 0.0, true, false);
        }
    }

    public void tick(World world, double x, double y, double z, boolean findSpawnPoint, boolean skipAngleInterpolation) {
        if (!this.frames.isEmpty()) {
            double d = 0.0;
            if (world != null && !findSpawnPoint) {
                BlockPos blockPos = world.getSpawnPoint();
                double e = blockPos.getX() - x;
                double f = blockPos.getZ() - y;
                z %= 360.0;
                d = -((z - 90.0) * Math.PI / 180.0 - Math.atan2(f, e));
                if (!world.dimension.isNatural()) {
                    d = Math.random() * (float) Math.PI * 2.0;
                }
            }

            if (skipAngleInterpolation) {
                this.angle = d;
            } else {
                double g = d - this.angle;

                while (g < -Math.PI) {
                    g += Math.PI * 2;
                }

                while (g >= Math.PI) {
                    g -= Math.PI * 2;
                }

                g = MathHelper.clamp(g, -1.0, 1.0);
                this.angleDelta += g * 0.1;
                this.angleDelta *= 0.8;
                this.angle = this.angle + this.angleDelta;
            }

            int i = (int)((this.angle / (Math.PI * 2) + 1.0) * this.frames.size()) % this.frames.size();

            while (i < 0) {
                i = (i + this.frames.size()) % this.frames.size();
            }

            if (i != this.activeFrame) {
                this.activeFrame = i;
                TextureUtil.upload(this.frames.get(this.activeFrame), this.width, this.height, this.x, this.y, false, false);
            }
        }
    }
}
