package net.minecraft.client.entity.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.texture.TextureManager;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.entity.Entity;
import net.minecraft.resource.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

public class FootstepParticle extends Particle {
    private static final Identifier FOOTPRINT_LOCATION = new Identifier("textures/particle/footprint.png");
    private int age;
    private int maxAge;
    private TextureManager textureManager;

    protected FootstepParticle(TextureManager textureManager, World world, double x, double y, double z) {
        super(world, x, y, z, 0.0, 0.0, 0.0);
        this.textureManager = textureManager;
        this.velocityX = this.velocityY = this.velocityZ = 0.0;
        this.maxAge = 200;
    }

    @Override
    public void render(BufferBuilder bufferBuilder, Entity camera, float tickDelta, float dx, float dy, float dz, float forwards, float sideways) {
        float f = (this.age + tickDelta) / this.maxAge;
        f *= f;
        float g = 2.0F - f * 2.0F;
        if (g > 1.0F) {
            g = 1.0F;
        }

        g *= 0.2F;
        GlStateManager.disableLighting();
        float h = 0.125F;
        float i = (float)(this.x - cameraX);
        float j = (float)(this.y - cameraY);
        float k = (float)(this.z - cameraZ);
        float l = this.world.getBrightness(new BlockPos(this));
        this.textureManager.bind(FOOTPRINT_LOCATION);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX_COLOR);
        bufferBuilder.vertex(i - 0.125F, j, k + 0.125F).texture(0.0, 1.0).color(l, l, l, g).nextVertex();
        bufferBuilder.vertex(i + 0.125F, j, k + 0.125F).texture(1.0, 1.0).color(l, l, l, g).nextVertex();
        bufferBuilder.vertex(i + 0.125F, j, k - 0.125F).texture(1.0, 0.0).color(l, l, l, g).nextVertex();
        bufferBuilder.vertex(i - 0.125F, j, k - 0.125F).texture(0.0, 0.0).color(l, l, l, g).nextVertex();
        Tesselator.getInstance().end();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
    }

    @Override
    public void tick() {
        this.age++;
        if (this.age == this.maxAge) {
            this.remove();
        }
    }

    @Override
    public int getAtlasType() {
        return 3;
    }

    public static class Factory implements ParticleFactory {
        @Override
        public Particle create(int type, World world, double x, double y, double z, double velocityX, double velocityY, double velocityZ, int... parameters) {
            return new FootstepParticle(Minecraft.getInstance().getTextureManager(), world, x, y, z);
        }
    }
}
