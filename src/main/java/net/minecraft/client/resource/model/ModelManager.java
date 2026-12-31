package net.minecraft.client.resource.model;

import net.minecraft.client.render.model.block.BakedModel;
import net.minecraft.client.render.model.block.ModelBakery;
import net.minecraft.client.render.texture.TextureAtlas;
import net.minecraft.client.resource.manager.ResourceManager;
import net.minecraft.client.resource.manager.ResourceReloadListener;
import net.minecraft.util.registry.Registry;

public class ModelManager implements ResourceReloadListener {
    private Registry<ModelIdentifier, BakedModel> registry;
    private final TextureAtlas blocksAtlas;
    private final BlockModelShaper modelShaper;
    private BakedModel missing;

    public ModelManager(TextureAtlas blocksAtlas) {
        this.blocksAtlas = blocksAtlas;
        this.modelShaper = new BlockModelShaper(this);
    }

    @Override
    public void reload(ResourceManager resourceManager) {
        ModelBakery modelBakery = new ModelBakery(resourceManager, this.blocksAtlas, this.modelShaper);
        this.registry = modelBakery.bakeModels();
        this.missing = this.registry.get(ModelBakery.MISSING);
        this.modelShaper.rebuildCache();
    }

    public BakedModel getModel(ModelIdentifier location) {
        if (location == null) {
            return this.missing;
        }

        BakedModel bakedModel = this.registry.get(location);
        return bakedModel == null ? this.missing : bakedModel;
    }

    public BakedModel getMissingModel() {
        return this.missing;
    }

    public TextureAtlas getBlocksAtlas() {
        return this.blocksAtlas;
    }

    public BlockModelShaper getModelShaper() {
        return this.modelShaper;
    }
}
