package net.minecraft.realms;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.ListWidget;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

public class RealmsSimpleScrolledSelectionListProxy extends ListWidget {
    private final RealmsSimpleScrolledSelectionList delegate;

    public RealmsSimpleScrolledSelectionListProxy(RealmsSimpleScrolledSelectionList proxy, int width, int height, int minY, int maxY, int entryHeight) {
        super(Minecraft.getInstance(), width, height, minY, maxY, entryHeight);
        this.delegate = proxy;
    }

    @Override
    protected int size() {
        return this.delegate.size();
    }

    @Override
    protected void entryClicked(int index, boolean doubleClick, int mouseX, int mouseY) {
        this.delegate.entryClicked(index, doubleClick, mouseX, mouseY);
    }

    @Override
    protected boolean isEntrySelected(int index) {
        return this.delegate.isEntrySelected(index);
    }

    @Override
    protected void renderBackground() {
        this.delegate.renderBackground();
    }

    @Override
    protected void renderEntry(int index, int x, int y, int rowHeight, int mouseX, int mouseY) {
        this.delegate.renderEntry(index, x, y, rowHeight, mouseX, mouseY);
    }

    public int getWidth() {
        return super.width;
    }

    public int getMouseY() {
        return super.mouseY;
    }

    public int getMouseX() {
        return super.mouseX;
    }

    @Override
    protected int getHeight() {
        return this.delegate.getHeight();
    }

    @Override
    protected int getScrollbarPosition() {
        return this.delegate.getScrollbarPosition();
    }

    @Override
    public void handleMouse() {
        super.handleMouse();
    }

    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        if (this.visible) {
            this.mouseX = mouseX;
            this.mouseY = mouseY;
            this.renderBackground();
            int i = this.getScrollbarPosition();
            int j = i + 6;
            this.capScrolling();
            GlStateManager.disableLighting();
            GlStateManager.disableFog();
            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder bufferBuilder = tesselator.getBuffer();
            int k = this.minX + this.width / 2 - this.getRowWidth() / 2 + 2;
            int l = this.minY + 4 - (int)this.scrollAmount;
            if (this.renderHeader) {
                this.renderHeader(k, l, tesselator);
            }

            this.renderList(k, l, mouseX, mouseY);
            GlStateManager.disableDepthTest();
            int m = 4;
            this.renderHoleBackground(0, this.minY, 255, 255);
            this.renderHoleBackground(this.maxY, this.height, 255, 255);
            GlStateManager.enableBlend();
            GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            GlStateManager.disableAlphaTest();
            GlStateManager.shadeModel(GL11.GL_SMOOTH);
            GlStateManager.disableTexture();
            int n = this.getMaxScroll();
            if (n > 0) {
                int o = (this.maxY - this.minY) * (this.maxY - this.minY) / this.getHeight();
                o = MathHelper.clamp(o, 32, this.maxY - this.minY - 8);
                int p = (int)this.scrollAmount * (this.maxY - this.minY - o) / n + this.minY;
                if (p < this.minY) {
                    p = this.minY;
                }

                bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX_COLOR);
                bufferBuilder.vertex(i, this.maxY, 0.0).texture(0.0, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(j, this.maxY, 0.0).texture(1.0, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(j, this.minY, 0.0).texture(1.0, 0.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(i, this.minY, 0.0).texture(0.0, 0.0).color(0, 0, 0, 255).nextVertex();
                tesselator.end();
                bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX_COLOR);
                bufferBuilder.vertex(i, p + o, 0.0).texture(0.0, 1.0).color(128, 128, 128, 255).nextVertex();
                bufferBuilder.vertex(j, p + o, 0.0).texture(1.0, 1.0).color(128, 128, 128, 255).nextVertex();
                bufferBuilder.vertex(j, p, 0.0).texture(1.0, 0.0).color(128, 128, 128, 255).nextVertex();
                bufferBuilder.vertex(i, p, 0.0).texture(0.0, 0.0).color(128, 128, 128, 255).nextVertex();
                tesselator.end();
                bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX_COLOR);
                bufferBuilder.vertex(i, p + o - 1, 0.0).texture(0.0, 1.0).color(192, 192, 192, 255).nextVertex();
                bufferBuilder.vertex(j - 1, p + o - 1, 0.0).texture(1.0, 1.0).color(192, 192, 192, 255).nextVertex();
                bufferBuilder.vertex(j - 1, p, 0.0).texture(1.0, 0.0).color(192, 192, 192, 255).nextVertex();
                bufferBuilder.vertex(i, p, 0.0).texture(0.0, 0.0).color(192, 192, 192, 255).nextVertex();
                tesselator.end();
            }

            this.renderDecorations(mouseX, mouseY);
            GlStateManager.enableTexture();
            GlStateManager.shadeModel(GL11.GL_FLAT);
            GlStateManager.enableAlphaTest();
            GlStateManager.disableBlend();
        }
    }
}
