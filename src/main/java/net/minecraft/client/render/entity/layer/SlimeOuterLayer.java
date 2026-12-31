package net.minecraft.client.render.entity.layer;

import net.minecraft.client.render.entity.SlimeRenderer;
import net.minecraft.client.render.model.Model;
import net.minecraft.client.render.model.entity.SlimeModel;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.entity.living.mob.monster.SlimeEntity;
import org.lwjgl.opengl.GL11;

public class SlimeOuterLayer implements EntityRenderLayer<SlimeEntity> {
    private final SlimeRenderer parent;
    private final Model model = new SlimeModel(0);

    public SlimeOuterLayer(SlimeRenderer parent) {
        this.parent = parent;
    }

    public void render(
        SlimeEntity entity, float walkAnimationProgress, float walkAnimationSpeed, float tickDelta, float bob, float yaw, float pitch, float scale
    ) {
        if (!entity.isInvisible()) {
            GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.enableNormalize();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            this.model.copyPropertiesFrom(this.parent.getModel());
            this.model.render(entity, walkAnimationProgress, walkAnimationSpeed, bob, yaw, pitch, scale);
            GlStateManager.disableBlend();
            GlStateManager.disableNormalize();
        }
    }

    @Override
    public boolean colorsWhenDamaged() {
        return true;
    }
}
