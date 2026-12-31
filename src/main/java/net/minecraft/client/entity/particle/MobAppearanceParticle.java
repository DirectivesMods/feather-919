package net.minecraft.client.entity.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.platform.GLX;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.mob.monster.GuardianEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

public class MobAppearanceParticle extends Particle {
    private LivingEntity mob;

    protected MobAppearanceParticle(World world, double d, double e, double f) {
        super(world, d, e, f, 0.0, 0.0, 0.0);
        this.red = this.green = this.blue = 1.0F;
        this.velocityX = this.velocityY = this.velocityZ = 0.0;
        this.gravity = 0.0F;
        this.lifetime = 30;
    }

    @Override
    public int getAtlasType() {
        return 3;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.mob == null) {
            GuardianEntity guardianEntity = new GuardianEntity(this.world);
            guardianEntity.setGhost();
            this.mob = guardianEntity;
        }
    }

    @Override
    public void render(BufferBuilder bufferBuilder, Entity camera, float tickDelta, float dx, float dy, float dz, float forwards, float sideways) {
        if (this.mob != null) {
            EntityRenderDispatcher entityRenderDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
            entityRenderDispatcher.setCameraPos(Particle.cameraX, Particle.cameraY, Particle.cameraZ);
            float f = 0.42553192F;
            float g = (this.age + tickDelta) / this.lifetime;
            GlStateManager.depthMask(true);
            GlStateManager.enableBlend();
            GlStateManager.enableDepthTest();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            float h = 240.0F;
            GLX.multiTexCoord2f(GLX.GL_TEXTURE1, h, h);
            GlStateManager.pushMatrix();
            float i = 0.05F + 0.5F * MathHelper.sin(g * (float) Math.PI);
            GlStateManager.color4f(1.0F, 1.0F, 1.0F, i);
            GlStateManager.translatef(0.0F, 1.8F, 0.0F);
            GlStateManager.rotatef(180.0F - camera.yaw, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotatef(60.0F - 150.0F * g - camera.pitch, 1.0F, 0.0F, 0.0F);
            GlStateManager.translatef(0.0F, -0.4F, -1.5F);
            GlStateManager.scalef(f, f, f);
            this.mob.yaw = this.mob.lastYaw = 0.0F;
            this.mob.headYaw = this.mob.lastHeadYaw = 0.0F;
            entityRenderDispatcher.render(this.mob, 0.0, 0.0, 0.0, 0.0F, tickDelta);
            GlStateManager.popMatrix();
            GlStateManager.enableDepthTest();
        }
    }

    public static class Factory implements ParticleFactory {
        @Override
        public Particle create(int type, World world, double x, double y, double z, double velocityX, double velocityY, double velocityZ, int... parameters) {
            return new MobAppearanceParticle(world, x, y, z);
        }
    }
}
