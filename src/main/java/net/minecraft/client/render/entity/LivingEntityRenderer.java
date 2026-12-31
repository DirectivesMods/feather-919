package net.minecraft.client.render.entity;

import com.google.common.collect.Lists;
import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.entity.layer.EntityRenderLayer;
import net.minecraft.client.render.model.Model;
import net.minecraft.client.render.model.PlayerModelPart;
import net.minecraft.client.render.platform.GLX;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.platform.MemoryTracker;
import net.minecraft.client.render.texture.DynamicTexture;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.scoreboard.team.AbstractTeam;
import net.minecraft.scoreboard.team.Team;
import net.minecraft.text.Formatting;
import net.minecraft.util.math.MathHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;

public abstract class LivingEntityRenderer<T extends LivingEntity> extends EntityRenderer<T> {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final DynamicTexture WHITE_TEXTURE = new DynamicTexture(16, 16);
    protected Model model;
    protected FloatBuffer tintBuffer = MemoryTracker.createFloatBuffer(4);
    protected List<EntityRenderLayer<T>> layers = Lists.newArrayList();
    protected boolean renderMarker = false;

    public LivingEntityRenderer(EntityRenderDispatcher dispatcher, Model model, float shadowSize) {
        super(dispatcher);
        this.model = model;
        this.shadowSize = shadowSize;
    }

    protected <V extends LivingEntity, U extends EntityRenderLayer<V>> boolean addLayer(U layer) {
        return this.layers.add((EntityRenderLayer<T>)layer);
    }

    protected <V extends LivingEntity, U extends EntityRenderLayer<V>> boolean removeLayer(U layer) {
        return this.layers.remove(layer);
    }

    public Model getModel() {
        return this.model;
    }

    protected float getRotatedAngle(float prevAng, float ang, float tickDelta) {
        float f = ang - prevAng;

        while (f < -180.0F) {
            f += 360.0F;
        }

        while (f >= 180.0F) {
            f -= 360.0F;
        }

        return prevAng + tickDelta * f;
    }

    public void glTranslate() {
    }

    public void render(T entity, double dx, double dy, double dz, float yaw, float tickDelta) {
        GlStateManager.pushMatrix();
        GlStateManager.disableCull();
        this.model.attackAnimationProgress = this.getAttackAnimationProgress(entity, tickDelta);
        this.model.riding = entity.isRiding();
        this.model.isBaby = entity.isBaby();

        try {
            float f = this.getRotatedAngle(entity.lastBodyYaw, entity.bodyYaw, tickDelta);
            float g = this.getRotatedAngle(entity.lastHeadYaw, entity.headYaw, tickDelta);
            float h = g - f;
            if (entity.isRiding() && entity.vehicle instanceof LivingEntity) {
                LivingEntity livingEntity = (LivingEntity)entity.vehicle;
                f = this.getRotatedAngle(livingEntity.lastBodyYaw, livingEntity.bodyYaw, tickDelta);
                h = g - f;
                float i = MathHelper.wrapDegrees(h);
                if (i < -85.0F) {
                    i = -85.0F;
                }

                if (i >= 85.0F) {
                    i = 85.0F;
                }

                f = g - i;
                if (i * i > 2500.0F) {
                    f += i * 0.2F;
                }
            }

            float j = entity.lastPitch + (entity.pitch - entity.lastPitch) * tickDelta;
            this.applyTranslation(entity, dx, dy, dz);
            float k = this.getBob(entity, tickDelta);
            this.applyRotation(entity, k, f, tickDelta);
            GlStateManager.enableRescaleNormal();
            GlStateManager.scalef(-1.0F, -1.0F, 1.0F);
            this.applyScale(entity, tickDelta);
            float l = 0.0625F;
            GlStateManager.translatef(0.0F, -1.5078125F, 0.0F);
            float m = entity.lastWalkAnimationSpeed + (entity.walkAnimationSpeed - entity.lastWalkAnimationSpeed) * tickDelta;
            float n = entity.walkAnimationProgress - entity.walkAnimationSpeed * (1.0F - tickDelta);
            if (entity.isBaby()) {
                n *= 3.0F;
            }

            if (m > 1.0F) {
                m = 1.0F;
            }

            GlStateManager.enableAlphaTest();
            this.model.prepare(entity, n, m, tickDelta);
            this.model.setupAnimation(n, m, k, h, j, 0.0625F, entity);
            if (this.renderMarker) {
                boolean bl = this.setupSolidState(entity);
                this.renderModel(entity, n, m, k, h, j, 0.0625F);
                if (bl) {
                    this.tearDownSolidState();
                }
            } else {
                boolean bl2 = this.setupOverlayColor(entity, tickDelta);
                this.renderModel(entity, n, m, k, h, j, 0.0625F);
                if (bl2) {
                    this.tearDownOverlayColor();
                }

                GlStateManager.depthMask(true);
                if (!(entity instanceof PlayerEntity) || !((PlayerEntity)entity).isSpectator()) {
                    this.renderLayers(entity, n, m, tickDelta, k, h, j, 0.0625F);
                }
            }

            GlStateManager.disableRescaleNormal();
        } catch (Exception exception) {
            LOGGER.error("Couldn't render entity", exception);
        }

        GlStateManager.activeTexture(GLX.GL_TEXTURE1);
        GlStateManager.enableTexture();
        GlStateManager.activeTexture(GLX.GL_TEXTURE0);
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
        if (!this.renderMarker) {
            super.render(entity, dx, dy, dz, yaw, tickDelta);
        }
    }

    protected boolean setupSolidState(T entity) {
        int i = 16777215;
        if (entity instanceof PlayerEntity) {
            Team team = (Team)entity.getScoreboardTeam();
            if (team != null) {
                String string = TextRenderer.isolateFormatting(team.getPrefix());
                if (string.length() >= 2) {
                    i = this.getTextRenderer().getColor(string.charAt(1));
                }
            }
        }

        float f = (i >> 16 & 0xFF) / 255.0F;
        float g = (i >> 8 & 0xFF) / 255.0F;
        float h = (i & 0xFF) / 255.0F;
        GlStateManager.disableLighting();
        GlStateManager.activeTexture(GLX.GL_TEXTURE0);
        GlStateManager.color4f(f, g, h, 1.0F);
        GlStateManager.disableTexture();
        GlStateManager.activeTexture(GLX.GL_TEXTURE1);
        GlStateManager.disableTexture();
        GlStateManager.activeTexture(GLX.GL_TEXTURE0);
        return true;
    }

    protected void tearDownSolidState() {
        GlStateManager.enableLighting();
        GlStateManager.activeTexture(GLX.GL_TEXTURE0);
        GlStateManager.enableTexture();
        GlStateManager.activeTexture(GLX.GL_TEXTURE1);
        GlStateManager.enableTexture();
        GlStateManager.activeTexture(GLX.GL_TEXTURE0);
    }

    protected void renderModel(T entity, float walkAnimationProgress, float walkAnimationSpeed, float bob, float yaw, float pitch, float scale) {
        boolean bl = !entity.isInvisible();
        boolean bl2 = !bl && !entity.isInvisibleTo(Minecraft.getInstance().player);
        if (bl || bl2) {
            if (!this.bindTexture(entity)) {
                return;
            }

            if (bl2) {
                GlStateManager.pushMatrix();
                GlStateManager.color4f(1.0F, 1.0F, 1.0F, 0.15F);
                GlStateManager.depthMask(false);
                GlStateManager.enableBlend();
                GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GlStateManager.alphaFunc(GL11.GL_GREATER, 0.003921569F);
            }

            this.model.render(entity, walkAnimationProgress, walkAnimationSpeed, bob, yaw, pitch, scale);
            if (bl2) {
                GlStateManager.disableBlend();
                GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
                GlStateManager.popMatrix();
                GlStateManager.depthMask(true);
            }
        }
    }

    protected boolean setupOverlayColor(T entity, float tickDelta) {
        return this.setupOverlayColor(entity, tickDelta, true);
    }

    protected boolean setupOverlayColor(T entity, float tickDelta, boolean alwaysRender) {
        float f = entity.getBrightness(tickDelta);
        int i = this.getOverlayColor(entity, f, tickDelta);
        boolean bl = (i >> 24 & 0xFF) > 0;
        boolean bl2 = entity.damagedTimer > 0 || entity.deathTicks > 0;
        if (!bl && !bl2) {
            return false;
        }

        if (!bl && !alwaysRender) {
            return false;
        }

        GlStateManager.activeTexture(GLX.GL_TEXTURE0);
        GlStateManager.enableTexture();
        GL11.glTexEnvi(8960, 8704, GLX.GL_COMBINE);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_RGB, 8448);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_RGB, GLX.GL_TEXTURE0);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE1_RGB, GLX.GL_PRIMARY_COLOR);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND1_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_ALPHA, 7681);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_ALPHA, GLX.GL_TEXTURE0);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_ALPHA, 770);
        GlStateManager.activeTexture(GLX.GL_TEXTURE1);
        GlStateManager.enableTexture();
        GL11.glTexEnvi(8960, 8704, GLX.GL_COMBINE);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_RGB, GLX.GL_INTERPOLATE);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_RGB, GLX.GL_CONSTANT);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE1_RGB, GLX.GL_PREVIOUS);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE2_RGB, GLX.GL_CONSTANT);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND1_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND2_RGB, 770);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_ALPHA, 7681);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_ALPHA, GLX.GL_PREVIOUS);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_ALPHA, 770);
        ((Buffer)this.tintBuffer).position(0);
        if (bl2) {
            this.tintBuffer.put(1.0F);
            this.tintBuffer.put(0.0F);
            this.tintBuffer.put(0.0F);
            this.tintBuffer.put(0.3F);
        } else {
            float g = (i >> 24 & 0xFF) / 255.0F;
            float h = (i >> 16 & 0xFF) / 255.0F;
            float j = (i >> 8 & 0xFF) / 255.0F;
            float k = (i & 0xFF) / 255.0F;
            this.tintBuffer.put(h);
            this.tintBuffer.put(j);
            this.tintBuffer.put(k);
            this.tintBuffer.put(1.0F - g);
        }

        ((Buffer)this.tintBuffer).flip();
        GL11.glTexEnv(8960, 8705, this.tintBuffer);
        GlStateManager.activeTexture(GLX.GL_TEXTURE2);
        GlStateManager.enableTexture();
        GlStateManager.bindTexture(WHITE_TEXTURE.getGlId());
        GL11.glTexEnvi(8960, 8704, GLX.GL_COMBINE);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_RGB, 8448);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_RGB, GLX.GL_PREVIOUS);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE1_RGB, GLX.GL_TEXTURE1);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND1_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_ALPHA, 7681);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_ALPHA, GLX.GL_PREVIOUS);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_ALPHA, 770);
        GlStateManager.activeTexture(GLX.GL_TEXTURE0);
        return true;
    }

    protected void tearDownOverlayColor() {
        GlStateManager.activeTexture(GLX.GL_TEXTURE0);
        GlStateManager.enableTexture();
        GL11.glTexEnvi(8960, 8704, GLX.GL_COMBINE);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_RGB, 8448);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_RGB, GLX.GL_TEXTURE0);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE1_RGB, GLX.GL_PRIMARY_COLOR);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND1_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_ALPHA, 8448);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_ALPHA, GLX.GL_TEXTURE0);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE1_ALPHA, GLX.GL_PRIMARY_COLOR);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_ALPHA, 770);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND1_ALPHA, 770);
        GlStateManager.activeTexture(GLX.GL_TEXTURE1);
        GL11.glTexEnvi(8960, 8704, GLX.GL_COMBINE);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_RGB, 8448);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND1_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_RGB, 5890);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE1_RGB, GLX.GL_PREVIOUS);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_ALPHA, 8448);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_ALPHA, 770);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_ALPHA, 5890);
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.activeTexture(GLX.GL_TEXTURE2);
        GlStateManager.disableTexture();
        GlStateManager.bindTexture(0);
        GL11.glTexEnvi(8960, 8704, GLX.GL_COMBINE);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_RGB, 8448);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND1_RGB, 768);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_RGB, 5890);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE1_RGB, GLX.GL_PREVIOUS);
        GL11.glTexEnvi(8960, GLX.GL_COMBINE_ALPHA, 8448);
        GL11.glTexEnvi(8960, GLX.GL_OPERAND0_ALPHA, 770);
        GL11.glTexEnvi(8960, GLX.GL_SOURCE0_ALPHA, 5890);
        GlStateManager.activeTexture(GLX.GL_TEXTURE0);
    }

    protected void applyTranslation(T entity, double dx, double dy, double dz) {
        GlStateManager.translatef((float)dx, (float)dy, (float)dz);
    }

    protected void applyRotation(T entity, float bob, float bodyYaw, float tickDelta) {
        GlStateManager.rotatef(180.0F - bodyYaw, 0.0F, 1.0F, 0.0F);
        if (entity.deathTicks > 0) {
            float f = (entity.deathTicks + tickDelta - 1.0F) / 20.0F * 1.6F;
            f = MathHelper.sqrt(f);
            if (f > 1.0F) {
                f = 1.0F;
            }

            GlStateManager.rotatef(f * this.getDeathYaw(entity), 0.0F, 0.0F, 1.0F);
        } else {
            String string = Formatting.strip(entity.getName());
            if (string != null
                && (string.equals("Dinnerbone") || string.equals("Grumm"))
                && (!(entity instanceof PlayerEntity) || ((PlayerEntity)entity).isModelPartVisible(PlayerModelPart.CAPE))) {
                GlStateManager.translatef(0.0F, entity.height + 0.1F, 0.0F);
                GlStateManager.rotatef(180.0F, 0.0F, 0.0F, 1.0F);
            }
        }
    }

    protected float getAttackAnimationProgress(T entity, float tickDelta) {
        return entity.getAttackAnimationProgress(tickDelta);
    }

    protected float getBob(T entity, float tickDelta) {
        return entity.ticks + tickDelta;
    }

    protected void renderLayers(
        T entity, float walkAnimationProgress, float walkAnimationSpeed, float tickDelta, float bob, float yaw, float pitch, float scale
    ) {
        for (EntityRenderLayer<T> entityRenderLayer : this.layers) {
            boolean bl = this.setupOverlayColor(entity, tickDelta, entityRenderLayer.colorsWhenDamaged());
            entityRenderLayer.render(entity, walkAnimationProgress, walkAnimationSpeed, tickDelta, bob, yaw, pitch, scale);
            if (bl) {
                this.tearDownOverlayColor();
            }
        }
    }

    protected float getDeathYaw(T entity) {
        return 90.0F;
    }

    protected int getOverlayColor(T entity, float brightness, float timeDelta) {
        return 0;
    }

    protected void applyScale(T entity, float scale) {
    }

    public void renderNameTag(T entity, double dx, double dy, double dz) {
        if (this.shouldRenderNameTag(entity)) {
            double d = entity.squaredDistanceTo(this.dispatcher.camera);
            float f = entity.isSneaking() ? 32.0F : 64.0F;
            if (!(d >= f * f)) {
                String string = entity.getDisplayName().buildFormattedString();
                float g = 0.02666667F;
                GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
                if (entity.isSneaking()) {
                    TextRenderer textRenderer = this.getTextRenderer();
                    GlStateManager.pushMatrix();
                    GlStateManager.translatef((float)dx, (float)dy + entity.height + 0.5F - (entity.isBaby() ? entity.height / 2.0F : 0.0F), (float)dz);
                    GL11.glNormal3f(0.0F, 1.0F, 0.0F);
                    GlStateManager.rotatef(-this.dispatcher.cameraYaw, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotatef(this.dispatcher.cameraPitch, 1.0F, 0.0F, 0.0F);
                    GlStateManager.scalef(-0.02666667F, -0.02666667F, 0.02666667F);
                    GlStateManager.translatef(0.0F, 9.374999F, 0.0F);
                    GlStateManager.disableLighting();
                    GlStateManager.depthMask(false);
                    GlStateManager.enableBlend();
                    GlStateManager.disableTexture();
                    GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
                    int i = textRenderer.getWidth(string) / 2;
                    Tesselator tesselator = Tesselator.getInstance();
                    BufferBuilder bufferBuilder = tesselator.getBuffer();
                    bufferBuilder.begin(7, DefaultVertexFormat.POSITION_COLOR);
                    bufferBuilder.vertex(-i - 1, -1.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).nextVertex();
                    bufferBuilder.vertex(-i - 1, 8.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).nextVertex();
                    bufferBuilder.vertex(i + 1, 8.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).nextVertex();
                    bufferBuilder.vertex(i + 1, -1.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).nextVertex();
                    tesselator.end();
                    GlStateManager.enableTexture();
                    GlStateManager.depthMask(true);
                    textRenderer.draw(string, -textRenderer.getWidth(string) / 2, 0, 553648127);
                    GlStateManager.enableLighting();
                    GlStateManager.disableBlend();
                    GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
                    GlStateManager.popMatrix();
                } else {
                    this.renderNameTag(entity, dx, dy - (entity.isBaby() ? entity.height / 2.0F : 0.0), dz, string, 0.02666667F, d);
                }
            }
        }
    }

    protected boolean shouldRenderNameTag(T entity) {
        LocalClientPlayerEntity localClientPlayerEntity = Minecraft.getInstance().player;
        if (entity instanceof PlayerEntity && entity != localClientPlayerEntity) {
            AbstractTeam abstractTeam = entity.getScoreboardTeam();
            AbstractTeam abstractTeam2 = localClientPlayerEntity.getScoreboardTeam();
            if (abstractTeam != null) {
                AbstractTeam.Visibility visibility = abstractTeam.getNameTagVisibility();
                switch (visibility) {
                    case ALWAYS:
                        return true;
                    case NEVER:
                        return false;
                    case HIDE_FOR_OTHER_TEAMS:
                        return abstractTeam2 == null || abstractTeam.isAlliedTo(abstractTeam2);
                    case HIDE_FOR_OWN_TEAM:
                        return abstractTeam2 == null || !abstractTeam.isAlliedTo(abstractTeam2);
                    default:
                        return true;
                }
            }
        }

        return Minecraft.isDisplayGui() && entity != this.dispatcher.camera && !entity.isInvisibleTo(localClientPlayerEntity) && entity.rider == null;
    }

    public void setSolidRender(boolean solidRender) {
        this.renderMarker = solidRender;
    }

    static {
        int[] is = WHITE_TEXTURE.getPixels();

        for (int i = 0; i < 256; i++) {
            is[i] = -1;
        }

        WHITE_TEXTURE.upload();
    }
}
