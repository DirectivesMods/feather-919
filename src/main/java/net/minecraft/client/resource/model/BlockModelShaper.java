package net.minecraft.client.resource.model;

import com.google.common.collect.Maps;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.block.AbstractLeavesBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CactusBlock;
import net.minecraft.block.ColoredBlock;
import net.minecraft.block.CommandBlock;
import net.minecraft.block.DirtBlock;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.DoublePlantBlock;
import net.minecraft.block.DropperBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.FireBlock;
import net.minecraft.block.FlowerPotBlock;
import net.minecraft.block.HopperBlock;
import net.minecraft.block.InfestedBlock;
import net.minecraft.block.JukeboxBlock;
import net.minecraft.block.Leaves2Block;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.Log2Block;
import net.minecraft.block.LogBlock;
import net.minecraft.block.PlanksBlock;
import net.minecraft.block.PrismarineBlock;
import net.minecraft.block.QuartzBlock;
import net.minecraft.block.RedSandstoneBlock;
import net.minecraft.block.RedSandstoneSlabBlock;
import net.minecraft.block.RedstoneWireBlock;
import net.minecraft.block.SandBlock;
import net.minecraft.block.SandstoneBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.block.StoneBlock;
import net.minecraft.block.StoneSlabBlock;
import net.minecraft.block.StonebrickBlock;
import net.minecraft.block.SugarCaneBlock;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.block.TntBlock;
import net.minecraft.block.TripwireBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.property.Property;
import net.minecraft.client.render.model.block.BakedModel;
import net.minecraft.client.render.texture.TextureAtlasSprite;
import net.minecraft.util.math.Direction;

public class BlockModelShaper {
    private final Map<BlockState, BakedModel> bakedModels = Maps.newIdentityHashMap();
    private final BlockModelDefinitions modelDefinitions = new BlockModelDefinitions();
    private final ModelManager modelManager;

    public BlockModelShaper(ModelManager modelManager) {
        this.modelManager = modelManager;
        this.init();
    }

    public BlockModelDefinitions getModelDefinitions() {
        return this.modelDefinitions;
    }

    public TextureAtlasSprite getParticleIcon(BlockState state) {
        Block block = state.getBlock();
        BakedModel bakedModel = this.getModel(state);
        if (bakedModel == null || bakedModel == this.modelManager.getMissingModel()) {
            if (block == Blocks.WALL_SIGN
                || block == Blocks.STANDING_SIGN
                || block == Blocks.CHEST
                || block == Blocks.TRAPPED_CHEST
                || block == Blocks.STANDING_BANNER
                || block == Blocks.WALL_BANNER) {
                return this.modelManager.getBlocksAtlas().getSprite("minecraft:blocks/planks_oak");
            }

            if (block == Blocks.ENDER_CHEST) {
                return this.modelManager.getBlocksAtlas().getSprite("minecraft:blocks/obsidian");
            }

            if (block == Blocks.FLOWING_LAVA || block == Blocks.LAVA) {
                return this.modelManager.getBlocksAtlas().getSprite("minecraft:blocks/lava_still");
            }

            if (block == Blocks.FLOWING_WATER || block == Blocks.WATER) {
                return this.modelManager.getBlocksAtlas().getSprite("minecraft:blocks/water_still");
            }

            if (block == Blocks.SKULL) {
                return this.modelManager.getBlocksAtlas().getSprite("minecraft:blocks/soul_sand");
            }

            if (block == Blocks.BARRIER) {
                return this.modelManager.getBlocksAtlas().getSprite("minecraft:items/barrier");
            }
        }

        if (bakedModel == null) {
            bakedModel = this.modelManager.getMissingModel();
        }

        return bakedModel.getParticleIcon();
    }

    public BakedModel getModel(BlockState state) {
        BakedModel bakedModel = this.bakedModels.get(state);
        if (bakedModel == null) {
            bakedModel = this.modelManager.getMissingModel();
        }

        return bakedModel;
    }

    public ModelManager getModelManager() {
        return this.modelManager;
    }

    public void rebuildCache() {
        this.bakedModels.clear();

        for (Entry<BlockState, ModelIdentifier> entry : this.modelDefinitions.getModelLocations().entrySet()) {
            this.bakedModels.put(entry.getKey(), this.modelManager.getModel(entry.getValue()));
        }
    }

    public void registerModelProvider(Block block, BlockModelLocationProvider modelDefinitions) {
        this.modelDefinitions.registerModelProvider(block, modelDefinitions);
    }

    public void registerInvisible(Block... blocks) {
        this.modelDefinitions.registerInvisible(blocks);
    }

    private void init() {
        this.registerInvisible(
            Blocks.AIR,
            Blocks.FLOWING_WATER,
            Blocks.WATER,
            Blocks.FLOWING_LAVA,
            Blocks.LAVA,
            Blocks.MOVING_BLOCK,
            Blocks.CHEST,
            Blocks.ENDER_CHEST,
            Blocks.TRAPPED_CHEST,
            Blocks.STANDING_SIGN,
            Blocks.SKULL,
            Blocks.END_PORTAL,
            Blocks.BARRIER,
            Blocks.WALL_SIGN,
            Blocks.WALL_BANNER,
            Blocks.STANDING_BANNER
        );
        this.registerModelProvider(Blocks.STONE, new VariantModelLocationProvider.Builder().setProperty(StoneBlock.VARIANT).build());
        this.registerModelProvider(Blocks.PRISMARINE, new VariantModelLocationProvider.Builder().setProperty(PrismarineBlock.VARIANT).build());
        this.registerModelProvider(
            Blocks.LEAVES,
            new VariantModelLocationProvider.Builder()
                .setProperty(LeavesBlock.VARIANT)
                .setSuffix("_leaves")
                .setUnusedProperties(AbstractLeavesBlock.CHECK_DECAY, AbstractLeavesBlock.DECAYABLE)
                .build()
        );
        this.registerModelProvider(
            Blocks.LEAVES2,
            new VariantModelLocationProvider.Builder()
                .setProperty(Leaves2Block.VARIANT)
                .setSuffix("_leaves")
                .setUnusedProperties(AbstractLeavesBlock.CHECK_DECAY, AbstractLeavesBlock.DECAYABLE)
                .build()
        );
        this.registerModelProvider(Blocks.CACTUS, new VariantModelLocationProvider.Builder().setUnusedProperties(CactusBlock.AGE).build());
        this.registerModelProvider(Blocks.REEDS, new VariantModelLocationProvider.Builder().setUnusedProperties(SugarCaneBlock.AGE).build());
        this.registerModelProvider(Blocks.JUKEBOX, new VariantModelLocationProvider.Builder().setUnusedProperties(JukeboxBlock.HAS_RECORD).build());
        this.registerModelProvider(Blocks.COMMAND_BLOCK, new VariantModelLocationProvider.Builder().setUnusedProperties(CommandBlock.TRIGGERED).build());
        this.registerModelProvider(
            Blocks.COBBLESTONE_WALL, new VariantModelLocationProvider.Builder().setProperty(WallBlock.VARIANT).setSuffix("_wall").build()
        );
        this.registerModelProvider(
            Blocks.DOUBLE_PLANT,
            new VariantModelLocationProvider.Builder().setProperty(DoublePlantBlock.VARIANT).setUnusedProperties(DoublePlantBlock.FACING).build()
        );
        this.registerModelProvider(Blocks.FENCE_GATE, new VariantModelLocationProvider.Builder().setUnusedProperties(FenceGateBlock.POWERED).build());
        this.registerModelProvider(Blocks.SPRUCE_FENCE_GATE, new VariantModelLocationProvider.Builder().setUnusedProperties(FenceGateBlock.POWERED).build());
        this.registerModelProvider(Blocks.BIRCH_FENCE_GATE, new VariantModelLocationProvider.Builder().setUnusedProperties(FenceGateBlock.POWERED).build());
        this.registerModelProvider(Blocks.JUNGLE_FENCE_GATE, new VariantModelLocationProvider.Builder().setUnusedProperties(FenceGateBlock.POWERED).build());
        this.registerModelProvider(Blocks.DARK_OAK_FENCE_GATE, new VariantModelLocationProvider.Builder().setUnusedProperties(FenceGateBlock.POWERED).build());
        this.registerModelProvider(Blocks.ACACIA_FENCE_GATE, new VariantModelLocationProvider.Builder().setUnusedProperties(FenceGateBlock.POWERED).build());
        this.registerModelProvider(
            Blocks.TRIPWIRE, new VariantModelLocationProvider.Builder().setUnusedProperties(TripwireBlock.DISARMED, TripwireBlock.POWERED).build()
        );
        this.registerModelProvider(
            Blocks.DOUBLE_WOODEN_SLAB, new VariantModelLocationProvider.Builder().setProperty(PlanksBlock.VARIANT).setSuffix("_double_slab").build()
        );
        this.registerModelProvider(Blocks.WOODEN_SLAB, new VariantModelLocationProvider.Builder().setProperty(PlanksBlock.VARIANT).setSuffix("_slab").build());
        this.registerModelProvider(Blocks.TNT, new VariantModelLocationProvider.Builder().setUnusedProperties(TntBlock.EXPLODE).build());
        this.registerModelProvider(Blocks.FIRE, new VariantModelLocationProvider.Builder().setUnusedProperties(FireBlock.AGE).build());
        this.registerModelProvider(Blocks.REDSTONE_WIRE, new VariantModelLocationProvider.Builder().setUnusedProperties(RedstoneWireBlock.POWER).build());
        this.registerModelProvider(Blocks.WOODEN_DOOR, new VariantModelLocationProvider.Builder().setUnusedProperties(DoorBlock.POWERED).build());
        this.registerModelProvider(Blocks.SPRUCE_DOOR, new VariantModelLocationProvider.Builder().setUnusedProperties(DoorBlock.POWERED).build());
        this.registerModelProvider(Blocks.BIRCH_DOOR, new VariantModelLocationProvider.Builder().setUnusedProperties(DoorBlock.POWERED).build());
        this.registerModelProvider(Blocks.JUNGLE_DOOR, new VariantModelLocationProvider.Builder().setUnusedProperties(DoorBlock.POWERED).build());
        this.registerModelProvider(Blocks.ACACIA_DOOR, new VariantModelLocationProvider.Builder().setUnusedProperties(DoorBlock.POWERED).build());
        this.registerModelProvider(Blocks.DARK_OAK_DOOR, new VariantModelLocationProvider.Builder().setUnusedProperties(DoorBlock.POWERED).build());
        this.registerModelProvider(Blocks.IRON_DOOR, new VariantModelLocationProvider.Builder().setUnusedProperties(DoorBlock.POWERED).build());
        this.registerModelProvider(Blocks.WOOL, new VariantModelLocationProvider.Builder().setProperty(ColoredBlock.COLOR).setSuffix("_wool").build());
        this.registerModelProvider(Blocks.CARPET, new VariantModelLocationProvider.Builder().setProperty(ColoredBlock.COLOR).setSuffix("_carpet").build());
        this.registerModelProvider(
            Blocks.STAINED_HARDENED_CLAY,
            new VariantModelLocationProvider.Builder().setProperty(ColoredBlock.COLOR).setSuffix("_stained_hardened_clay").build()
        );
        this.registerModelProvider(
            Blocks.STAINED_GLASS_PANE, new VariantModelLocationProvider.Builder().setProperty(ColoredBlock.COLOR).setSuffix("_stained_glass_pane").build()
        );
        this.registerModelProvider(
            Blocks.STAINED_GLASS, new VariantModelLocationProvider.Builder().setProperty(ColoredBlock.COLOR).setSuffix("_stained_glass").build()
        );
        this.registerModelProvider(Blocks.SANDSTONE, new VariantModelLocationProvider.Builder().setProperty(SandstoneBlock.TYPE).build());
        this.registerModelProvider(Blocks.RED_SANDSTONE, new VariantModelLocationProvider.Builder().setProperty(RedSandstoneBlock.TYPE).build());
        this.registerModelProvider(Blocks.TALLGRASS, new VariantModelLocationProvider.Builder().setProperty(TallPlantBlock.TYPE).build());
        this.registerModelProvider(Blocks.BED, new VariantModelLocationProvider.Builder().setUnusedProperties(BedBlock.OCCUPIED).build());
        this.registerModelProvider(Blocks.YELLOW_FLOWER, new VariantModelLocationProvider.Builder().setProperty(Blocks.YELLOW_FLOWER.getTypeProperty()).build());
        this.registerModelProvider(Blocks.RED_FLOWER, new VariantModelLocationProvider.Builder().setProperty(Blocks.RED_FLOWER.getTypeProperty()).build());
        this.registerModelProvider(Blocks.STONE_SLAB, new VariantModelLocationProvider.Builder().setProperty(StoneSlabBlock.VARIANT).setSuffix("_slab").build());
        this.registerModelProvider(
            Blocks.RED_SANDSTONE_SLAB, new VariantModelLocationProvider.Builder().setProperty(RedSandstoneSlabBlock.VARIANT).setSuffix("_slab").build()
        );
        this.registerModelProvider(
            Blocks.MONSTER_EGG, new VariantModelLocationProvider.Builder().setProperty(InfestedBlock.VARIANT).setSuffix("_monster_egg").build()
        );
        this.registerModelProvider(Blocks.STONE_BRICKS, new VariantModelLocationProvider.Builder().setProperty(StonebrickBlock.VARIANT).build());
        this.registerModelProvider(Blocks.DISPENSER, new VariantModelLocationProvider.Builder().setUnusedProperties(DispenserBlock.TRIGGERED).build());
        this.registerModelProvider(Blocks.DROPPER, new VariantModelLocationProvider.Builder().setUnusedProperties(DropperBlock.TRIGGERED).build());
        this.registerModelProvider(Blocks.LOG, new VariantModelLocationProvider.Builder().setProperty(LogBlock.VARIANT).setSuffix("_log").build());
        this.registerModelProvider(Blocks.LOG2, new VariantModelLocationProvider.Builder().setProperty(Log2Block.VARIANT).setSuffix("_log").build());
        this.registerModelProvider(Blocks.PLANKS, new VariantModelLocationProvider.Builder().setProperty(PlanksBlock.VARIANT).setSuffix("_planks").build());
        this.registerModelProvider(Blocks.SAPLING, new VariantModelLocationProvider.Builder().setProperty(SaplingBlock.TYPE).setSuffix("_sapling").build());
        this.registerModelProvider(Blocks.SAND, new VariantModelLocationProvider.Builder().setProperty(SandBlock.VARIANT).build());
        this.registerModelProvider(Blocks.HOPPER, new VariantModelLocationProvider.Builder().setUnusedProperties(HopperBlock.ENABLED).build());
        this.registerModelProvider(Blocks.FLOWER_POT, new VariantModelLocationProvider.Builder().setUnusedProperties(FlowerPotBlock.LEGACY_DATA).build());
        this.registerModelProvider(Blocks.QUARTZ_BLOCK, new SimpleModelLocationProvider() {
            @Override
            protected ModelIdentifier getModelLocation(BlockState state) {
                QuartzBlock.Variant variant = state.get(QuartzBlock.VARIANT);
                switch (variant) {
                    case DEFAULT:
                    default:
                        return new ModelIdentifier("quartz_block", "normal");
                    case CHISELED:
                        return new ModelIdentifier("chiseled_quartz_block", "normal");
                    case LINES_Y:
                        return new ModelIdentifier("quartz_column", "axis=y");
                    case LINES_X:
                        return new ModelIdentifier("quartz_column", "axis=x");
                    case LINES_Z:
                        return new ModelIdentifier("quartz_column", "axis=z");
                }
            }
        });
        this.registerModelProvider(Blocks.DEADBUSH, new SimpleModelLocationProvider() {
            @Override
            protected ModelIdentifier getModelLocation(BlockState state) {
                return new ModelIdentifier("dead_bush", "normal");
            }
        });
        this.registerModelProvider(Blocks.PUMPKIN_STEM, new SimpleModelLocationProvider() {
            @Override
            protected ModelIdentifier getModelLocation(BlockState state) {
                Map<Property, Comparable> map = Maps.newLinkedHashMap(state.values());
                if (state.get(StemBlock.FACING) != Direction.UP) {
                    map.remove(StemBlock.AGE);
                }

                return new ModelIdentifier(Block.REGISTRY.getKey(state.getBlock()), this.propertiesAsString(map));
            }
        });
        this.registerModelProvider(Blocks.MELON_STEM, new SimpleModelLocationProvider() {
            @Override
            protected ModelIdentifier getModelLocation(BlockState state) {
                Map<Property, Comparable> map = Maps.newLinkedHashMap(state.values());
                if (state.get(StemBlock.FACING) != Direction.UP) {
                    map.remove(StemBlock.AGE);
                }

                return new ModelIdentifier(Block.REGISTRY.getKey(state.getBlock()), this.propertiesAsString(map));
            }
        });
        this.registerModelProvider(Blocks.DIRT, new SimpleModelLocationProvider() {
            @Override
            protected ModelIdentifier getModelLocation(BlockState state) {
                Map<Property, Comparable> map = Maps.newLinkedHashMap(state.values());
                String string = DirtBlock.VARIANT.getName((DirtBlock.Variant)map.remove(DirtBlock.VARIANT));
                if (DirtBlock.Variant.PODZOL != state.get(DirtBlock.VARIANT)) {
                    map.remove(DirtBlock.SNOWY);
                }

                return new ModelIdentifier(string, this.propertiesAsString(map));
            }
        });
        this.registerModelProvider(Blocks.DOUBLE_STONE_SLAB, new SimpleModelLocationProvider() {
            @Override
            protected ModelIdentifier getModelLocation(BlockState state) {
                Map<Property, Comparable> map = Maps.newLinkedHashMap(state.values());
                String string = StoneSlabBlock.VARIANT.getName((StoneSlabBlock.Variant)map.remove(StoneSlabBlock.VARIANT));
                map.remove(StoneSlabBlock.SEAMLESS);
                String string2 = state.get(StoneSlabBlock.SEAMLESS) ? "all" : "normal";
                return new ModelIdentifier(string + "_double_slab", string2);
            }
        });
        this.registerModelProvider(Blocks.DOUBLE_RED_SANDSTONE_SLAB, new SimpleModelLocationProvider() {
            @Override
            protected ModelIdentifier getModelLocation(BlockState state) {
                Map<Property, Comparable> map = Maps.newLinkedHashMap(state.values());
                String string = RedSandstoneSlabBlock.VARIANT.getName((RedSandstoneSlabBlock.Variant)map.remove(RedSandstoneSlabBlock.VARIANT));
                map.remove(StoneSlabBlock.SEAMLESS);
                String string2 = state.get(RedSandstoneSlabBlock.SEAMLESS) ? "all" : "normal";
                return new ModelIdentifier(string + "_double_slab", string2);
            }
        });
    }
}
