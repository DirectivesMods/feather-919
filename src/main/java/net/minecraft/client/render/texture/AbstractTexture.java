package net.minecraft.client.render.texture;

import org.lwjgl.opengl.GL11;

public abstract class AbstractTexture implements Texture {
    protected int glId = -1;
    protected boolean blur;
    protected boolean mipmap;
    protected boolean prevBlur;
    protected boolean prevMipmap;

    public void setFilter(boolean blur, boolean mipmap) {
        this.blur = blur;
        this.mipmap = mipmap;
        int i = -1;
        int j = -1;
        if (blur) {
            i = mipmap ? 9987 : 9729;
            j = 9729;
        } else {
            i = mipmap ? GL11.GL_NEAREST_MIPMAP_LINEAR : GL11.GL_NEAREST;
            j = GL11.GL_NEAREST;
        }

        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, i);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, j);
    }

    @Override
    public void pushFilter(boolean blur, boolean mipmap) {
        this.prevBlur = this.blur;
        this.prevMipmap = this.mipmap;
        this.setFilter(blur, mipmap);
    }

    @Override
    public void popFilter() {
        this.setFilter(this.prevBlur, this.prevMipmap);
    }

    @Override
    public int getGlId() {
        if (this.glId == -1) {
            this.glId = TextureUtil.genTextures();
        }

        return this.glId;
    }

    public void clearGlId() {
        if (this.glId != -1) {
            TextureUtil.deleteTextures(this.glId);
            this.glId = -1;
        }
    }
}
