package net.minecraft.client.gui;

import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.texture.TextureAtlasSprite;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.resource.Identifier;
import org.lwjgl.opengl.GL11;

public class GuiElement {
    public static final Identifier BACKGROUND_LOCATION = new Identifier("textures/gui/options_background.png");
    public static final Identifier STATS_ICONS_LOCATION = new Identifier("textures/gui/container/stats_icons.png");
    public static final Identifier ICONS_LOCATION = new Identifier("textures/gui/icons.png");
    protected float drawOffset;

    protected void drawHorizontalLine(int x1, int x2, int y, int color) {
        if (x2 < x1) {
            int i = x1;
            x1 = x2;
            x2 = i;
        }

        fill(x1, y, x2 + 1, y + 1, color);
    }

    protected void drawVerticalLine(int x, int y1, int y2, int color) {
        if (y2 < y1) {
            int i = y1;
            y1 = y2;
            y2 = i;
        }

        fill(x, y1 + 1, x + 1, y2, color);
    }

    public static void fill(int x1, int y1, int x2, int y2, int color) {
        if (x1 < x2) {
            int i = x1;
            x1 = x2;
            x2 = i;
        }

        if (y1 < y2) {
            int j = y1;
            y1 = y2;
            y2 = j;
        }

        float f = (color >> 24 & 0xFF) / 255.0F;
        float g = (color >> 16 & 0xFF) / 255.0F;
        float h = (color >> 8 & 0xFF) / 255.0F;
        float k = (color & 0xFF) / 255.0F;
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        GlStateManager.enableBlend();
        GlStateManager.disableTexture();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.color4f(g, h, k, f);
        bufferBuilder.begin(7, DefaultVertexFormat.POSITION);
        bufferBuilder.vertex(x1, y2, 0.0).nextVertex();
        bufferBuilder.vertex(x2, y2, 0.0).nextVertex();
        bufferBuilder.vertex(x2, y1, 0.0).nextVertex();
        bufferBuilder.vertex(x1, y1, 0.0).nextVertex();
        tesselator.end();
        GlStateManager.enableTexture();
        GlStateManager.disableBlend();
    }

    protected void fillGradient(int x1, int y1, int x2, int y2, int color1, int color2) {
        float f = (color1 >> 24 & 0xFF) / 255.0F;
        float g = (color1 >> 16 & 0xFF) / 255.0F;
        float h = (color1 >> 8 & 0xFF) / 255.0F;
        float i = (color1 & 0xFF) / 255.0F;
        float j = (color2 >> 24 & 0xFF) / 255.0F;
        float k = (color2 >> 16 & 0xFF) / 255.0F;
        float l = (color2 >> 8 & 0xFF) / 255.0F;
        float m = (color2 & 0xFF) / 255.0F;
        GlStateManager.disableTexture();
        GlStateManager.enableBlend();
        GlStateManager.disableAlphaTest();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        bufferBuilder.begin(7, DefaultVertexFormat.POSITION_COLOR);
        bufferBuilder.vertex(x2, y1, this.drawOffset).color(g, h, i, f).nextVertex();
        bufferBuilder.vertex(x1, y1, this.drawOffset).color(g, h, i, f).nextVertex();
        bufferBuilder.vertex(x1, y2, this.drawOffset).color(k, l, m, j).nextVertex();
        bufferBuilder.vertex(x2, y2, this.drawOffset).color(k, l, m, j).nextVertex();
        tesselator.end();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.disableBlend();
        GlStateManager.enableAlphaTest();
        GlStateManager.enableTexture();
    }

    public void drawCenteredString(TextRenderer textRenderer, String text, int centerX, int y, int color) {
        textRenderer.drawWithShadow(text, centerX - textRenderer.getWidth(text) / 2, y, color);
    }

    public void drawString(TextRenderer textRenderer, String text, int x, int y, int color) {
        textRenderer.drawWithShadow(text, x, y, color);
    }

    public void drawTexture(int x, int y, int u, int v, int width, int height) {
        float f = 0.00390625F;
        float g = 0.00390625F;
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX);
        bufferBuilder.vertex(x + 0, y + height, this.drawOffset).texture((u + 0) * f, (v + height) * g).nextVertex();
        bufferBuilder.vertex(x + width, y + height, this.drawOffset).texture((u + width) * f, (v + height) * g).nextVertex();
        bufferBuilder.vertex(x + width, y + 0, this.drawOffset).texture((u + width) * f, (v + 0) * g).nextVertex();
        bufferBuilder.vertex(x + 0, y + 0, this.drawOffset).texture((u + 0) * f, (v + 0) * g).nextVertex();
        tesselator.end();
    }

    public void drawTexture(float x, float y, int u, int v, int width, int height) {
        float f = 0.00390625F;
        float g = 0.00390625F;
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX);
        bufferBuilder.vertex(x + 0.0F, y + height, this.drawOffset).texture((u + 0) * f, (v + height) * g).nextVertex();
        bufferBuilder.vertex(x + width, y + height, this.drawOffset).texture((u + width) * f, (v + height) * g).nextVertex();
        bufferBuilder.vertex(x + width, y + 0.0F, this.drawOffset).texture((u + width) * f, (v + 0) * g).nextVertex();
        bufferBuilder.vertex(x + 0.0F, y + 0.0F, this.drawOffset).texture((u + 0) * f, (v + 0) * g).nextVertex();
        tesselator.end();
    }

    public void drawSprite(int x, int y, TextureAtlasSprite sprite, int width, int height) {
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX);
        bufferBuilder.vertex(x + 0, y + height, this.drawOffset).texture(sprite.getUMin(), sprite.getVMax()).nextVertex();
        bufferBuilder.vertex(x + width, y + height, this.drawOffset).texture(sprite.getUMax(), sprite.getVMax()).nextVertex();
        bufferBuilder.vertex(x + width, y + 0, this.drawOffset).texture(sprite.getUMax(), sprite.getVMin()).nextVertex();
        bufferBuilder.vertex(x + 0, y + 0, this.drawOffset).texture(sprite.getUMin(), sprite.getVMin()).nextVertex();
        tesselator.end();
    }

    public static void drawTexture(int x, int y, float u, float v, int width, int height, float scaleU, float scaleV) {
        float f = 1.0F / scaleU;
        float g = 1.0F / scaleV;
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX);
        bufferBuilder.vertex(x, y + height, 0.0).texture(u * f, (v + height) * g).nextVertex();
        bufferBuilder.vertex(x + width, y + height, 0.0).texture((u + width) * f, (v + height) * g).nextVertex();
        bufferBuilder.vertex(x + width, y, 0.0).texture((u + width) * f, v * g).nextVertex();
        bufferBuilder.vertex(x, y, 0.0).texture(u * f, v * g).nextVertex();
        tesselator.end();
    }

    public static void drawTexture(int x, int y, float u, float v, int textureWidth, int textureHeight, int width, int height, float scaleU, float scaleV) {
        float f = 1.0F / scaleU;
        float g = 1.0F / scaleV;
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX);
        bufferBuilder.vertex(x, y + height, 0.0).texture(u * f, (v + textureHeight) * g).nextVertex();
        bufferBuilder.vertex(x + width, y + height, 0.0).texture((u + textureWidth) * f, (v + textureHeight) * g).nextVertex();
        bufferBuilder.vertex(x + width, y, 0.0).texture((u + textureWidth) * f, v * g).nextVertex();
        bufferBuilder.vertex(x, y, 0.0).texture(u * f, v * g).nextVertex();
        tesselator.end();
    }
}
