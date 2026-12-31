package net.minecraft.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.render.pipeline.RenderTarget;
import net.minecraft.client.render.platform.GLX;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.util.ProgressListener;
import org.lwjgl.opengl.GL11;

public class ProgressRenderer implements ProgressListener {
    private String stage = "";
    private Minecraft minecraft;
    private String title = "";
    private long lastTime = Minecraft.getTime();
    private boolean noAbort;
    private Window window;
    private RenderTarget target;

    public ProgressRenderer(Minecraft minecraft) {
        this.minecraft = minecraft;
        this.window = new Window(minecraft);
        this.target = new RenderTarget(minecraft.width, minecraft.height, false);
        this.target.setFilterMode(9728);
    }

    @Override
    public void updateTitle(String title) {
        this.noAbort = false;
        this.start(title);
    }

    @Override
    public void progressStartNoAbort(String title) {
        this.noAbort = true;
        this.start(title);
    }

    private void start(String title) {
        this.title = title;
        if (!this.minecraft.running) {
            if (!this.noAbort) {
                throw new ProgressRenderError();
            }
        } else {
            GlStateManager.clear(256);
            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            GlStateManager.loadIdentity();
            if (GLX.useFbo()) {
                int i = this.window.getScale();
                GlStateManager.ortho(0.0, this.window.getWidth() * i, this.window.getHeight() * i, 0.0, 100.0, 300.0);
            } else {
                Window window = new Window(this.minecraft);
                GlStateManager.ortho(0.0, window.getScaledWidth(), window.getScaledHeight(), 0.0, 100.0, 300.0);
            }

            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GlStateManager.loadIdentity();
            GlStateManager.translatef(0.0F, 0.0F, -200.0F);
        }
    }

    @Override
    public void progressStage(String stage) {
        if (!this.minecraft.running) {
            if (!this.noAbort) {
                throw new ProgressRenderError();
            }
        } else {
            this.lastTime = 0L;
            this.stage = stage;
            this.progressStagePercentage(-1);
            this.lastTime = 0L;
        }
    }

    @Override
    public void progressStagePercentage(int percentage) {
        if (!this.minecraft.running) {
            if (!this.noAbort) {
                throw new ProgressRenderError();
            }
        } else {
            long l = Minecraft.getTime();
            if (l - this.lastTime >= 100L) {
                this.lastTime = l;
                Window window = new Window(this.minecraft);
                int i = window.getScale();
                int j = window.getWidth();
                int k = window.getHeight();
                if (GLX.useFbo()) {
                    this.target.clear();
                } else {
                    GlStateManager.clear(256);
                }

                this.target.bindWrite(false);
                GlStateManager.matrixMode(GL11.GL_PROJECTION);
                GlStateManager.loadIdentity();
                GlStateManager.ortho(0.0, window.getScaledWidth(), window.getScaledHeight(), 0.0, 100.0, 300.0);
                GlStateManager.matrixMode(GL11.GL_MODELVIEW);
                GlStateManager.loadIdentity();
                GlStateManager.translatef(0.0F, 0.0F, -200.0F);
                if (!GLX.useFbo()) {
                    GlStateManager.clear(16640);
                }

                Tesselator tesselator = Tesselator.getInstance();
                BufferBuilder bufferBuilder = tesselator.getBuffer();
                this.minecraft.getTextureManager().bind(GuiElement.BACKGROUND_LOCATION);
                float f = 32.0F;
                bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX_COLOR);
                bufferBuilder.vertex(0.0, k, 0.0).texture(0.0, k / f).color(64, 64, 64, 255).nextVertex();
                bufferBuilder.vertex(j, k, 0.0).texture(j / f, k / f).color(64, 64, 64, 255).nextVertex();
                bufferBuilder.vertex(j, 0.0, 0.0).texture(j / f, 0.0).color(64, 64, 64, 255).nextVertex();
                bufferBuilder.vertex(0.0, 0.0, 0.0).texture(0.0, 0.0).color(64, 64, 64, 255).nextVertex();
                tesselator.end();
                if (percentage >= 0) {
                    int m = 100;
                    int n = 2;
                    int o = j / 2 - m / 2;
                    int p = k / 2 + 16;
                    GlStateManager.disableTexture();
                    bufferBuilder.begin(7, DefaultVertexFormat.POSITION_COLOR);
                    bufferBuilder.vertex(o, p, 0.0).color(128, 128, 128, 255).nextVertex();
                    bufferBuilder.vertex(o, p + n, 0.0).color(128, 128, 128, 255).nextVertex();
                    bufferBuilder.vertex(o + m, p + n, 0.0).color(128, 128, 128, 255).nextVertex();
                    bufferBuilder.vertex(o + m, p, 0.0).color(128, 128, 128, 255).nextVertex();
                    bufferBuilder.vertex(o, p, 0.0).color(128, 255, 128, 255).nextVertex();
                    bufferBuilder.vertex(o, p + n, 0.0).color(128, 255, 128, 255).nextVertex();
                    bufferBuilder.vertex(o + percentage, p + n, 0.0).color(128, 255, 128, 255).nextVertex();
                    bufferBuilder.vertex(o + percentage, p, 0.0).color(128, 255, 128, 255).nextVertex();
                    tesselator.end();
                    GlStateManager.enableTexture();
                }

                GlStateManager.enableBlend();
                GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
                this.minecraft.textRenderer.drawWithShadow(this.title, (j - this.minecraft.textRenderer.getWidth(this.title)) / 2, k / 2 - 4 - 16, 16777215);
                this.minecraft.textRenderer.drawWithShadow(this.stage, (j - this.minecraft.textRenderer.getWidth(this.stage)) / 2, k / 2 - 4 + 8, 16777215);
                this.target.unbindWrite();
                if (GLX.useFbo()) {
                    this.target.draw(j * i, k * i);
                }

                this.minecraft.updateDisplay();

                try {
                    Thread.yield();
                } catch (Exception var15) {
                }
            }
        }
    }

    @Override
    public void setDone() {
    }
}
