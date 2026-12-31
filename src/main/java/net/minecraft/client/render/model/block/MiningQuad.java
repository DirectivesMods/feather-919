package net.minecraft.client.render.model.block;

import java.util.Arrays;
import net.minecraft.client.render.texture.TextureAtlasSprite;

public class MiningQuad extends BakedQuad {
    private final TextureAtlasSprite miningSprite;

    public MiningQuad(BakedQuad delegate, TextureAtlasSprite miningSprite) {
        super(Arrays.copyOf(delegate.getVertices(), delegate.getVertices().length), delegate.tintIndex, FaceBakery.getFacing(delegate.getVertices()));
        this.miningSprite = miningSprite;
        this.calculateTextureCoords();
    }

    private void calculateTextureCoords() {
        for (int i = 0; i < 4; i++) {
            this.calculateTextureCoords(i);
        }
    }

    private void calculateTextureCoords(int vertex) {
        int i = 7 * vertex;
        float f = Float.intBitsToFloat(this.vertices[i]);
        float g = Float.intBitsToFloat(this.vertices[i + 1]);
        float h = Float.intBitsToFloat(this.vertices[i + 2]);
        float j = 0.0F;
        float k = 0.0F;
        switch (this.face) {
            case DOWN:
                j = f * 16.0F;
                k = (1.0F - h) * 16.0F;
                break;
            case UP:
                j = f * 16.0F;
                k = h * 16.0F;
                break;
            case NORTH:
                j = (1.0F - f) * 16.0F;
                k = (1.0F - g) * 16.0F;
                break;
            case SOUTH:
                j = f * 16.0F;
                k = (1.0F - g) * 16.0F;
                break;
            case WEST:
                j = h * 16.0F;
                k = (1.0F - g) * 16.0F;
                break;
            case EAST:
                j = (1.0F - h) * 16.0F;
                k = (1.0F - g) * 16.0F;
        }

        this.vertices[i + 4] = Float.floatToRawIntBits(this.miningSprite.getU(j));
        this.vertices[i + 4 + 1] = Float.floatToRawIntBits(this.miningSprite.getV(k));
    }
}
