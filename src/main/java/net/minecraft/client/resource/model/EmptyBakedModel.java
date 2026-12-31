package net.minecraft.client.resource.model;

import java.util.List;
import net.minecraft.client.render.model.block.BakedModel;
import net.minecraft.client.render.model.block.BakedQuad;
import net.minecraft.client.render.texture.TextureAtlasSprite;
import net.minecraft.util.math.Direction;

public class EmptyBakedModel implements BakedModel {
    private ModelTransformations transformations;

    public EmptyBakedModel(ModelTransformations transformations) {
        this.transformations = transformations;
    }

    @Override
    public List<BakedQuad> getQuads(Direction face) {
        return null;
    }

    @Override
    public List<BakedQuad> getQuads() {
        return null;
    }

    @Override
    public boolean useAmbientOcclusion() {
        return false;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return true;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return null;
    }

    @Override
    public ModelTransformations getTransformations() {
        return this.transformations;
    }
}
