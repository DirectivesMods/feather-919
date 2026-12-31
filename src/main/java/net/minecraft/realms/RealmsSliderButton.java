package net.minecraft.realms;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.util.math.MathHelper;

public class RealmsSliderButton extends RealmsButton {
    public float value = 1.0F;
    public boolean dragging;
    private final float min;
    private final float max;
    private int f_52753498;

    public RealmsSliderButton(int id, int x, int y, int width, int max, int i) {
        this(id, x, y, width, i, 0, 1.0F, max);
    }

    public RealmsSliderButton(int id, int x, int y, int width, int i, int initialValue, float f, float g) {
        super(id, x, y, width, 20, "");
        this.min = f;
        this.max = g;
        this.value = this.normalize(initialValue);
        this.getProxy().message = this.getMessage();
    }

    public String getMessage() {
        return "";
    }

    public float normalize(float value) {
        return MathHelper.clamp((this.m_62135529(value) - this.min) / (this.max - this.min), 0.0F, 1.0F);
    }

    public float denormalize(float value) {
        return this.m_62135529(this.min + (this.max - this.min) * MathHelper.clamp(value, 0.0F, 1.0F));
    }

    public float m_62135529(float value) {
        value = this.m_76977555(value);
        return MathHelper.clamp(value, this.min, this.max);
    }

    protected float m_76977555(float value) {
        if (this.f_52753498 > 0) {
            value = this.f_52753498 * Math.round(value / this.f_52753498);
        }

        return value;
    }

    @Override
    public int getSuperYImage(boolean hovered) {
        return 0;
    }

    @Override
    public void renderBackground(int mouseX, int mouseY) {
        if (this.getProxy().visible) {
            if (this.dragging) {
                this.value = (float)(mouseX - (this.getProxy().x + 4)) / (this.getProxy().getWidth() - 8);
                this.value = MathHelper.clamp(this.value, 0.0F, 1.0F);
                float f = this.denormalize(this.value);
                this.onChanged(f);
                this.value = this.normalize(f);
                this.getProxy().message = this.getMessage();
            }

            Minecraft.getInstance().getTextureManager().bind(TEXTURE_LOCATION);
            GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            this.drawTexture(this.getProxy().x + (int)(this.value * (this.getProxy().getWidth() - 8)), this.getProxy().y, 0, 66, 4, 20);
            this.drawTexture(this.getProxy().x + (int)(this.value * (this.getProxy().getWidth() - 8)) + 4, this.getProxy().y, 196, 66, 4, 20);
        }
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY) {
        this.value = (float)(mouseX - (this.getProxy().x + 4)) / (this.getProxy().getWidth() - 8);
        this.value = MathHelper.clamp(this.value, 0.0F, 1.0F);
        this.onChanged(this.denormalize(this.value));
        this.getProxy().message = this.getMessage();
        this.dragging = true;
    }

    public void onChanged(float value) {
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        this.dragging = false;
    }
}
