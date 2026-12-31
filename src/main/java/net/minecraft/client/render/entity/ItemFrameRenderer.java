package net.minecraft.client.render.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.block.BlockRenderDispatcher;
import net.minecraft.client.render.model.block.BakedModel;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.client.render.texture.CompassSprite;
import net.minecraft.client.render.texture.TextureAtlas;
import net.minecraft.client.render.texture.TextureAtlasSprite;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.client.resource.model.ModelIdentifier;
import net.minecraft.client.resource.model.ModelManager;
import net.minecraft.client.resource.model.ModelTransformations;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SkullItem;
import net.minecraft.resource.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.map.SavedMapData;
import org.lwjgl.opengl.GL11;

public class ItemFrameRenderer extends EntityRenderer<ItemFrameEntity> {
    private static final Identifier MAP_BACKGROUND_LOCATION = new Identifier("textures/map/map_background.png");
    private final Minecraft minecraft = Minecraft.getInstance();
    private final ModelIdentifier NORMAL_ITEM_FRAME_LOCATION = new ModelIdentifier("item_frame", "normal");
    private final ModelIdentifier MAP_ITEM_FRAME_LOCATION = new ModelIdentifier("item_frame", "map");
    private ItemRenderer itemRenderer;

    public ItemFrameRenderer(EntityRenderDispatcher dispatcher, ItemRenderer itemRenderer) {
        super(dispatcher);
        this.itemRenderer = itemRenderer;
    }

    public void render(ItemFrameEntity entity, double dx, double dy, double dz, float yaw, float tickDelta) {
        GlStateManager.pushMatrix();
        BlockPos blockPos = entity.getBlockPos();
        double d = blockPos.getX() - entity.x + dx;
        double e = blockPos.getY() - entity.y + dy;
        double f = blockPos.getZ() - entity.z + dz;
        GlStateManager.translated(d + 0.5, e + 0.5, f + 0.5);
        GlStateManager.rotatef(180.0F - entity.yaw, 0.0F, 1.0F, 0.0F);
        this.dispatcher.textureManager.bind(TextureAtlas.BLOCKS_LOCATION);
        BlockRenderDispatcher blockRenderDispatcher = this.minecraft.getBlockRenderDispatcher();
        ModelManager modelManager = blockRenderDispatcher.getModelShaper().getModelManager();
        BakedModel bakedModel;
        if (entity.getDisplayItem() != null && entity.getDisplayItem().getItem() == Items.FILLED_MAP) {
            bakedModel = modelManager.getModel(this.MAP_ITEM_FRAME_LOCATION);
        } else {
            bakedModel = modelManager.getModel(this.NORMAL_ITEM_FRAME_LOCATION);
        }

        GlStateManager.pushMatrix();
        GlStateManager.translatef(-0.5F, -0.5F, -0.5F);
        blockRenderDispatcher.getModelRenderer().render(bakedModel, 1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
        GlStateManager.translatef(0.0F, 0.0F, 0.4375F);
        this.renderDisplayItem(entity);
        GlStateManager.popMatrix();
        this.renderNameTag(entity, dx + entity.dir.getOffsetX() * 0.3F, dy - 0.25, dz + entity.dir.getOffsetZ() * 0.3F);
    }

    protected Identifier getTextureLocation(ItemFrameEntity entity) {
        return null;
    }

    private void renderDisplayItem(ItemFrameEntity itemFrame) {
        ItemStack itemStack = itemFrame.getDisplayItem();
        if (itemStack != null) {
            ItemEntity itemEntity = new ItemEntity(itemFrame.world, 0.0, 0.0, 0.0, itemStack);
            Item item = itemEntity.getItem().getItem();
            itemEntity.getItem().size = 1;
            itemEntity.bobOffset = 0.0F;
            GlStateManager.pushMatrix();
            GlStateManager.disableLighting();
            int i = itemFrame.rotation();
            if (item == Items.FILLED_MAP) {
                i = i % 4 * 2;
            }

            GlStateManager.rotatef(i * 360.0F / 8.0F, 0.0F, 0.0F, 1.0F);
            if (item == Items.FILLED_MAP) {
                this.dispatcher.textureManager.bind(MAP_BACKGROUND_LOCATION);
                GlStateManager.rotatef(180.0F, 0.0F, 0.0F, 1.0F);
                float f = 0.0078125F;
                GlStateManager.scalef(f, f, f);
                GlStateManager.translatef(-64.0F, -64.0F, 0.0F);
                SavedMapData savedMapData = Items.FILLED_MAP.getSavedMapData(itemEntity.getItem(), itemFrame.world);
                GlStateManager.translatef(0.0F, 0.0F, -1.0F);
                if (savedMapData != null) {
                    this.minecraft.gameRenderer.getMapRenderer().draw(savedMapData, true);
                }
            } else {
                TextureAtlasSprite textureAtlasSprite = null;
                if (item == Items.COMPASS) {
                    textureAtlasSprite = this.minecraft.getBlocksAtlas().getSprite(CompassSprite.name);
                    this.minecraft.getTextureManager().bind(TextureAtlas.BLOCKS_LOCATION);
                    if (textureAtlasSprite instanceof CompassSprite) {
                        CompassSprite compassSprite = (CompassSprite)textureAtlasSprite;
                        double d = compassSprite.angle;
                        double e = compassSprite.angleDelta;
                        compassSprite.angle = 0.0;
                        compassSprite.angleDelta = 0.0;
                        compassSprite.tick(
                            itemFrame.world, itemFrame.x, itemFrame.z, MathHelper.wrapDegrees(180 + itemFrame.dir.getIdHorizontal() * 90), false, true
                        );
                        compassSprite.angle = d;
                        compassSprite.angleDelta = e;
                    } else {
                        textureAtlasSprite = null;
                    }
                }

                GlStateManager.scalef(0.5F, 0.5F, 0.5F);
                if (!this.itemRenderer.isGui3d(itemEntity.getItem()) || item instanceof SkullItem) {
                    GlStateManager.rotatef(180.0F, 0.0F, 1.0F, 0.0F);
                }

                GlStateManager.pushLightingAttributes();
                Lighting.turnOn();
                this.itemRenderer.renderItemInHand(itemEntity.getItem(), ModelTransformations.Type.FIXED);
                Lighting.turnOff();
                GlStateManager.popAttributes();
                if (textureAtlasSprite != null && textureAtlasSprite.getFrameCount() > 0) {
                    textureAtlasSprite.tick();
                }
            }

            GlStateManager.enableLighting();
            GlStateManager.popMatrix();
        }
    }

    protected void renderNameTag(ItemFrameEntity entity, double dx, double dy, double dz) {
        if (Minecraft.isDisplayGui()
            && entity.getDisplayItem() != null
            && entity.getDisplayItem().hasCustomHoverName()
            && this.dispatcher.targetEntity == entity) {
            float f = 1.6F;
            float g = 0.016666668F * f;
            double d = entity.squaredDistanceTo(this.dispatcher.camera);
            float h = entity.isSneaking() ? 32.0F : 64.0F;
            if (d < h * h) {
                String string = entity.getDisplayItem().getHoverName();
                if (entity.isSneaking()) {
                    TextRenderer textRenderer = this.getTextRenderer();
                    GlStateManager.pushMatrix();
                    GlStateManager.translatef((float)dx + 0.0F, (float)dy + entity.height + 0.5F, (float)dz);
                    GL11.glNormal3f(0.0F, 1.0F, 0.0F);
                    GlStateManager.rotatef(-this.dispatcher.cameraYaw, 0.0F, 1.0F, 0.0F);
                    GlStateManager.rotatef(this.dispatcher.cameraPitch, 1.0F, 0.0F, 0.0F);
                    GlStateManager.scalef(-g, -g, g);
                    GlStateManager.disableLighting();
                    GlStateManager.translatef(0.0F, 0.25F / g, 0.0F);
                    GlStateManager.depthMask(false);
                    GlStateManager.enableBlend();
                    GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                    Tesselator tesselator = Tesselator.getInstance();
                    BufferBuilder bufferBuilder = tesselator.getBuffer();
                    int i = textRenderer.getWidth(string) / 2;
                    GlStateManager.disableTexture();
                    bufferBuilder.begin(7, DefaultVertexFormat.POSITION_COLOR);
                    bufferBuilder.vertex(-i - 1, -1.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).nextVertex();
                    bufferBuilder.vertex(-i - 1, 8.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).nextVertex();
                    bufferBuilder.vertex(i + 1, 8.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).nextVertex();
                    bufferBuilder.vertex(i + 1, -1.0, 0.0).color(0.0F, 0.0F, 0.0F, 0.25F).nextVertex();
                    tesselator.end();
                    GlStateManager.enableTexture();
                    GlStateManager.depthMask(true);
                    textRenderer.draw(string, -textRenderer.getWidth(string) / 2, 0, 553648127);
                    GlStateManager.enableLighting();
                    GlStateManager.disableBlend();
                    GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
                    GlStateManager.popMatrix();
                } else {
                    this.renderNameTag(entity, string, dx, dy, dz, 64);
                }
            }
        }
    }
}
