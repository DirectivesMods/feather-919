package net.minecraft.client.render.world;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.EnderChestBlock;
import net.minecraft.block.SignBlock;
import net.minecraft.block.SkullBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.particle.Particle;
import net.minecraft.client.render.Culler;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.FrustumCuller;
import net.minecraft.client.render.FrustumData;
import net.minecraft.client.render.FrustumMatrix;
import net.minecraft.client.render.PostChain;
import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.client.render.block.BlockRenderDispatcher;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.math.Vector3d;
import net.minecraft.client.render.pipeline.RenderTarget;
import net.minecraft.client.render.platform.GLX;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.client.render.platform.MemoryTracker;
import net.minecraft.client.render.shaders.ProgramManager;
import net.minecraft.client.render.texture.TextureAtlas;
import net.minecraft.client.render.texture.TextureAtlasSprite;
import net.minecraft.client.render.texture.TextureManager;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.client.render.vertex.VertexBuffer;
import net.minecraft.client.render.vertex.VertexFormat;
import net.minecraft.client.render.vertex.VertexFormatElement;
import net.minecraft.client.resource.manager.ResourceManager;
import net.minecraft.client.resource.manager.ResourceReloadListener;
import net.minecraft.client.sound.instance.SimpleSoundInstance;
import net.minecraft.client.sound.instance.SoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.particle.ParticleType;
import net.minecraft.entity.projectile.WitherSkullEntity;
import net.minecraft.item.DyeItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.MusicDiscItem;
import net.minecraft.resource.Identifier;
import net.minecraft.util.TypeInstanceMultiMap;
import net.minecraft.util.crash.CrashException;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.crash.CrashReportCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.HitResult;
import net.minecraft.world.WorldEventListener;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.chunk.WorldChunk;
import net.ornithemc.feather.constants.Dimensions;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Vector3f;
import org.lwjgl.util.vector.Vector4f;

public class WorldRenderer implements WorldEventListener, ResourceReloadListener {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Identifier MOON_PHASES_LOCATION = new Identifier("textures/environment/moon_phases.png");
    private static final Identifier SUN_LOCATION = new Identifier("textures/environment/sun.png");
    private static final Identifier CLOUDS_LOCATION = new Identifier("textures/environment/clouds.png");
    private static final Identifier END_SKY_LOCATION = new Identifier("textures/environment/end_sky.png");
    private static final Identifier WORLD_BORDER_LOCATION = new Identifier("textures/misc/forcefield.png");
    private final Minecraft minecraft;
    private final TextureManager textureManager;
    private final EntityRenderDispatcher entityRenderDispatcher;
    private ClientWorld world;
    private Set<RenderChunk> dirtyChunks = Sets.newLinkedHashSet();
    private List<WorldRenderer.RenderChunkInfo> compiledChunks = Lists.newArrayListWithCapacity(69696);
    private final Set<BlockEntity> globalBlockEntities = Sets.newHashSet();
    private RenderChunkStorage chunkStorage;
    private int starsGlList = -1;
    private int lightSkyGlList = -1;
    private int darkSkyGlList = -1;
    private VertexFormat skyVertexFormat;
    private VertexBuffer starsBuffer;
    private VertexBuffer lightSkyBuffer;
    private VertexBuffer darkSkyBuffer;
    private int ticks;
    private final Map<Integer, BlockMiningProgress> miningProgress = Maps.newHashMap();
    private final Map<BlockPos, SoundInstance> playingSongs = Maps.newHashMap();
    private final TextureAtlasSprite[] miningProgressSprites = new TextureAtlasSprite[10];
    private RenderTarget entityOutlineRenderTarget;
    private PostChain entityOutline;
    private double prevCameraX = Double.MIN_VALUE;
    private double prevCameraY = Double.MIN_VALUE;
    private double prevCameraZ = Double.MIN_VALUE;
    private int prevCameraChunkX = Integer.MIN_VALUE;
    private int prevCameraChunkY = Integer.MIN_VALUE;
    private int prevCameraChunkZ = Integer.MIN_VALUE;
    private double cameraX = Double.MIN_VALUE;
    private double cameraY = Double.MIN_VALUE;
    private double cameraZ = Double.MIN_VALUE;
    private double cameraPitch = Double.MIN_VALUE;
    private double cameraYaw = Double.MIN_VALUE;
    private final ChunkRenderDispatcher chunkRenderDispatcher = new ChunkRenderDispatcher();
    private RenderChunkList chunkList;
    private int lastViewDistance = -1;
    private int entityRenderCooldown = 2;
    private int entityCount;
    private int renderedEntityCount;
    private int culledEntityCount;
    private boolean captureFrustum = false;
    private FrustumData capturedFrustum;
    private final Vector4f[] frustumPoints = new Vector4f[8];
    private final Vector3d frustumPos = new Vector3d();
    private boolean useVbo = false;
    RenderChunkFactory chunkFactory;
    private double lastCameraX;
    private double lastCameraY;
    private double lastCameraZ;
    private boolean viewChanged = true;

    public WorldRenderer(Minecraft minecraft) {
        this.minecraft = minecraft;
        this.entityRenderDispatcher = minecraft.getEntityRenderDispatcher();
        this.textureManager = minecraft.getTextureManager();
        this.textureManager.bind(WORLD_BORDER_LOCATION);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GlStateManager.bindTexture(0);
        this.reloadMiningProgressTextures();
        this.useVbo = GLX.useVbo();
        if (this.useVbo) {
            this.chunkList = new VboRenderChunkList();
            this.chunkFactory = new VboRenderChunkFactory();
        } else {
            this.chunkList = new GlListRenderChunkList();
            this.chunkFactory = new GlListRenderChunkFactory();
        }

        this.skyVertexFormat = new VertexFormat();
        this.skyVertexFormat.addElement(new VertexFormatElement(0, VertexFormatElement.Type.FLOAT, VertexFormatElement.Usage.POSITION, 3));
        this.renderStars();
        this.renderLightSky();
        this.renderDarkSky();
    }

    @Override
    public void reload(ResourceManager resourceManager) {
        this.reloadMiningProgressTextures();
    }

    private void reloadMiningProgressTextures() {
        TextureAtlas textureAtlas = this.minecraft.getBlocksAtlas();

        for (int i = 0; i < this.miningProgressSprites.length; i++) {
            this.miningProgressSprites[i] = textureAtlas.getSprite("minecraft:blocks/destroy_stage_" + i);
        }
    }

    public void loadEntityOutline() {
        if (GLX.usePostProcess) {
            if (ProgramManager.getInstance() == null) {
                ProgramManager.createInstance();
            }

            Identifier identifier = new Identifier("shaders/post/entity_outline.json");

            try {
                this.entityOutline = new PostChain(
                    this.minecraft.getTextureManager(), this.minecraft.getResourceManager(), this.minecraft.getRenderTarget(), identifier
                );
                this.entityOutline.resize(this.minecraft.width, this.minecraft.height);
                this.entityOutlineRenderTarget = this.entityOutline.getTempTarget("final");
            } catch (IOException iOException) {
                LOGGER.warn("Failed to load shader: " + identifier, iOException);
                this.entityOutline = null;
                this.entityOutlineRenderTarget = null;
            } catch (JsonSyntaxException jsonSyntaxException) {
                LOGGER.warn("Failed to load shader: " + identifier, jsonSyntaxException);
                this.entityOutline = null;
                this.entityOutlineRenderTarget = null;
            }
        } else {
            this.entityOutline = null;
            this.entityOutlineRenderTarget = null;
        }
    }

    public void renderEntityOutlines() {
        if (this.shouldRenderEntityOutlines()) {
            GlStateManager.enableBlend();
            GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            this.entityOutlineRenderTarget.draw(this.minecraft.width, this.minecraft.height, false);
            GlStateManager.disableBlend();
        }
    }

    protected boolean shouldRenderEntityOutlines() {
        return this.entityOutlineRenderTarget != null
            && this.entityOutline != null
            && this.minecraft.player != null
            && this.minecraft.player.isSpectator()
            && this.minecraft.options.spectatorOutlinesKey.isPressed();
    }

    private void renderDarkSky() {
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        if (this.darkSkyBuffer != null) {
            this.darkSkyBuffer.delete();
        }

        if (this.darkSkyGlList >= 0) {
            MemoryTracker.releaseList(this.darkSkyGlList);
            this.darkSkyGlList = -1;
        }

        if (this.useVbo) {
            this.darkSkyBuffer = new VertexBuffer(this.skyVertexFormat);
            this.renderSkyHemisphere(bufferBuilder, -16.0F, true);
            bufferBuilder.end();
            bufferBuilder.clear();
            this.darkSkyBuffer.upload(bufferBuilder.getBuffer());
        } else {
            this.darkSkyGlList = MemoryTracker.getLists(1);
            GL11.glNewList(this.darkSkyGlList, GL11.GL_COMPILE);
            this.renderSkyHemisphere(bufferBuilder, -16.0F, true);
            tesselator.end();
            GL11.glEndList();
        }
    }

    private void renderLightSky() {
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        if (this.lightSkyBuffer != null) {
            this.lightSkyBuffer.delete();
        }

        if (this.lightSkyGlList >= 0) {
            MemoryTracker.releaseList(this.lightSkyGlList);
            this.lightSkyGlList = -1;
        }

        if (this.useVbo) {
            this.lightSkyBuffer = new VertexBuffer(this.skyVertexFormat);
            this.renderSkyHemisphere(bufferBuilder, 16.0F, false);
            bufferBuilder.end();
            bufferBuilder.clear();
            this.lightSkyBuffer.upload(bufferBuilder.getBuffer());
        } else {
            this.lightSkyGlList = MemoryTracker.getLists(1);
            GL11.glNewList(this.lightSkyGlList, GL11.GL_COMPILE);
            this.renderSkyHemisphere(bufferBuilder, 16.0F, false);
            tesselator.end();
            GL11.glEndList();
        }
    }

    private void renderSkyHemisphere(BufferBuilder bufferBuilder, float y, boolean dark) {
        int i = 64;
        int j = 6;
        bufferBuilder.begin(7, DefaultVertexFormat.POSITION);

        for (int k = -384; k <= 384; k += 64) {
            for (int l = -384; l <= 384; l += 64) {
                float f = k;
                float g = k + 64;
                if (dark) {
                    g = k;
                    f = k + 64;
                }

                bufferBuilder.vertex(f, y, l).nextVertex();
                bufferBuilder.vertex(g, y, l).nextVertex();
                bufferBuilder.vertex(g, y, l + 64).nextVertex();
                bufferBuilder.vertex(f, y, l + 64).nextVertex();
            }
        }
    }

    private void renderStars() {
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        if (this.starsBuffer != null) {
            this.starsBuffer.delete();
        }

        if (this.starsGlList >= 0) {
            MemoryTracker.releaseList(this.starsGlList);
            this.starsGlList = -1;
        }

        if (this.useVbo) {
            this.starsBuffer = new VertexBuffer(this.skyVertexFormat);
            this.renderStars(bufferBuilder);
            bufferBuilder.end();
            bufferBuilder.clear();
            this.starsBuffer.upload(bufferBuilder.getBuffer());
        } else {
            this.starsGlList = MemoryTracker.getLists(1);
            GlStateManager.pushMatrix();
            GL11.glNewList(this.starsGlList, GL11.GL_COMPILE);
            this.renderStars(bufferBuilder);
            tesselator.end();
            GL11.glEndList();
            GlStateManager.popMatrix();
        }
    }

    private void renderStars(BufferBuilder bufferBuilder) {
        Random random = new Random(10842L);
        bufferBuilder.begin(7, DefaultVertexFormat.POSITION);

        for (int i = 0; i < 1500; i++) {
            double d = random.nextFloat() * 2.0F - 1.0F;
            double e = random.nextFloat() * 2.0F - 1.0F;
            double f = random.nextFloat() * 2.0F - 1.0F;
            double g = 0.15F + random.nextFloat() * 0.1F;
            double h = d * d + e * e + f * f;
            if (h < 1.0 && h > 0.01) {
                h = 1.0 / Math.sqrt(h);
                d *= h;
                e *= h;
                f *= h;
                double j = d * 100.0;
                double k = e * 100.0;
                double l = f * 100.0;
                double m = Math.atan2(d, f);
                double n = Math.sin(m);
                double o = Math.cos(m);
                double p = Math.atan2(Math.sqrt(d * d + f * f), e);
                double q = Math.sin(p);
                double r = Math.cos(p);
                double s = random.nextDouble() * Math.PI * 2.0;
                double t = Math.sin(s);
                double u = Math.cos(s);

                for (int v = 0; v < 4; v++) {
                    double w = 0.0;
                    double x = ((v & 2) - 1) * g;
                    double y = ((v + 1 & 2) - 1) * g;
                    double z = 0.0;
                    double aa = x * u - y * t;
                    double ab = y * u + x * t;
                    double ac = ab;
                    double ad = aa * q + 0.0 * r;
                    double ae = 0.0 * q - aa * r;
                    double af = ae * n - ac * o;
                    double ag = ad;
                    double ah = ac * n + ae * o;
                    bufferBuilder.vertex(j + af, k + ag, l + ah).nextVertex();
                }
            }
        }
    }

    public void setWorld(ClientWorld world) {
        if (this.world != null) {
            this.world.removeEventListener(this);
        }

        this.prevCameraX = Double.MIN_VALUE;
        this.prevCameraY = Double.MIN_VALUE;
        this.prevCameraZ = Double.MIN_VALUE;
        this.prevCameraChunkX = Integer.MIN_VALUE;
        this.prevCameraChunkY = Integer.MIN_VALUE;
        this.prevCameraChunkZ = Integer.MIN_VALUE;
        this.entityRenderDispatcher.setWorld(world);
        this.world = world;
        if (world != null) {
            world.addEventListener(this);
            this.reload();
        }
    }

    public void reload() {
        if (this.world != null) {
            this.viewChanged = true;
            Blocks.LEAVES.setCulling(this.minecraft.options.fancyGraphics);
            Blocks.LEAVES2.setCulling(this.minecraft.options.fancyGraphics);
            this.lastViewDistance = this.minecraft.options.viewDistance;
            boolean bl = this.useVbo;
            this.useVbo = GLX.useVbo();
            if (bl && !this.useVbo) {
                this.chunkList = new GlListRenderChunkList();
                this.chunkFactory = new GlListRenderChunkFactory();
            } else if (!bl && this.useVbo) {
                this.chunkList = new VboRenderChunkList();
                this.chunkFactory = new VboRenderChunkFactory();
            }

            if (bl != this.useVbo) {
                this.renderStars();
                this.renderLightSky();
                this.renderDarkSky();
            }

            if (this.chunkStorage != null) {
                this.chunkStorage.releaseBuffers();
            }

            this.resetDirtyChunks();
            synchronized (this.globalBlockEntities) {
                this.globalBlockEntities.clear();
            }

            this.chunkStorage = new RenderChunkStorage(this.world, this.minecraft.options.viewDistance, this, this.chunkFactory);
            if (this.world != null) {
                Entity entity = this.minecraft.getCamera();
                if (entity != null) {
                    this.chunkStorage.updateCameraPos(entity.x, entity.z);
                }
            }

            this.entityRenderCooldown = 2;
        }
    }

    protected void resetDirtyChunks() {
        this.dirtyChunks.clear();
        this.chunkRenderDispatcher.runTasks();
    }

    public void onResolutionChanged(int width, int height) {
        if (GLX.usePostProcess) {
            if (this.entityOutline != null) {
                this.entityOutline.resize(width, height);
            }
        }
    }

    public void renderEntities(Entity camera, Culler culler, float tickDelta) {
        if (this.entityRenderCooldown > 0) {
            this.entityRenderCooldown--;
        } else {
            double d = camera.lastX + (camera.x - camera.lastX) * tickDelta;
            double e = camera.lastY + (camera.y - camera.lastY) * tickDelta;
            double f = camera.lastZ + (camera.z - camera.lastZ) * tickDelta;
            this.world.profiler.push("prepare");
            BlockEntityRenderDispatcher.INSTANCE
                .prepare(this.world, this.minecraft.getTextureManager(), this.minecraft.textRenderer, this.minecraft.getCamera(), tickDelta);
            this.entityRenderDispatcher
                .prepare(this.world, this.minecraft.textRenderer, this.minecraft.getCamera(), this.minecraft.targetEntity, this.minecraft.options, tickDelta);
            this.entityCount = 0;
            this.renderedEntityCount = 0;
            this.culledEntityCount = 0;
            Entity entity = this.minecraft.getCamera();
            double g = entity.prevX + (entity.x - entity.prevX) * tickDelta;
            double h = entity.prevY + (entity.y - entity.prevY) * tickDelta;
            double i = entity.prevZ + (entity.z - entity.prevZ) * tickDelta;
            BlockEntityRenderDispatcher.offsetX = g;
            BlockEntityRenderDispatcher.offsetY = h;
            BlockEntityRenderDispatcher.offsetZ = i;
            this.entityRenderDispatcher.setCameraPos(g, h, i);
            this.minecraft.gameRenderer.enableLightMap();
            this.world.profiler.swap("global");
            List<Entity> list = this.world.getEntities();
            this.entityCount = list.size();

            for (int j = 0; j < this.world.globalEntities.size(); j++) {
                Entity entity2 = this.world.globalEntities.get(j);
                this.renderedEntityCount++;
                if (entity2.shouldRender(d, e, f)) {
                    this.entityRenderDispatcher.render(entity2, tickDelta);
                }
            }

            if (this.shouldRenderEntityOutlines()) {
                GlStateManager.depthFunc(GL11.GL_ALWAYS);
                GlStateManager.disableFog();
                this.entityOutlineRenderTarget.clear();
                this.entityOutlineRenderTarget.bindWrite(false);
                this.world.profiler.swap("entityOutlines");
                Lighting.turnOff();
                this.entityRenderDispatcher.setSolidRender(true);

                for (int k = 0; k < list.size(); k++) {
                    Entity entity3 = list.get(k);
                    boolean bl = this.minecraft.getCamera() instanceof LivingEntity && ((LivingEntity)this.minecraft.getCamera()).isSleeping();
                    boolean bl2 = entity3.shouldRender(d, e, f)
                        && (entity3.ignoreCameraFrustum || culler.isVisible(entity3.getShape()) || entity3.rider == this.minecraft.player)
                        && entity3 instanceof PlayerEntity;
                    if ((entity3 != this.minecraft.getCamera() || this.minecraft.options.perspective != 0 || bl) && bl2) {
                        this.entityRenderDispatcher.render(entity3, tickDelta);
                    }
                }

                this.entityRenderDispatcher.setSolidRender(false);
                Lighting.turnOn();
                GlStateManager.depthMask(false);
                this.entityOutline.process(tickDelta);
                GlStateManager.enableLighting();
                GlStateManager.depthMask(true);
                this.minecraft.getRenderTarget().bindWrite(false);
                GlStateManager.enableFog();
                GlStateManager.enableBlend();
                GlStateManager.enableColorMaterial();
                GlStateManager.depthFunc(GL11.GL_LEQUAL);
                GlStateManager.enableDepthTest();
                GlStateManager.enableAlphaTest();
            }

            this.world.profiler.swap("entities");

            for (WorldRenderer.RenderChunkInfo renderChunkInfo : this.compiledChunks) {
                WorldChunk worldChunk = this.world.getChunk(renderChunkInfo.chunk.getOrigin());
                TypeInstanceMultiMap<Entity> typeInstanceMultiMap = worldChunk.getEntities()[renderChunkInfo.chunk.getOrigin().getY() / 16];
                if (!typeInstanceMultiMap.isEmpty()) {
                    for (Entity entity4 : typeInstanceMultiMap) {
                        boolean bl3 = this.entityRenderDispatcher.shouldRender(entity4, culler, d, e, f) || entity4.rider == this.minecraft.player;
                        if (bl3) {
                            boolean bl4 = this.minecraft.getCamera() instanceof LivingEntity ? ((LivingEntity)this.minecraft.getCamera()).isSleeping() : false;
                            if (entity4 == this.minecraft.getCamera() && this.minecraft.options.perspective == 0 && !bl4
                                || entity4.y >= 0.0 && entity4.y < 256.0 && !this.world.isChunkLoaded(new BlockPos(entity4))) {
                                continue;
                            }

                            this.renderedEntityCount++;
                            this.entityRenderDispatcher.render(entity4, tickDelta);
                        }

                        if (!bl3 && entity4 instanceof WitherSkullEntity) {
                            this.minecraft.getEntityRenderDispatcher().renderNameTag(entity4, tickDelta);
                        }
                    }
                }
            }

            this.world.profiler.swap("blockentities");
            Lighting.turnOn();

            for (WorldRenderer.RenderChunkInfo renderChunkInfo2 : this.compiledChunks) {
                List<BlockEntity> list2 = renderChunkInfo2.chunk.getCompiledChunk().getRenderableBlockEntities();
                if (!list2.isEmpty()) {
                    for (BlockEntity blockEntity : list2) {
                        BlockEntityRenderDispatcher.INSTANCE.render(blockEntity, tickDelta, -1);
                    }
                }
            }

            synchronized (this.globalBlockEntities) {
                for (BlockEntity blockEntity2 : this.globalBlockEntities) {
                    BlockEntityRenderDispatcher.INSTANCE.render(blockEntity2, tickDelta, -1);
                }
            }

            this.setupMiningProgressState();

            for (BlockMiningProgress blockMiningProgress : this.miningProgress.values()) {
                BlockPos blockPos = blockMiningProgress.getPos();
                BlockEntity blockEntity3 = this.world.getBlockEntity(blockPos);
                if (blockEntity3 instanceof ChestBlockEntity) {
                    ChestBlockEntity chestBlockEntity = (ChestBlockEntity)blockEntity3;
                    if (chestBlockEntity.westNeighbor != null) {
                        blockPos = blockPos.offset(Direction.WEST);
                        blockEntity3 = this.world.getBlockEntity(blockPos);
                    } else if (chestBlockEntity.northNeighbor != null) {
                        blockPos = blockPos.offset(Direction.NORTH);
                        blockEntity3 = this.world.getBlockEntity(blockPos);
                    }
                }

                Block block = this.world.getBlockState(blockPos).getBlock();
                if (blockEntity3 != null
                    && (block instanceof ChestBlock || block instanceof EnderChestBlock || block instanceof SignBlock || block instanceof SkullBlock)) {
                    BlockEntityRenderDispatcher.INSTANCE.render(blockEntity3, tickDelta, blockMiningProgress.getProgress());
                }
            }

            this.restoreMiningProgressState();
            this.minecraft.gameRenderer.disableLightMap();
            this.minecraft.profiler.pop();
        }
    }

    public String getChunkDebugInfo() {
        int i = this.chunkStorage.chunks.length;
        int j = 0;

        for (WorldRenderer.RenderChunkInfo renderChunkInfo : this.compiledChunks) {
            CompiledChunk compiledChunk = renderChunkInfo.chunk.compiled;
            if (compiledChunk != CompiledChunk.UNCOMPILED && !compiledChunk.isEmpty()) {
                j++;
            }
        }

        return String.format(
            "C: %d/%d %sD: %d, %s", j, i, this.minecraft.smartCull ? "(s) " : "", this.lastViewDistance, this.chunkRenderDispatcher.getChunkDebugInfo()
        );
    }

    public String getEntityDebugInfo() {
        return "E: "
            + this.renderedEntityCount
            + "/"
            + this.entityCount
            + ", B: "
            + this.culledEntityCount
            + ", I: "
            + (this.entityCount - this.culledEntityCount - this.renderedEntityCount);
    }

    public void setupRender(Entity camera, double tickDelta, Culler culler, int frame, boolean loadChunks) {
        if (this.minecraft.options.viewDistance != this.lastViewDistance) {
            this.reload();
        }

        this.world.profiler.push("camera");
        double d = camera.x - this.prevCameraX;
        double e = camera.y - this.prevCameraY;
        double f = camera.z - this.prevCameraZ;
        if (this.prevCameraChunkX != camera.chunkX
            || this.prevCameraChunkY != camera.chunkY
            || this.prevCameraChunkZ != camera.chunkZ
            || d * d + e * e + f * f > 16.0) {
            this.prevCameraX = camera.x;
            this.prevCameraY = camera.y;
            this.prevCameraZ = camera.z;
            this.prevCameraChunkX = camera.chunkX;
            this.prevCameraChunkY = camera.chunkY;
            this.prevCameraChunkZ = camera.chunkZ;
            this.chunkStorage.updateCameraPos(camera.x, camera.z);
        }

        this.world.profiler.swap("renderlistcamera");
        double g = camera.prevX + (camera.x - camera.prevX) * tickDelta;
        double h = camera.prevY + (camera.y - camera.prevY) * tickDelta;
        double i = camera.prevZ + (camera.z - camera.prevZ) * tickDelta;
        this.chunkList.setCameraPos(g, h, i);
        this.world.profiler.swap("cull");
        if (this.capturedFrustum != null) {
            FrustumCuller frustumCuller = new FrustumCuller(this.capturedFrustum);
            frustumCuller.prepare(this.frustumPos.x, this.frustumPos.y, this.frustumPos.z);
            culler = frustumCuller;
        }

        this.minecraft.profiler.swap("culling");
        BlockPos blockPos = new BlockPos(g, h + camera.getEyeHeight(), i);
        RenderChunk renderChunk = this.chunkStorage.getChunk(blockPos);
        BlockPos blockPos2 = new BlockPos(MathHelper.floor(g / 16.0) * 16, MathHelper.floor(h / 16.0) * 16, MathHelper.floor(i / 16.0) * 16);
        this.viewChanged = this.viewChanged
            || !this.dirtyChunks.isEmpty()
            || camera.x != this.cameraX
            || camera.y != this.cameraY
            || camera.z != this.cameraZ
            || camera.pitch != this.cameraPitch
            || camera.yaw != this.cameraYaw;
        this.cameraX = camera.x;
        this.cameraY = camera.y;
        this.cameraZ = camera.z;
        this.cameraPitch = camera.pitch;
        this.cameraYaw = camera.yaw;
        boolean bl = this.capturedFrustum != null;
        if (!bl && this.viewChanged) {
            this.viewChanged = false;
            this.compiledChunks = Lists.newArrayList();
            Queue<WorldRenderer.RenderChunkInfo> queue = Lists.newLinkedList();
            boolean bl2 = this.minecraft.smartCull;
            if (renderChunk != null) {
                boolean bl3 = false;
                WorldRenderer.RenderChunkInfo renderChunkInfo = new WorldRenderer.RenderChunkInfo(renderChunk, null, 0);
                Set<Direction> set = this.getOpenChunkFaces(blockPos);
                if (set.size() == 1) {
                    Vector3f vector3f = this.getLookVector(camera, tickDelta);
                    Direction direction = Direction.getNearest(vector3f.x, vector3f.y, vector3f.z).getOpposite();
                    set.remove(direction);
                }

                if (set.isEmpty()) {
                    bl3 = true;
                }

                if (bl3 && !loadChunks) {
                    this.compiledChunks.add(renderChunkInfo);
                } else {
                    if (loadChunks && this.world.getBlockState(blockPos).getBlock().isSolidRender()) {
                        bl2 = false;
                    }

                    renderChunk.setFrame(frame);
                    queue.add(renderChunkInfo);
                }
            } else {
                int j = blockPos.getY() > 0 ? 248 : 8;

                for (int k = -this.lastViewDistance; k <= this.lastViewDistance; k++) {
                    for (int l = -this.lastViewDistance; l <= this.lastViewDistance; l++) {
                        RenderChunk renderChunk2 = this.chunkStorage.getChunk(new BlockPos((k << 4) + 8, j, (l << 4) + 8));
                        if (renderChunk2 != null && culler.isVisible(renderChunk2.bounds)) {
                            renderChunk2.setFrame(frame);
                            queue.add(new WorldRenderer.RenderChunkInfo(renderChunk2, null, 0));
                        }
                    }
                }
            }

            while (!queue.isEmpty()) {
                WorldRenderer.RenderChunkInfo renderChunkInfo2 = queue.poll();
                RenderChunk renderChunk3 = renderChunkInfo2.chunk;
                Direction direction2 = renderChunkInfo2.sourceDir;
                BlockPos blockPos3 = renderChunk3.getOrigin();
                this.compiledChunks.add(renderChunkInfo2);

                for (Direction direction3 : Direction.values()) {
                    RenderChunk renderChunk4 = this.getNeighborChunk(blockPos2, renderChunk3, direction3);
                    if ((!bl2 || !renderChunkInfo2.culling.contains(direction3.getOpposite()))
                        && (!bl2 || direction2 == null || renderChunk3.getCompiledChunk().isVisible(direction2.getOpposite(), direction3))
                        && renderChunk4 != null
                        && renderChunk4.setFrame(frame)
                        && culler.isVisible(renderChunk4.bounds)) {
                        WorldRenderer.RenderChunkInfo renderChunkInfo3 = new WorldRenderer.RenderChunkInfo(renderChunk4, direction3, renderChunkInfo2.step + 1);
                        renderChunkInfo3.culling.addAll(renderChunkInfo2.culling);
                        renderChunkInfo3.culling.add(direction3);
                        queue.add(renderChunkInfo3);
                    }
                }
            }
        }

        if (this.captureFrustum) {
            this.captureFrustum(g, h, i);
            this.captureFrustum = false;
        }

        this.chunkRenderDispatcher.clear();
        Set<RenderChunk> set2 = this.dirtyChunks;
        this.dirtyChunks = Sets.newLinkedHashSet();

        for (WorldRenderer.RenderChunkInfo renderChunkInfo4 : this.compiledChunks) {
            RenderChunk renderChunk5 = renderChunkInfo4.chunk;
            if (renderChunk5.isDirty() || set2.contains(renderChunk5)) {
                this.viewChanged = true;
                if (this.isNear(blockPos2, renderChunkInfo4.chunk)) {
                    this.minecraft.profiler.push("build near");
                    this.chunkRenderDispatcher.rebuildSync(renderChunk5);
                    renderChunk5.setDirty(false);
                    this.minecraft.profiler.pop();
                } else {
                    this.dirtyChunks.add(renderChunk5);
                }
            }
        }

        this.dirtyChunks.addAll(set2);
        this.minecraft.profiler.pop();
    }

    private boolean isNear(BlockPos pos, RenderChunk chunk) {
        BlockPos blockPos = chunk.getOrigin();
        if (MathHelper.abs(pos.getX() - blockPos.getX()) > 16) {
            return false;
        } else {
            return MathHelper.abs(pos.getY() - blockPos.getY()) > 16 ? false : MathHelper.abs(pos.getZ() - blockPos.getZ()) <= 16;
        }
    }

    private Set<Direction> getOpenChunkFaces(BlockPos pos) {
        ChunkOcclusionGraph chunkOcclusionGraph = new ChunkOcclusionGraph();
        BlockPos blockPos = new BlockPos(pos.getX() >> 4 << 4, pos.getY() >> 4 << 4, pos.getZ() >> 4 << 4);
        WorldChunk worldChunk = this.world.getChunk(blockPos);

        for (BlockPos.Mutable mutable : BlockPos.iterateRegionMutable(blockPos, blockPos.add(15, 15, 15))) {
            if (worldChunk.getBlock(mutable).isSolidRender()) {
                chunkOcclusionGraph.close(mutable);
            }
        }

        return chunkOcclusionGraph.getFaces(pos);
    }

    private RenderChunk getNeighborChunk(BlockPos cameraPos, RenderChunk chunk, Direction dir) {
        BlockPos blockPos = chunk.getRelativeOrigin(dir);
        if (MathHelper.abs(cameraPos.getX() - blockPos.getX()) > this.lastViewDistance * 16) {
            return null;
        } else if (blockPos.getY() < 0 || blockPos.getY() >= 256) {
            return null;
        } else {
            return MathHelper.abs(cameraPos.getZ() - blockPos.getZ()) > this.lastViewDistance * 16 ? null : this.chunkStorage.getChunk(blockPos);
        }
    }

    private void captureFrustum(double x, double y, double z) {
        this.capturedFrustum = new Frustum();
        ((Frustum)this.capturedFrustum).compute();
        FrustumMatrix frustumMatrix = new FrustumMatrix(this.capturedFrustum.modelMatrix);
        frustumMatrix.transpose();
        FrustumMatrix frustumMatrix2 = new FrustumMatrix(this.capturedFrustum.projectionMatrix);
        frustumMatrix2.transpose();
        FrustumMatrix frustumMatrix3 = new FrustumMatrix();
        FrustumMatrix.mul(frustumMatrix2, frustumMatrix, frustumMatrix3);
        frustumMatrix3.invert();
        this.frustumPos.x = x;
        this.frustumPos.y = y;
        this.frustumPos.z = z;
        this.frustumPoints[0] = new Vector4f(-1.0F, -1.0F, -1.0F, 1.0F);
        this.frustumPoints[1] = new Vector4f(1.0F, -1.0F, -1.0F, 1.0F);
        this.frustumPoints[2] = new Vector4f(1.0F, 1.0F, -1.0F, 1.0F);
        this.frustumPoints[3] = new Vector4f(-1.0F, 1.0F, -1.0F, 1.0F);
        this.frustumPoints[4] = new Vector4f(-1.0F, -1.0F, 1.0F, 1.0F);
        this.frustumPoints[5] = new Vector4f(1.0F, -1.0F, 1.0F, 1.0F);
        this.frustumPoints[6] = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.frustumPoints[7] = new Vector4f(-1.0F, 1.0F, 1.0F, 1.0F);

        for (int i = 0; i < 8; i++) {
            FrustumMatrix.transform(frustumMatrix3, this.frustumPoints[i], this.frustumPoints[i]);
            this.frustumPoints[i].x = this.frustumPoints[i].x / this.frustumPoints[i].w;
            this.frustumPoints[i].y = this.frustumPoints[i].y / this.frustumPoints[i].w;
            this.frustumPoints[i].z = this.frustumPoints[i].z / this.frustumPoints[i].w;
            this.frustumPoints[i].w = 1.0F;
        }
    }

    protected Vector3f getLookVector(Entity camera, double tickDelta) {
        float f = (float)(camera.lastPitch + (camera.pitch - camera.lastPitch) * tickDelta);
        float g = (float)(camera.lastYaw + (camera.yaw - camera.lastYaw) * tickDelta);
        if (Minecraft.getInstance().options.perspective == 2) {
            f += 180.0F;
        }

        float h = MathHelper.cos(-g * (float) (Math.PI / 180.0) - (float) Math.PI);
        float i = MathHelper.sin(-g * (float) (Math.PI / 180.0) - (float) Math.PI);
        float j = -MathHelper.cos(-f * (float) (Math.PI / 180.0));
        float k = MathHelper.sin(-f * (float) (Math.PI / 180.0));
        return new Vector3f(i * j, k, h * j);
    }

    public int render(BlockLayer layer, double tickDelta, int anaglyphRenderPass, Entity camera) {
        Lighting.turnOff();
        if (layer == BlockLayer.TRANSLUCENT) {
            this.minecraft.profiler.push("translucent_sort");
            double d = camera.x - this.lastCameraX;
            double e = camera.y - this.lastCameraY;
            double f = camera.z - this.lastCameraZ;
            if (d * d + e * e + f * f > 1.0) {
                this.lastCameraX = camera.x;
                this.lastCameraY = camera.y;
                this.lastCameraZ = camera.z;
                int i = 0;

                for (WorldRenderer.RenderChunkInfo renderChunkInfo : this.compiledChunks) {
                    if (renderChunkInfo.chunk.compiled.hasLayer(layer) && i++ < 15) {
                        this.chunkRenderDispatcher.resortTransparency(renderChunkInfo.chunk);
                    }
                }
            }

            this.minecraft.profiler.pop();
        }

        this.minecraft.profiler.push("filterempty");
        int j = 0;
        boolean bl = layer == BlockLayer.TRANSLUCENT;
        int k = bl ? this.compiledChunks.size() - 1 : 0;
        int l = bl ? -1 : this.compiledChunks.size();
        int m = bl ? -1 : 1;

        for (int n = k; n != l; n += m) {
            RenderChunk renderChunk = this.compiledChunks.get(n).chunk;
            if (!renderChunk.getCompiledChunk().hasBlock(layer)) {
                j++;
                this.chunkList.add(renderChunk, layer);
            }
        }

        this.minecraft.profiler.swap("render_" + layer);
        this.renderLastChunks(layer);
        this.minecraft.profiler.pop();
        return j;
    }

    private void renderLastChunks(BlockLayer layer) {
        this.minecraft.gameRenderer.enableLightMap();
        if (GLX.useVbo()) {
            GL11.glEnableClientState(32884);
            GLX.clientActiveTexture(GLX.GL_TEXTURE0);
            GL11.glEnableClientState(32888);
            GLX.clientActiveTexture(GLX.GL_TEXTURE1);
            GL11.glEnableClientState(32888);
            GLX.clientActiveTexture(GLX.GL_TEXTURE0);
            GL11.glEnableClientState(32886);
        }

        this.chunkList.render(layer);
        if (GLX.useVbo()) {
            for (VertexFormatElement vertexFormatElement : DefaultVertexFormat.BLOCK.getElements()) {
                VertexFormatElement.Usage usage = vertexFormatElement.getUsage();
                int i = vertexFormatElement.getIndex();
                switch (usage) {
                    case POSITION:
                        GL11.glDisableClientState(32884);
                        break;
                    case UV:
                        GLX.clientActiveTexture(GLX.GL_TEXTURE0 + i);
                        GL11.glDisableClientState(32888);
                        GLX.clientActiveTexture(GLX.GL_TEXTURE0);
                        break;
                    case COLOR:
                        GL11.glDisableClientState(32886);
                        GlStateManager.clearColor();
                }
            }
        }

        this.minecraft.gameRenderer.disableLightMap();
    }

    private void updateMiningProgress(Iterator<BlockMiningProgress> miningProgress) {
        while (miningProgress.hasNext()) {
            BlockMiningProgress blockMiningProgress = miningProgress.next();
            int i = blockMiningProgress.getLastUpdateTick();
            if (this.ticks - i > 400) {
                miningProgress.remove();
            }
        }
    }

    public void tick() {
        this.ticks++;
        if (this.ticks % 20 == 0) {
            this.updateMiningProgress(this.miningProgress.values().iterator());
        }
    }

    private void renderEndSky() {
        GlStateManager.disableFog();
        GlStateManager.disableAlphaTest();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        Lighting.turnOff();
        GlStateManager.depthMask(false);
        this.textureManager.bind(END_SKY_LOCATION);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();

        for (int i = 0; i < 6; i++) {
            GlStateManager.pushMatrix();
            if (i == 1) {
                GlStateManager.rotatef(90.0F, 1.0F, 0.0F, 0.0F);
            }

            if (i == 2) {
                GlStateManager.rotatef(-90.0F, 1.0F, 0.0F, 0.0F);
            }

            if (i == 3) {
                GlStateManager.rotatef(180.0F, 1.0F, 0.0F, 0.0F);
            }

            if (i == 4) {
                GlStateManager.rotatef(90.0F, 0.0F, 0.0F, 1.0F);
            }

            if (i == 5) {
                GlStateManager.rotatef(-90.0F, 0.0F, 0.0F, 1.0F);
            }

            bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX_COLOR);
            bufferBuilder.vertex(-100.0, -100.0, -100.0).texture(0.0, 0.0).color(40, 40, 40, 255).nextVertex();
            bufferBuilder.vertex(-100.0, -100.0, 100.0).texture(0.0, 16.0).color(40, 40, 40, 255).nextVertex();
            bufferBuilder.vertex(100.0, -100.0, 100.0).texture(16.0, 16.0).color(40, 40, 40, 255).nextVertex();
            bufferBuilder.vertex(100.0, -100.0, -100.0).texture(16.0, 0.0).color(40, 40, 40, 255).nextVertex();
            tesselator.end();
            GlStateManager.popMatrix();
        }

        GlStateManager.depthMask(true);
        GlStateManager.enableTexture();
        GlStateManager.enableAlphaTest();
    }

    public void renderSky(float tickDelta, int anaglyphRenderPass) {
        if (this.minecraft.world.dimension.getId() == Dimensions.THE_END) {
            this.renderEndSky();
        } else if (this.minecraft.world.dimension.isNatural()) {
            GlStateManager.disableTexture();
            Vec3d vec3d = this.world.getSkyColor(this.minecraft.getCamera(), tickDelta);
            float f = (float)vec3d.x;
            float g = (float)vec3d.y;
            float h = (float)vec3d.z;
            if (anaglyphRenderPass != 2) {
                float i = (f * 30.0F + g * 59.0F + h * 11.0F) / 100.0F;
                float j = (f * 30.0F + g * 70.0F) / 100.0F;
                float k = (f * 30.0F + h * 70.0F) / 100.0F;
                f = i;
                g = j;
                h = k;
            }

            GlStateManager.color3f(f, g, h);
            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder bufferBuilder = tesselator.getBuffer();
            GlStateManager.depthMask(false);
            GlStateManager.enableFog();
            GlStateManager.color3f(f, g, h);
            if (this.useVbo) {
                this.lightSkyBuffer.bind();
                GL11.glEnableClientState(32884);
                GL11.glVertexPointer(3, 5126, 12, 0L);
                this.lightSkyBuffer.draw(7);
                this.lightSkyBuffer.unbind();
                GL11.glDisableClientState(32884);
            } else {
                GlStateManager.callList(this.lightSkyGlList);
            }

            GlStateManager.disableFog();
            GlStateManager.disableAlphaTest();
            GlStateManager.enableBlend();
            GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            Lighting.turnOff();
            float[] fs = this.world.dimension.getSunriseColor(this.world.getTimeOfDay(tickDelta), tickDelta);
            if (fs != null) {
                GlStateManager.disableTexture();
                GlStateManager.shadeModel(GL11.GL_SMOOTH);
                GlStateManager.pushMatrix();
                GlStateManager.rotatef(90.0F, 1.0F, 0.0F, 0.0F);
                GlStateManager.rotatef(MathHelper.sin(this.world.getSunAngle(tickDelta)) < 0.0F ? 180.0F : 0.0F, 0.0F, 0.0F, 1.0F);
                GlStateManager.rotatef(90.0F, 0.0F, 0.0F, 1.0F);
                float l = fs[0];
                float m = fs[1];
                float n = fs[2];
                if (anaglyphRenderPass != 2) {
                    float o = (l * 30.0F + m * 59.0F + n * 11.0F) / 100.0F;
                    float p = (l * 30.0F + m * 70.0F) / 100.0F;
                    float q = (l * 30.0F + n * 70.0F) / 100.0F;
                    l = o;
                    m = p;
                    n = q;
                }

                bufferBuilder.begin(6, DefaultVertexFormat.POSITION_COLOR);
                bufferBuilder.vertex(0.0, 100.0, 0.0).color(l, m, n, fs[3]).nextVertex();
                int r = 16;

                for (int s = 0; s <= 16; s++) {
                    float t = s * (float) Math.PI * 2.0F / 16.0F;
                    float u = MathHelper.sin(t);
                    float v = MathHelper.cos(t);
                    bufferBuilder.vertex(u * 120.0F, v * 120.0F, -v * 40.0F * fs[3]).color(fs[0], fs[1], fs[2], 0.0F).nextVertex();
                }

                tesselator.end();
                GlStateManager.popMatrix();
                GlStateManager.shadeModel(GL11.GL_FLAT);
            }

            GlStateManager.enableTexture();
            GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
            GlStateManager.pushMatrix();
            float w = 1.0F - this.world.getRain(tickDelta);
            GlStateManager.color4f(1.0F, 1.0F, 1.0F, w);
            GlStateManager.rotatef(-90.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotatef(this.world.getTimeOfDay(tickDelta) * 360.0F, 1.0F, 0.0F, 0.0F);
            float x = 30.0F;
            this.textureManager.bind(SUN_LOCATION);
            bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX);
            bufferBuilder.vertex(-x, 100.0, -x).texture(0.0, 0.0).nextVertex();
            bufferBuilder.vertex(x, 100.0, -x).texture(1.0, 0.0).nextVertex();
            bufferBuilder.vertex(x, 100.0, x).texture(1.0, 1.0).nextVertex();
            bufferBuilder.vertex(-x, 100.0, x).texture(0.0, 1.0).nextVertex();
            tesselator.end();
            x = 20.0F;
            this.textureManager.bind(MOON_PHASES_LOCATION);
            int y = this.world.getMoonPhase();
            int z = y % 4;
            int aa = y / 4 % 2;
            float ab = (z + 0) / 4.0F;
            float ac = (aa + 0) / 2.0F;
            float ad = (z + 1) / 4.0F;
            float ae = (aa + 1) / 2.0F;
            bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX);
            bufferBuilder.vertex(-x, -100.0, x).texture(ad, ae).nextVertex();
            bufferBuilder.vertex(x, -100.0, x).texture(ab, ae).nextVertex();
            bufferBuilder.vertex(x, -100.0, -x).texture(ab, ac).nextVertex();
            bufferBuilder.vertex(-x, -100.0, -x).texture(ad, ac).nextVertex();
            tesselator.end();
            GlStateManager.disableTexture();
            float af = this.world.getStarBrightness(tickDelta) * w;
            if (af > 0.0F) {
                GlStateManager.color4f(af, af, af, af);
                if (this.useVbo) {
                    this.starsBuffer.bind();
                    GL11.glEnableClientState(32884);
                    GL11.glVertexPointer(3, 5126, 12, 0L);
                    this.starsBuffer.draw(7);
                    this.starsBuffer.unbind();
                    GL11.glDisableClientState(32884);
                } else {
                    GlStateManager.callList(this.starsGlList);
                }
            }

            GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
            GlStateManager.enableAlphaTest();
            GlStateManager.enableFog();
            GlStateManager.popMatrix();
            GlStateManager.disableTexture();
            GlStateManager.color3f(0.0F, 0.0F, 0.0F);
            double d = this.minecraft.player.getEyePosition(tickDelta).y - this.world.getHorizonHeight();
            if (d < 0.0) {
                GlStateManager.pushMatrix();
                GlStateManager.translatef(0.0F, 12.0F, 0.0F);
                if (this.useVbo) {
                    this.darkSkyBuffer.bind();
                    GL11.glEnableClientState(32884);
                    GL11.glVertexPointer(3, 5126, 12, 0L);
                    this.darkSkyBuffer.draw(7);
                    this.darkSkyBuffer.unbind();
                    GL11.glDisableClientState(32884);
                } else {
                    GlStateManager.callList(this.darkSkyGlList);
                }

                GlStateManager.popMatrix();
                float ag = 1.0F;
                float ah = -((float)(d + 65.0));
                float ai = -1.0F;
                ab = ah;
                bufferBuilder.begin(7, DefaultVertexFormat.POSITION_COLOR);
                bufferBuilder.vertex(-1.0, ab, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(1.0, ab, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(1.0, -1.0, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(-1.0, -1.0, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(-1.0, -1.0, -1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(1.0, -1.0, -1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(1.0, ab, -1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(-1.0, ab, -1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(1.0, -1.0, -1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(1.0, -1.0, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(1.0, ab, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(1.0, ab, -1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(-1.0, ab, -1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(-1.0, ab, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(-1.0, -1.0, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(-1.0, -1.0, -1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(-1.0, -1.0, -1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(-1.0, -1.0, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(1.0, -1.0, 1.0).color(0, 0, 0, 255).nextVertex();
                bufferBuilder.vertex(1.0, -1.0, -1.0).color(0, 0, 0, 255).nextVertex();
                tesselator.end();
            }

            if (this.world.dimension.hasGround()) {
                GlStateManager.color3f(f * 0.2F + 0.04F, g * 0.2F + 0.04F, h * 0.6F + 0.1F);
            } else {
                GlStateManager.color3f(f, g, h);
            }

            GlStateManager.pushMatrix();
            GlStateManager.translatef(0.0F, -((float)(d - 16.0)), 0.0F);
            GlStateManager.callList(this.darkSkyGlList);
            GlStateManager.popMatrix();
            GlStateManager.enableTexture();
            GlStateManager.depthMask(true);
        }
    }

    public void renderClouds(float tickDelta, int anaglyphRenderPass) {
        if (this.minecraft.world.dimension.isNatural()) {
            if (this.minecraft.options.getCloudRenderMode() == 2) {
                this.renderFancyClouds(tickDelta, anaglyphRenderPass);
            } else {
                GlStateManager.disableCull();
                float f = (float)(this.minecraft.getCamera().prevY + (this.minecraft.getCamera().y - this.minecraft.getCamera().prevY) * tickDelta);
                int i = 32;
                int j = 8;
                Tesselator tesselator = Tesselator.getInstance();
                BufferBuilder bufferBuilder = tesselator.getBuffer();
                this.textureManager.bind(CLOUDS_LOCATION);
                GlStateManager.enableBlend();
                GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
                Vec3d vec3d = this.world.getCloudColor(tickDelta);
                float g = (float)vec3d.x;
                float h = (float)vec3d.y;
                float k = (float)vec3d.z;
                if (anaglyphRenderPass != 2) {
                    float l = (g * 30.0F + h * 59.0F + k * 11.0F) / 100.0F;
                    float m = (g * 30.0F + h * 70.0F) / 100.0F;
                    float n = (g * 30.0F + k * 70.0F) / 100.0F;
                    g = l;
                    h = m;
                    k = n;
                }

                float o = 4.8828125E-4F;
                double d = this.ticks + tickDelta;
                double e = this.minecraft.getCamera().lastX + (this.minecraft.getCamera().x - this.minecraft.getCamera().lastX) * tickDelta + d * 0.03F;
                double p = this.minecraft.getCamera().lastZ + (this.minecraft.getCamera().z - this.minecraft.getCamera().lastZ) * tickDelta;
                int q = MathHelper.floor(e / 2048.0);
                int r = MathHelper.floor(p / 2048.0);
                e -= q * 2048;
                p -= r * 2048;
                float s = this.world.dimension.getCloudHeight() - f + 0.33F;
                float t = (float)(e * 4.8828125E-4);
                float u = (float)(p * 4.8828125E-4);
                bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX_COLOR);

                for (int v = -256; v < 256; v += 32) {
                    for (int w = -256; w < 256; w += 32) {
                        bufferBuilder.vertex(v + 0, s, w + 32)
                            .texture((v + 0) * 4.8828125E-4F + t, (w + 32) * 4.8828125E-4F + u)
                            .color(g, h, k, 0.8F)
                            .nextVertex();
                        bufferBuilder.vertex(v + 32, s, w + 32)
                            .texture((v + 32) * 4.8828125E-4F + t, (w + 32) * 4.8828125E-4F + u)
                            .color(g, h, k, 0.8F)
                            .nextVertex();
                        bufferBuilder.vertex(v + 32, s, w + 0)
                            .texture((v + 32) * 4.8828125E-4F + t, (w + 0) * 4.8828125E-4F + u)
                            .color(g, h, k, 0.8F)
                            .nextVertex();
                        bufferBuilder.vertex(v + 0, s, w + 0)
                            .texture((v + 0) * 4.8828125E-4F + t, (w + 0) * 4.8828125E-4F + u)
                            .color(g, h, k, 0.8F)
                            .nextVertex();
                    }
                }

                tesselator.end();
                GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
                GlStateManager.disableBlend();
                GlStateManager.enableCull();
            }
        }
    }

    public boolean hasThiccFog(double x, double y, double z, float tickDelta) {
        return false;
    }

    private void renderFancyClouds(float tickDelta, int anaglyphRenderPass) {
        GlStateManager.disableCull();
        float f = (float)(this.minecraft.getCamera().prevY + (this.minecraft.getCamera().y - this.minecraft.getCamera().prevY) * tickDelta);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        float g = 12.0F;
        float h = 4.0F;
        double d = this.ticks + tickDelta;
        double e = (this.minecraft.getCamera().lastX + (this.minecraft.getCamera().x - this.minecraft.getCamera().lastX) * tickDelta + d * 0.03F) / 12.0;
        double i = (this.minecraft.getCamera().lastZ + (this.minecraft.getCamera().z - this.minecraft.getCamera().lastZ) * tickDelta) / 12.0 + 0.33F;
        float j = this.world.dimension.getCloudHeight() - f + 0.33F;
        int k = MathHelper.floor(e / 2048.0);
        int l = MathHelper.floor(i / 2048.0);
        e -= k * 2048;
        i -= l * 2048;
        this.textureManager.bind(CLOUDS_LOCATION);
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        Vec3d vec3d = this.world.getCloudColor(tickDelta);
        float m = (float)vec3d.x;
        float n = (float)vec3d.y;
        float o = (float)vec3d.z;
        if (anaglyphRenderPass != 2) {
            float p = (m * 30.0F + n * 59.0F + o * 11.0F) / 100.0F;
            float q = (m * 30.0F + n * 70.0F) / 100.0F;
            float r = (m * 30.0F + o * 70.0F) / 100.0F;
            m = p;
            n = q;
            o = r;
        }

        float s = m * 0.9F;
        float t = n * 0.9F;
        float u = o * 0.9F;
        float v = m * 0.7F;
        float w = n * 0.7F;
        float x = o * 0.7F;
        float y = m * 0.8F;
        float z = n * 0.8F;
        float aa = o * 0.8F;
        float ab = 0.00390625F;
        float ac = MathHelper.floor(e) * 0.00390625F;
        float ad = MathHelper.floor(i) * 0.00390625F;
        float ae = (float)(e - MathHelper.floor(e));
        float af = (float)(i - MathHelper.floor(i));
        int ag = 8;
        int ah = 4;
        float ai = 9.765625E-4F;
        GlStateManager.scalef(12.0F, 1.0F, 12.0F);

        for (int aj = 0; aj < 2; aj++) {
            if (aj == 0) {
                GlStateManager.colorMask(false, false, false, false);
            } else {
                switch (anaglyphRenderPass) {
                    case 0:
                        GlStateManager.colorMask(false, true, true, true);
                        break;
                    case 1:
                        GlStateManager.colorMask(true, false, false, true);
                        break;
                    case 2:
                        GlStateManager.colorMask(true, true, true, true);
                }
            }

            for (int ak = -3; ak <= 4; ak++) {
                for (int al = -3; al <= 4; al++) {
                    bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
                    float am = ak * 8;
                    float an = al * 8;
                    float ao = am - ae;
                    float ap = an - af;
                    if (j > -5.0F) {
                        bufferBuilder.vertex(ao + 0.0F, j + 0.0F, ap + 8.0F)
                            .texture((am + 0.0F) * 0.00390625F + ac, (an + 8.0F) * 0.00390625F + ad)
                            .color(v, w, x, 0.8F)
                            .normal(0.0F, -1.0F, 0.0F)
                            .nextVertex();
                        bufferBuilder.vertex(ao + 8.0F, j + 0.0F, ap + 8.0F)
                            .texture((am + 8.0F) * 0.00390625F + ac, (an + 8.0F) * 0.00390625F + ad)
                            .color(v, w, x, 0.8F)
                            .normal(0.0F, -1.0F, 0.0F)
                            .nextVertex();
                        bufferBuilder.vertex(ao + 8.0F, j + 0.0F, ap + 0.0F)
                            .texture((am + 8.0F) * 0.00390625F + ac, (an + 0.0F) * 0.00390625F + ad)
                            .color(v, w, x, 0.8F)
                            .normal(0.0F, -1.0F, 0.0F)
                            .nextVertex();
                        bufferBuilder.vertex(ao + 0.0F, j + 0.0F, ap + 0.0F)
                            .texture((am + 0.0F) * 0.00390625F + ac, (an + 0.0F) * 0.00390625F + ad)
                            .color(v, w, x, 0.8F)
                            .normal(0.0F, -1.0F, 0.0F)
                            .nextVertex();
                    }

                    if (j <= 5.0F) {
                        bufferBuilder.vertex(ao + 0.0F, j + 4.0F - 9.765625E-4F, ap + 8.0F)
                            .texture((am + 0.0F) * 0.00390625F + ac, (an + 8.0F) * 0.00390625F + ad)
                            .color(m, n, o, 0.8F)
                            .normal(0.0F, 1.0F, 0.0F)
                            .nextVertex();
                        bufferBuilder.vertex(ao + 8.0F, j + 4.0F - 9.765625E-4F, ap + 8.0F)
                            .texture((am + 8.0F) * 0.00390625F + ac, (an + 8.0F) * 0.00390625F + ad)
                            .color(m, n, o, 0.8F)
                            .normal(0.0F, 1.0F, 0.0F)
                            .nextVertex();
                        bufferBuilder.vertex(ao + 8.0F, j + 4.0F - 9.765625E-4F, ap + 0.0F)
                            .texture((am + 8.0F) * 0.00390625F + ac, (an + 0.0F) * 0.00390625F + ad)
                            .color(m, n, o, 0.8F)
                            .normal(0.0F, 1.0F, 0.0F)
                            .nextVertex();
                        bufferBuilder.vertex(ao + 0.0F, j + 4.0F - 9.765625E-4F, ap + 0.0F)
                            .texture((am + 0.0F) * 0.00390625F + ac, (an + 0.0F) * 0.00390625F + ad)
                            .color(m, n, o, 0.8F)
                            .normal(0.0F, 1.0F, 0.0F)
                            .nextVertex();
                    }

                    if (ak > -1) {
                        for (int aq = 0; aq < 8; aq++) {
                            bufferBuilder.vertex(ao + aq + 0.0F, j + 0.0F, ap + 8.0F)
                                .texture((am + aq + 0.5F) * 0.00390625F + ac, (an + 8.0F) * 0.00390625F + ad)
                                .color(s, t, u, 0.8F)
                                .normal(-1.0F, 0.0F, 0.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + aq + 0.0F, j + 4.0F, ap + 8.0F)
                                .texture((am + aq + 0.5F) * 0.00390625F + ac, (an + 8.0F) * 0.00390625F + ad)
                                .color(s, t, u, 0.8F)
                                .normal(-1.0F, 0.0F, 0.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + aq + 0.0F, j + 4.0F, ap + 0.0F)
                                .texture((am + aq + 0.5F) * 0.00390625F + ac, (an + 0.0F) * 0.00390625F + ad)
                                .color(s, t, u, 0.8F)
                                .normal(-1.0F, 0.0F, 0.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + aq + 0.0F, j + 0.0F, ap + 0.0F)
                                .texture((am + aq + 0.5F) * 0.00390625F + ac, (an + 0.0F) * 0.00390625F + ad)
                                .color(s, t, u, 0.8F)
                                .normal(-1.0F, 0.0F, 0.0F)
                                .nextVertex();
                        }
                    }

                    if (ak <= 1) {
                        for (int ar = 0; ar < 8; ar++) {
                            bufferBuilder.vertex(ao + ar + 1.0F - 9.765625E-4F, j + 0.0F, ap + 8.0F)
                                .texture((am + ar + 0.5F) * 0.00390625F + ac, (an + 8.0F) * 0.00390625F + ad)
                                .color(s, t, u, 0.8F)
                                .normal(1.0F, 0.0F, 0.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + ar + 1.0F - 9.765625E-4F, j + 4.0F, ap + 8.0F)
                                .texture((am + ar + 0.5F) * 0.00390625F + ac, (an + 8.0F) * 0.00390625F + ad)
                                .color(s, t, u, 0.8F)
                                .normal(1.0F, 0.0F, 0.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + ar + 1.0F - 9.765625E-4F, j + 4.0F, ap + 0.0F)
                                .texture((am + ar + 0.5F) * 0.00390625F + ac, (an + 0.0F) * 0.00390625F + ad)
                                .color(s, t, u, 0.8F)
                                .normal(1.0F, 0.0F, 0.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + ar + 1.0F - 9.765625E-4F, j + 0.0F, ap + 0.0F)
                                .texture((am + ar + 0.5F) * 0.00390625F + ac, (an + 0.0F) * 0.00390625F + ad)
                                .color(s, t, u, 0.8F)
                                .normal(1.0F, 0.0F, 0.0F)
                                .nextVertex();
                        }
                    }

                    if (al > -1) {
                        for (int as = 0; as < 8; as++) {
                            bufferBuilder.vertex(ao + 0.0F, j + 4.0F, ap + as + 0.0F)
                                .texture((am + 0.0F) * 0.00390625F + ac, (an + as + 0.5F) * 0.00390625F + ad)
                                .color(y, z, aa, 0.8F)
                                .normal(0.0F, 0.0F, -1.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + 8.0F, j + 4.0F, ap + as + 0.0F)
                                .texture((am + 8.0F) * 0.00390625F + ac, (an + as + 0.5F) * 0.00390625F + ad)
                                .color(y, z, aa, 0.8F)
                                .normal(0.0F, 0.0F, -1.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + 8.0F, j + 0.0F, ap + as + 0.0F)
                                .texture((am + 8.0F) * 0.00390625F + ac, (an + as + 0.5F) * 0.00390625F + ad)
                                .color(y, z, aa, 0.8F)
                                .normal(0.0F, 0.0F, -1.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + 0.0F, j + 0.0F, ap + as + 0.0F)
                                .texture((am + 0.0F) * 0.00390625F + ac, (an + as + 0.5F) * 0.00390625F + ad)
                                .color(y, z, aa, 0.8F)
                                .normal(0.0F, 0.0F, -1.0F)
                                .nextVertex();
                        }
                    }

                    if (al <= 1) {
                        for (int at = 0; at < 8; at++) {
                            bufferBuilder.vertex(ao + 0.0F, j + 4.0F, ap + at + 1.0F - 9.765625E-4F)
                                .texture((am + 0.0F) * 0.00390625F + ac, (an + at + 0.5F) * 0.00390625F + ad)
                                .color(y, z, aa, 0.8F)
                                .normal(0.0F, 0.0F, 1.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + 8.0F, j + 4.0F, ap + at + 1.0F - 9.765625E-4F)
                                .texture((am + 8.0F) * 0.00390625F + ac, (an + at + 0.5F) * 0.00390625F + ad)
                                .color(y, z, aa, 0.8F)
                                .normal(0.0F, 0.0F, 1.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + 8.0F, j + 0.0F, ap + at + 1.0F - 9.765625E-4F)
                                .texture((am + 8.0F) * 0.00390625F + ac, (an + at + 0.5F) * 0.00390625F + ad)
                                .color(y, z, aa, 0.8F)
                                .normal(0.0F, 0.0F, 1.0F)
                                .nextVertex();
                            bufferBuilder.vertex(ao + 0.0F, j + 0.0F, ap + at + 1.0F - 9.765625E-4F)
                                .texture((am + 0.0F) * 0.00390625F + ac, (an + at + 0.5F) * 0.00390625F + ad)
                                .color(y, z, aa, 0.8F)
                                .normal(0.0F, 0.0F, 1.0F)
                                .nextVertex();
                        }
                    }

                    tesselator.end();
                }
            }
        }

        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
    }

    public void compileChunksUntil(long time) {
        this.viewChanged = this.viewChanged | this.chunkRenderDispatcher.runTasksUntil(time);
        if (!this.dirtyChunks.isEmpty()) {
            Iterator<RenderChunk> iterator = this.dirtyChunks.iterator();

            while (iterator.hasNext()) {
                RenderChunk renderChunk = iterator.next();
                if (!this.chunkRenderDispatcher.rebuildAsync(renderChunk)) {
                    break;
                }

                renderChunk.setDirty(false);
                iterator.remove();
                long l = time - System.nanoTime();
                if (l < 0L) {
                    break;
                }
            }
        }
    }

    public void renderWorldBorder(Entity camera, float tickDelta) {
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        WorldBorder worldBorder = this.world.getWorldBorder();
        double d = this.minecraft.options.viewDistance * 16;
        if (!(camera.x < worldBorder.getMaxX() - d)
            || !(camera.x > worldBorder.getMinX() + d)
            || !(camera.z < worldBorder.getMaxZ() - d)
            || !(camera.z > worldBorder.getMinZ() + d)) {
            double e = 1.0 - worldBorder.getDistanceFrom(camera) / d;
            e = Math.pow(e, 4.0);
            double f = camera.prevX + (camera.x - camera.prevX) * tickDelta;
            double g = camera.prevY + (camera.y - camera.prevY) * tickDelta;
            double h = camera.prevZ + (camera.z - camera.prevZ) * tickDelta;
            GlStateManager.enableBlend();
            GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
            this.textureManager.bind(WORLD_BORDER_LOCATION);
            GlStateManager.depthMask(false);
            GlStateManager.pushMatrix();
            int i = worldBorder.getStatus().getColor();
            float j = (i >> 16 & 0xFF) / 255.0F;
            float k = (i >> 8 & 0xFF) / 255.0F;
            float l = (i & 0xFF) / 255.0F;
            GlStateManager.color4f(j, k, l, (float)e);
            GlStateManager.polygonOffset(-3.0F, -3.0F);
            GlStateManager.enablePolygonOffset();
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
            GlStateManager.enableAlphaTest();
            GlStateManager.disableCull();
            float m = (float)(Minecraft.getTime() % 3000L) / 3000.0F;
            float n = 0.0F;
            float o = 0.0F;
            float p = 128.0F;
            bufferBuilder.begin(7, DefaultVertexFormat.POSITION_TEX);
            bufferBuilder.offset(-f, -g, -h);
            double q = Math.max(MathHelper.floor(h - d), worldBorder.getMinZ());
            double r = Math.min(MathHelper.ceil(h + d), worldBorder.getMaxZ());
            if (f > worldBorder.getMaxX() - d) {
                float s = 0.0F;

                for (double t = q; t < r; s += 0.5F) {
                    double u = Math.min(1.0, r - t);
                    float v = (float)u * 0.5F;
                    bufferBuilder.vertex(worldBorder.getMaxX(), 256.0, t).texture(m + s, m + 0.0F).nextVertex();
                    bufferBuilder.vertex(worldBorder.getMaxX(), 256.0, t + u).texture(m + v + s, m + 0.0F).nextVertex();
                    bufferBuilder.vertex(worldBorder.getMaxX(), 0.0, t + u).texture(m + v + s, m + 128.0F).nextVertex();
                    bufferBuilder.vertex(worldBorder.getMaxX(), 0.0, t).texture(m + s, m + 128.0F).nextVertex();
                    t++;
                }
            }

            if (f < worldBorder.getMinX() + d) {
                float w = 0.0F;

                for (double x = q; x < r; w += 0.5F) {
                    double y = Math.min(1.0, r - x);
                    float z = (float)y * 0.5F;
                    bufferBuilder.vertex(worldBorder.getMinX(), 256.0, x).texture(m + w, m + 0.0F).nextVertex();
                    bufferBuilder.vertex(worldBorder.getMinX(), 256.0, x + y).texture(m + z + w, m + 0.0F).nextVertex();
                    bufferBuilder.vertex(worldBorder.getMinX(), 0.0, x + y).texture(m + z + w, m + 128.0F).nextVertex();
                    bufferBuilder.vertex(worldBorder.getMinX(), 0.0, x).texture(m + w, m + 128.0F).nextVertex();
                    x++;
                }
            }

            q = Math.max(MathHelper.floor(f - d), worldBorder.getMinX());
            r = Math.min(MathHelper.ceil(f + d), worldBorder.getMaxX());
            if (h > worldBorder.getMaxZ() - d) {
                float aa = 0.0F;

                for (double ab = q; ab < r; aa += 0.5F) {
                    double ac = Math.min(1.0, r - ab);
                    float ad = (float)ac * 0.5F;
                    bufferBuilder.vertex(ab, 256.0, worldBorder.getMaxZ()).texture(m + aa, m + 0.0F).nextVertex();
                    bufferBuilder.vertex(ab + ac, 256.0, worldBorder.getMaxZ()).texture(m + ad + aa, m + 0.0F).nextVertex();
                    bufferBuilder.vertex(ab + ac, 0.0, worldBorder.getMaxZ()).texture(m + ad + aa, m + 128.0F).nextVertex();
                    bufferBuilder.vertex(ab, 0.0, worldBorder.getMaxZ()).texture(m + aa, m + 128.0F).nextVertex();
                    ab++;
                }
            }

            if (h < worldBorder.getMinZ() + d) {
                float ae = 0.0F;

                for (double af = q; af < r; ae += 0.5F) {
                    double ag = Math.min(1.0, r - af);
                    float ah = (float)ag * 0.5F;
                    bufferBuilder.vertex(af, 256.0, worldBorder.getMinZ()).texture(m + ae, m + 0.0F).nextVertex();
                    bufferBuilder.vertex(af + ag, 256.0, worldBorder.getMinZ()).texture(m + ah + ae, m + 0.0F).nextVertex();
                    bufferBuilder.vertex(af + ag, 0.0, worldBorder.getMinZ()).texture(m + ah + ae, m + 128.0F).nextVertex();
                    bufferBuilder.vertex(af, 0.0, worldBorder.getMinZ()).texture(m + ae, m + 128.0F).nextVertex();
                    af++;
                }
            }

            tesselator.end();
            bufferBuilder.offset(0.0, 0.0, 0.0);
            GlStateManager.enableCull();
            GlStateManager.disableAlphaTest();
            GlStateManager.polygonOffset(0.0F, 0.0F);
            GlStateManager.disablePolygonOffset();
            GlStateManager.enableAlphaTest();
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
            GlStateManager.depthMask(true);
        }
    }

    private void setupMiningProgressState() {
        GlStateManager.blendFuncSeparate(GL11.GL_DST_COLOR, GL11.GL_SRC_COLOR, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.enableBlend();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 0.5F);
        GlStateManager.polygonOffset(-3.0F, -3.0F);
        GlStateManager.enablePolygonOffset();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        GlStateManager.enableAlphaTest();
        GlStateManager.pushMatrix();
    }

    private void restoreMiningProgressState() {
        GlStateManager.disableAlphaTest();
        GlStateManager.polygonOffset(0.0F, 0.0F);
        GlStateManager.disablePolygonOffset();
        GlStateManager.enableAlphaTest();
        GlStateManager.depthMask(true);
        GlStateManager.popMatrix();
    }

    public void renderMiningProgress(Tesselator tesselator, BufferBuilder bufferBuilder, Entity camera, float tickDelta) {
        double d = camera.prevX + (camera.x - camera.prevX) * tickDelta;
        double e = camera.prevY + (camera.y - camera.prevY) * tickDelta;
        double f = camera.prevZ + (camera.z - camera.prevZ) * tickDelta;
        if (!this.miningProgress.isEmpty()) {
            this.textureManager.bind(TextureAtlas.BLOCKS_LOCATION);
            this.setupMiningProgressState();
            bufferBuilder.begin(7, DefaultVertexFormat.BLOCK);
            bufferBuilder.offset(-d, -e, -f);
            bufferBuilder.uncolored();
            Iterator<BlockMiningProgress> iterator = this.miningProgress.values().iterator();

            while (iterator.hasNext()) {
                BlockMiningProgress blockMiningProgress = iterator.next();
                BlockPos blockPos = blockMiningProgress.getPos();
                double g = blockPos.getX() - d;
                double h = blockPos.getY() - e;
                double i = blockPos.getZ() - f;
                Block block = this.world.getBlockState(blockPos).getBlock();
                if (!(block instanceof ChestBlock) && !(block instanceof EnderChestBlock) && !(block instanceof SignBlock) && !(block instanceof SkullBlock)) {
                    if (g * g + h * h + i * i > 1024.0) {
                        iterator.remove();
                    } else {
                        BlockState blockState = this.world.getBlockState(blockPos);
                        if (blockState.getBlock().getMaterial() != Material.AIR) {
                            int j = blockMiningProgress.getProgress();
                            TextureAtlasSprite textureAtlasSprite = this.miningProgressSprites[j];
                            BlockRenderDispatcher blockRenderDispatcher = this.minecraft.getBlockRenderDispatcher();
                            blockRenderDispatcher.renderMiningProgress(blockState, blockPos, textureAtlasSprite, this.world);
                        }
                    }
                }
            }

            tesselator.end();
            bufferBuilder.offset(0.0, 0.0, 0.0);
            this.restoreMiningProgressState();
        }
    }

    public void renderBlockOutline(PlayerEntity camera, HitResult hit, int mode, float tickDelta) {
        if (mode == 0 && hit.type == HitResult.Type.BLOCK) {
            GlStateManager.enableBlend();
            GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            GlStateManager.color4f(0.0F, 0.0F, 0.0F, 0.4F);
            GL11.glLineWidth(2.0F);
            GlStateManager.disableTexture();
            GlStateManager.depthMask(false);
            float f = 0.002F;
            BlockPos blockPos = hit.getPos();
            Block block = this.world.getBlockState(blockPos).getBlock();
            if (block.getMaterial() != Material.AIR && this.world.getWorldBorder().contains(blockPos)) {
                block.updateShape(this.world, blockPos);
                double d = camera.prevX + (camera.x - camera.prevX) * tickDelta;
                double e = camera.prevY + (camera.y - camera.prevY) * tickDelta;
                double g = camera.prevZ + (camera.z - camera.prevZ) * tickDelta;
                renderOutlineShape(block.getOutlineShape(this.world, blockPos).grown(0.002F, 0.002F, 0.002F).moved(-d, -e, -g));
            }

            GlStateManager.depthMask(true);
            GlStateManager.enableTexture();
            GlStateManager.disableBlend();
        }
    }

    public static void renderOutlineShape(Box shape) {
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        bufferBuilder.begin(3, DefaultVertexFormat.POSITION);
        bufferBuilder.vertex(shape.minX, shape.minY, shape.minZ).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.minY, shape.minZ).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.minY, shape.maxZ).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.minY, shape.maxZ).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.minY, shape.minZ).nextVertex();
        tesselator.end();
        bufferBuilder.begin(3, DefaultVertexFormat.POSITION);
        bufferBuilder.vertex(shape.minX, shape.maxY, shape.minZ).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.maxY, shape.minZ).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.maxY, shape.maxZ).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.maxY, shape.maxZ).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.maxY, shape.minZ).nextVertex();
        tesselator.end();
        bufferBuilder.begin(1, DefaultVertexFormat.POSITION);
        bufferBuilder.vertex(shape.minX, shape.minY, shape.minZ).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.maxY, shape.minZ).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.minY, shape.minZ).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.maxY, shape.minZ).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.minY, shape.maxZ).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.maxY, shape.maxZ).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.minY, shape.maxZ).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.maxY, shape.maxZ).nextVertex();
        tesselator.end();
    }

    public static void renderOutlineShape(Box shape, int r, int g, int b, int a) {
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuffer();
        bufferBuilder.begin(3, DefaultVertexFormat.POSITION_COLOR);
        bufferBuilder.vertex(shape.minX, shape.minY, shape.minZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.minY, shape.minZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.minY, shape.maxZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.minY, shape.maxZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.minY, shape.minZ).color(r, g, b, a).nextVertex();
        tesselator.end();
        bufferBuilder.begin(3, DefaultVertexFormat.POSITION_COLOR);
        bufferBuilder.vertex(shape.minX, shape.maxY, shape.minZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.maxY, shape.minZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.maxY, shape.maxZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.maxY, shape.maxZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.maxY, shape.minZ).color(r, g, b, a).nextVertex();
        tesselator.end();
        bufferBuilder.begin(1, DefaultVertexFormat.POSITION_COLOR);
        bufferBuilder.vertex(shape.minX, shape.minY, shape.minZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.maxY, shape.minZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.minY, shape.minZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.maxY, shape.minZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.minY, shape.maxZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.maxX, shape.maxY, shape.maxZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.minY, shape.maxZ).color(r, g, b, a).nextVertex();
        bufferBuilder.vertex(shape.minX, shape.maxY, shape.maxZ).color(r, g, b, a).nextVertex();
        tesselator.end();
    }

    private void markDirty(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        this.chunkStorage.markDirty(minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Override
    public void notifyBlockChanged(BlockPos pos) {
        int i = pos.getX();
        int j = pos.getY();
        int k = pos.getZ();
        this.markDirty(i - 1, j - 1, k - 1, i + 1, j + 1, k + 1);
    }

    @Override
    public void notifyLightChanged(BlockPos pos) {
        int i = pos.getX();
        int j = pos.getY();
        int k = pos.getZ();
        this.markDirty(i - 1, j - 1, k - 1, i + 1, j + 1, k + 1);
    }

    @Override
    public void notifyRegionChanged(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        this.markDirty(minX - 1, minY - 1, minZ - 1, maxX + 1, maxY + 1, maxZ + 1);
    }

    @Override
    public void playRecordMusic(String record, BlockPos pos) {
        SoundInstance soundInstance = this.playingSongs.get(pos);
        if (soundInstance != null) {
            this.minecraft.getSoundManager().stop(soundInstance);
            this.playingSongs.remove(pos);
        }

        if (record != null) {
            MusicDiscItem musicDiscItem = MusicDiscItem.getByName(record);
            if (musicDiscItem != null) {
                this.minecraft.gui.setRecordPlayingOverlay(musicDiscItem.getDescription());
            }

            soundInstance = SimpleSoundInstance.of(new Identifier(record), pos.getX(), pos.getY(), pos.getZ());
            this.playingSongs.put(pos, soundInstance);
            this.minecraft.getSoundManager().play(soundInstance);
        }
    }

    @Override
    public void playSound(String sound, double x, double y, double z, float volume, float pitch) {
    }

    @Override
    public void playSound(PlayerEntity source, String sound, double x, double y, double z, float volume, float pitch) {
    }

    @Override
    public void addParticle(
        int type, boolean ignoreDistance, double x, double y, double z, double velocityX, double velocityY, double velocityZ, int... parameters
    ) {
        try {
            this.tryAddParticle(type, ignoreDistance, x, y, z, velocityX, velocityY, velocityZ, parameters);
        } catch (Throwable throwable) {
            CrashReport crashReport = CrashReport.of(throwable, "Exception while adding particle");
            CrashReportCategory crashReportCategory = crashReport.addCategory("Particle being added");
            crashReportCategory.add("ID", type);
            if (parameters != null) {
                crashReportCategory.add("Parameters", parameters);
            }

            crashReportCategory.add("Position", new Callable<String>() {
                public String call() throws Exception {
                    return CrashReportCategory.formatPosition(x, y, z);
                }
            });
            throw new CrashException(crashReport);
        }
    }

    private void addParticle(ParticleType type, double x, double y, double z, double velocityX, double velocityY, double velocityZ, int... parameters) {
        this.addParticle(type.getId(), type.ignoreDistance(), x, y, z, velocityX, velocityY, velocityZ, parameters);
    }

    private Particle tryAddParticle(
        int type, boolean ignoreDistance, double x, double y, double z, double velocityX, double velocityY, double velocityZ, int... parameters
    ) {
        if (this.minecraft != null && this.minecraft.getCamera() != null && this.minecraft.particleManager != null) {
            int i = this.minecraft.options.particles;
            if (i == 1 && this.world.random.nextInt(3) == 0) {
                i = 2;
            }

            double d = this.minecraft.getCamera().x - x;
            double e = this.minecraft.getCamera().y - y;
            double f = this.minecraft.getCamera().z - z;
            if (ignoreDistance) {
                return this.minecraft.particleManager.addParticle(type, x, y, z, velocityX, velocityY, velocityZ, parameters);
            } else {
                double g = 16.0;
                if (d * d + e * e + f * f > 256.0) {
                    return null;
                } else {
                    return i > 1 ? null : this.minecraft.particleManager.addParticle(type, x, y, z, velocityX, velocityY, velocityZ, parameters);
                }
            }
        } else {
            return null;
        }
    }

    @Override
    public void notifyEntityAdded(Entity entity) {
    }

    @Override
    public void notifyEntityRemoved(Entity entity) {
    }

    public void releaseGlLists() {
    }

    @Override
    public void doGlobalEvent(int type, BlockPos pos, int data) {
        switch (type) {
            case 1013:
            case 1018:
                if (this.minecraft.getCamera() != null) {
                    double d = pos.getX() - this.minecraft.getCamera().x;
                    double e = pos.getY() - this.minecraft.getCamera().y;
                    double f = pos.getZ() - this.minecraft.getCamera().z;
                    double g = Math.sqrt(d * d + e * e + f * f);
                    double h = this.minecraft.getCamera().x;
                    double i = this.minecraft.getCamera().y;
                    double j = this.minecraft.getCamera().z;
                    if (g > 0.0) {
                        h += d / g * 2.0;
                        i += e / g * 2.0;
                        j += f / g * 2.0;
                    }

                    if (type == 1013) {
                        this.world.playSound(h, i, j, "mob.wither.spawn", 1.0F, 1.0F, false);
                    } else {
                        this.world.playSound(h, i, j, "mob.enderdragon.end", 5.0F, 1.0F, false);
                    }
                }
        }
    }

    @Override
    public void doEvent(PlayerEntity source, int type, BlockPos pos, int data) {
        Random random = this.world.random;
        switch (type) {
            case 1000:
                this.world.playSound(pos, "random.click", 1.0F, 1.0F, false);
                break;
            case 1001:
                this.world.playSound(pos, "random.click", 1.0F, 1.2F, false);
                break;
            case 1002:
                this.world.playSound(pos, "random.bow", 1.0F, 1.2F, false);
                break;
            case 1003:
                this.world.playSound(pos, "random.door_open", 1.0F, this.world.random.nextFloat() * 0.1F + 0.9F, false);
                break;
            case 1004:
                this.world.playSound(pos, "random.fizz", 0.5F, 2.6F + (random.nextFloat() - random.nextFloat()) * 0.8F, false);
                break;
            case 1005:
                if (Item.byId(data) instanceof MusicDiscItem) {
                    this.world.playRecordMusic(pos, "records." + ((MusicDiscItem)Item.byId(data)).record);
                } else {
                    this.world.playRecordMusic(pos, null);
                }
                break;
            case 1006:
                this.world.playSound(pos, "random.door_close", 1.0F, this.world.random.nextFloat() * 0.1F + 0.9F, false);
                break;
            case 1007:
                this.world.playSound(pos, "mob.ghast.charge", 10.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F, false);
                break;
            case 1008:
                this.world.playSound(pos, "mob.ghast.fireball", 10.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F, false);
                break;
            case 1009:
                this.world.playSound(pos, "mob.ghast.fireball", 2.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F, false);
                break;
            case 1010:
                this.world.playSound(pos, "mob.zombie.wood", 2.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F, false);
                break;
            case 1011:
                this.world.playSound(pos, "mob.zombie.metal", 2.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F, false);
                break;
            case 1012:
                this.world.playSound(pos, "mob.zombie.woodbreak", 2.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F, false);
                break;
            case 1014:
                this.world.playSound(pos, "mob.wither.shoot", 2.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F, false);
                break;
            case 1015:
                this.world.playSound(pos, "mob.bat.takeoff", 0.05F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F, false);
                break;
            case 1016:
                this.world.playSound(pos, "mob.zombie.infect", 2.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F, false);
                break;
            case 1017:
                this.world.playSound(pos, "mob.zombie.unfect", 2.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F, false);
                break;
            case 1020:
                this.world.playSound(pos, "random.anvil_break", 1.0F, this.world.random.nextFloat() * 0.1F + 0.9F, false);
                break;
            case 1021:
                this.world.playSound(pos, "random.anvil_use", 1.0F, this.world.random.nextFloat() * 0.1F + 0.9F, false);
                break;
            case 1022:
                this.world.playSound(pos, "random.anvil_land", 0.3F, this.world.random.nextFloat() * 0.1F + 0.9F, false);
                break;
            case 2000:
                int i = data % 3 - 1;
                int j = data / 3 % 3 - 1;
                double d = pos.getX() + i * 0.6 + 0.5;
                double e = pos.getY() + 0.5;
                double f = pos.getZ() + j * 0.6 + 0.5;

                for (int k = 0; k < 10; k++) {
                    double g = random.nextDouble() * 0.2 + 0.01;
                    double h = d + i * 0.01 + (random.nextDouble() - 0.5) * j * 0.5;
                    double l = e + (random.nextDouble() - 0.5) * 0.5;
                    double m = f + j * 0.01 + (random.nextDouble() - 0.5) * i * 0.5;
                    double n = i * g + random.nextGaussian() * 0.01;
                    double o = -0.03 + random.nextGaussian() * 0.01;
                    double p = j * g + random.nextGaussian() * 0.01;
                    this.addParticle(ParticleType.SMOKE_NORMAL, h, l, m, n, o, p);
                }
                break;
            case 2001:
                Block block = Block.byId(data & 4095);
                if (block.getMaterial() != Material.AIR) {
                    this.minecraft
                        .getSoundManager()
                        .play(
                            new SimpleSoundInstance(
                                new Identifier(block.sounds.getBreakSound()),
                                (block.sounds.getVolume() + 1.0F) / 2.0F,
                                block.sounds.getPitch() * 0.8F,
                                pos.getX() + 0.5F,
                                pos.getY() + 0.5F,
                                pos.getZ() + 0.5F
                            )
                        );
                }

                this.minecraft.particleManager.addBlockMiningParticles(pos, block.getStateFromMetadata(data >> 12 & 0xFF));
                break;
            case 2002:
                double v = pos.getX();
                double w = pos.getY();
                double x = pos.getZ();

                for (int y = 0; y < 8; y++) {
                    this.addParticle(
                        ParticleType.ITEM_CRACK,
                        v,
                        w,
                        x,
                        random.nextGaussian() * 0.15,
                        random.nextDouble() * 0.2,
                        random.nextGaussian() * 0.15,
                        Item.getId(Items.POTION),
                        data
                    );
                }

                int z = Items.POTION.getPotionColor(data);
                float aa = (z >> 16 & 0xFF) / 255.0F;
                float ab = (z >> 8 & 0xFF) / 255.0F;
                float ac = (z >> 0 & 0xFF) / 255.0F;
                ParticleType particleType = ParticleType.SPELL;
                if (Items.POTION.hasInstantPotionEffect(data)) {
                    particleType = ParticleType.SPELL_INSTANT;
                }

                for (int ad = 0; ad < 100; ad++) {
                    double ae = random.nextDouble() * 4.0;
                    double af = random.nextDouble() * Math.PI * 2.0;
                    double ag = Math.cos(af) * ae;
                    double ah = 0.01 + random.nextDouble() * 0.5;
                    double ai = Math.sin(af) * ae;
                    Particle particle = this.tryAddParticle(
                        particleType.getId(), particleType.ignoreDistance(), v + ag * 0.1, w + 0.3, x + ai * 0.1, ag, ah, ai
                    );
                    if (particle != null) {
                        float aj = 0.75F + random.nextFloat() * 0.25F;
                        particle.setColor(aa * aj, ab * aj, ac * aj);
                        particle.multiplyVelocity((float)ae);
                    }
                }

                this.world.playSound(pos, "game.potion.smash", 1.0F, this.world.random.nextFloat() * 0.1F + 0.9F, false);
                break;
            case 2003:
                double q = pos.getX() + 0.5;
                double r = pos.getY();
                double s = pos.getZ() + 0.5;

                for (int t = 0; t < 8; t++) {
                    this.addParticle(
                        ParticleType.ITEM_CRACK,
                        q,
                        r,
                        s,
                        random.nextGaussian() * 0.15,
                        random.nextDouble() * 0.2,
                        random.nextGaussian() * 0.15,
                        Item.getId(Items.ENDER_EYE)
                    );
                }

                for (double u = 0.0; u < Math.PI * 2; u += Math.PI / 20) {
                    this.addParticle(ParticleType.PORTAL, q + Math.cos(u) * 5.0, r - 0.4, s + Math.sin(u) * 5.0, Math.cos(u) * -5.0, 0.0, Math.sin(u) * -5.0);
                    this.addParticle(ParticleType.PORTAL, q + Math.cos(u) * 5.0, r - 0.4, s + Math.sin(u) * 5.0, Math.cos(u) * -7.0, 0.0, Math.sin(u) * -7.0);
                }
                break;
            case 2004:
                for (int ak = 0; ak < 20; ak++) {
                    double al = pos.getX() + 0.5 + (this.world.random.nextFloat() - 0.5) * 2.0;
                    double am = pos.getY() + 0.5 + (this.world.random.nextFloat() - 0.5) * 2.0;
                    double an = pos.getZ() + 0.5 + (this.world.random.nextFloat() - 0.5) * 2.0;
                    this.world.addParticle(ParticleType.SMOKE_NORMAL, al, am, an, 0.0, 0.0, 0.0);
                    this.world.addParticle(ParticleType.FLAME, al, am, an, 0.0, 0.0, 0.0);
                }
                break;
            case 2005:
                DyeItem.spawnParticles(this.world, pos, data);
        }
    }

    @Override
    public void updateBlockMiningProgress(int id, BlockPos pos, int progress) {
        if (progress >= 0 && progress < 10) {
            BlockMiningProgress blockMiningProgress = this.miningProgress.get(id);
            if (blockMiningProgress == null
                || blockMiningProgress.getPos().getX() != pos.getX()
                || blockMiningProgress.getPos().getY() != pos.getY()
                || blockMiningProgress.getPos().getZ() != pos.getZ()) {
                blockMiningProgress = new BlockMiningProgress(id, pos);
                this.miningProgress.put(id, blockMiningProgress);
            }

            blockMiningProgress.setProgress(progress);
            blockMiningProgress.setLastUpdateTick(this.ticks);
        } else {
            this.miningProgress.remove(id);
        }
    }

    public void onViewChanged() {
        this.viewChanged = true;
    }

    public void updateGlobalBlockEntities(Collection<BlockEntity> remove, Collection<BlockEntity> add) {
        synchronized (this.globalBlockEntities) {
            this.globalBlockEntities.removeAll(remove);
            this.globalBlockEntities.addAll(add);
        }
    }

    class RenderChunkInfo {
        final RenderChunk chunk;
        final Direction sourceDir;
        final Set<Direction> culling = EnumSet.noneOf(Direction.class);
        final int step;

        private RenderChunkInfo(RenderChunk chunk, Direction sourceDir, int step) {
            this.chunk = chunk;
            this.sourceDir = sourceDir;
            this.step = step;
        }
    }
}
