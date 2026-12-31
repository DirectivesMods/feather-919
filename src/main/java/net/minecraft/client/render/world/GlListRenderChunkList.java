package net.minecraft.client.render.world;

import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.client.render.platform.GlStateManager;
import org.lwjgl.opengl.GL11;

public class GlListRenderChunkList extends RenderChunkList {
    @Override
    public void render(BlockLayer layer) {
        if (this.ready) {
            for (RenderChunk renderChunk : this.chunks) {
                GlListRenderChunk glListRenderChunk = (GlListRenderChunk)renderChunk;
                GlStateManager.pushMatrix();
                this.glTranslatefOrigin(renderChunk);
                GL11.glCallList(glListRenderChunk.getGlList(layer, glListRenderChunk.getCompiledChunk()));
                GlStateManager.popMatrix();
            }

            GlStateManager.clearColor();
            this.chunks.clear();
        }
    }
}
