package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.block.state.StateDefinition;
import net.minecraft.block.state.property.BooleanProperty;
import net.minecraft.block.state.property.DirectionProperty;
import net.minecraft.block.state.property.EnumProperty;
import net.minecraft.block.state.property.StringSerializable;
import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.locale.I18n;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.HitResult;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.ornithemc.feather.constants.SetBlockFlags;

public class DoorBlock extends Block {
    public static final DirectionProperty FACING = DirectionProperty.of("facing", Direction.Plane.HORIZONTAL);
    public static final BooleanProperty OPEN = BooleanProperty.of("open");
    public static final EnumProperty<DoorBlock.Hinge> HINGE = EnumProperty.of("hinge", DoorBlock.Hinge.class);
    public static final BooleanProperty POWERED = BooleanProperty.of("powered");
    public static final EnumProperty<DoorBlock.Half> HALF = EnumProperty.of("half", DoorBlock.Half.class);

    protected DoorBlock(Material material) {
        super(material);
        this.setDefaultState(
            this.stateDefinition
                .any()
                .set(FACING, Direction.NORTH)
                .set(OPEN, false)
                .set(HINGE, DoorBlock.Hinge.LEFT)
                .set(POWERED, false)
                .set(HALF, DoorBlock.Half.LOWER)
        );
    }

    @Override
    public String getName() {
        return I18n.translate((this.getTranslationKey() + ".name").replaceAll("tile", "item"));
    }

    @Override
    public boolean isSolidRender() {
        return false;
    }

    @Override
    public boolean canWalkThrough(WorldView world, BlockPos pos) {
        return isOpen(getCombinedMetadata(world, pos));
    }

    @Override
    public boolean isCube() {
        return false;
    }

    @Override
    public Box getOutlineShape(World world, BlockPos pos) {
        this.updateShape(world, pos);
        return super.getOutlineShape(world, pos);
    }

    @Override
    public Box getCollisionShape(World world, BlockPos pos, BlockState state) {
        this.updateShape(world, pos);
        return super.getCollisionShape(world, pos, state);
    }

    @Override
    public void updateShape(WorldView world, BlockPos pos) {
        this.updateShape(getCombinedMetadata(world, pos));
    }

    private void updateShape(int metadata) {
        float f = 0.1875F;
        this.setShape(0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 1.0F);
        Direction direction = getFacing(metadata);
        boolean bl = isOpen(metadata);
        boolean bl2 = isRightHinge(metadata);
        if (bl) {
            if (direction == Direction.EAST) {
                if (!bl2) {
                    this.setShape(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, f);
                } else {
                    this.setShape(0.0F, 0.0F, 1.0F - f, 1.0F, 1.0F, 1.0F);
                }
            } else if (direction == Direction.SOUTH) {
                if (!bl2) {
                    this.setShape(1.0F - f, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
                } else {
                    this.setShape(0.0F, 0.0F, 0.0F, f, 1.0F, 1.0F);
                }
            } else if (direction == Direction.WEST) {
                if (!bl2) {
                    this.setShape(0.0F, 0.0F, 1.0F - f, 1.0F, 1.0F, 1.0F);
                } else {
                    this.setShape(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, f);
                }
            } else if (direction == Direction.NORTH) {
                if (!bl2) {
                    this.setShape(0.0F, 0.0F, 0.0F, f, 1.0F, 1.0F);
                } else {
                    this.setShape(1.0F - f, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
                }
            }
        } else if (direction == Direction.EAST) {
            this.setShape(0.0F, 0.0F, 0.0F, f, 1.0F, 1.0F);
        } else if (direction == Direction.SOUTH) {
            this.setShape(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, f);
        } else if (direction == Direction.WEST) {
            this.setShape(1.0F - f, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        } else if (direction == Direction.NORTH) {
            this.setShape(0.0F, 0.0F, 1.0F - f, 1.0F, 1.0F, 1.0F);
        }
    }

    @Override
    public boolean use(World world, BlockPos pos, BlockState state, PlayerEntity player, Direction face, float faceX, float faceY, float faceZ) {
        if (this.material == Material.IRON) {
            return true;
        }

        BlockPos blockPos = state.get(HALF) == DoorBlock.Half.LOWER ? pos : pos.down();
        BlockState blockState = pos.equals(blockPos) ? state : world.getBlockState(blockPos);
        if (blockState.getBlock() != this) {
            return false;
        }

        state = blockState.cycle(OPEN);
        world.setBlockState(blockPos, state, SetBlockFlags.NOTIFY_LISTENERS);
        world.notifyRegionChanged(blockPos, pos);
        world.doEvent(player, state.get(OPEN) ? 1003 : 1006, pos, 0);
        return true;
    }

    public void updateOpenState(World world, BlockPos pos, boolean open) {
        BlockState blockState = world.getBlockState(pos);
        if (blockState.getBlock() == this) {
            BlockPos blockPos = blockState.get(HALF) == DoorBlock.Half.LOWER ? pos : pos.down();
            BlockState blockState2 = pos == blockPos ? blockState : world.getBlockState(blockPos);
            if (blockState2.getBlock() == this && blockState2.get(OPEN) != open) {
                world.setBlockState(blockPos, blockState2.set(OPEN, open), SetBlockFlags.NOTIFY_LISTENERS);
                world.notifyRegionChanged(blockPos, pos);
                world.doEvent(null, open ? 1003 : 1006, pos, 0);
            }
        }
    }

    @Override
    public void neighborChanged(World world, BlockPos pos, BlockState state, Block neighborBlock) {
        if (state.get(HALF) == DoorBlock.Half.UPPER) {
            BlockPos blockPos = pos.down();
            BlockState blockState = world.getBlockState(blockPos);
            if (blockState.getBlock() != this) {
                world.removeBlock(pos);
            } else if (neighborBlock != this) {
                this.neighborChanged(world, blockPos, blockState, neighborBlock);
            }
        } else {
            boolean bl = false;
            BlockPos blockPos2 = pos.up();
            BlockState blockState2 = world.getBlockState(blockPos2);
            if (blockState2.getBlock() != this) {
                world.removeBlock(pos);
                bl = true;
            }

            if (!World.hasSolidTop(world, pos.down())) {
                world.removeBlock(pos);
                bl = true;
                if (blockState2.getBlock() == this) {
                    world.removeBlock(blockPos2);
                }
            }

            if (bl) {
                if (!world.isClient) {
                    this.dropItems(world, pos, state, 0);
                }
            } else {
                boolean bl2 = world.hasNeighborSignal(pos) || world.hasNeighborSignal(blockPos2);
                if ((bl2 || neighborBlock.isSignalSource()) && neighborBlock != this && bl2 != blockState2.get(POWERED)) {
                    world.setBlockState(blockPos2, blockState2.set(POWERED, bl2), SetBlockFlags.NOTIFY_LISTENERS);
                    if (bl2 != state.get(OPEN)) {
                        world.setBlockState(pos, state.set(OPEN, bl2), SetBlockFlags.NOTIFY_LISTENERS);
                        world.notifyRegionChanged(pos, pos);
                        world.doEvent(null, bl2 ? 1003 : 1006, pos, 0);
                    }
                }
            }
        }
    }

    @Override
    public Item getDropItem(BlockState state, Random random, int fortuneLevel) {
        return state.get(HALF) == DoorBlock.Half.UPPER ? null : this.getItem();
    }

    @Override
    public HitResult rayTrace(World world, BlockPos pos, Vec3d start, Vec3d end) {
        this.updateShape(world, pos);
        return super.rayTrace(world, pos, start, end);
    }

    @Override
    public boolean canBePlaced(World world, BlockPos pos) {
        return pos.getY() >= 255 ? false : World.hasSolidTop(world, pos.down()) && super.canBePlaced(world, pos) && super.canBePlaced(world, pos.up());
    }

    @Override
    public int getPistonMoveBehavior() {
        return 1;
    }

    public static int getCombinedMetadata(WorldView world, BlockPos pos) {
        BlockState blockState = world.getBlockState(pos);
        int i = blockState.getBlock().getMetadataFromState(blockState);
        boolean bl = isUpperHalf(i);
        BlockState blockState2 = world.getBlockState(pos.down());
        int j = blockState2.getBlock().getMetadataFromState(blockState2);
        int k = bl ? j : i;
        BlockState blockState3 = world.getBlockState(pos.up());
        int l = blockState3.getBlock().getMetadataFromState(blockState3);
        int m = bl ? i : l;
        boolean bl2 = (m & 1) != 0;
        boolean bl3 = (m & 2) != 0;
        return getLowerHalfMetadata(k) | (bl ? 8 : 0) | (bl2 ? 16 : 0) | (bl3 ? 32 : 0);
    }

    @Override
    public Item getPickItem(World world, BlockPos pos) {
        return this.getItem();
    }

    private Item getItem() {
        if (this == Blocks.IRON_DOOR) {
            return Items.IRON_DOOR;
        } else if (this == Blocks.SPRUCE_DOOR) {
            return Items.SPRUCE_DOOR;
        } else if (this == Blocks.BIRCH_DOOR) {
            return Items.BIRCH_DOOR;
        } else if (this == Blocks.JUNGLE_DOOR) {
            return Items.JUNGLE_DOOR;
        } else if (this == Blocks.ACACIA_DOOR) {
            return Items.ACACIA_DOOR;
        } else {
            return this == Blocks.DARK_OAK_DOOR ? Items.DARK_OAK_DOOR : Items.WOODEN_DOOR;
        }
    }

    @Override
    public void beforeMinedByPlayer(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        BlockPos blockPos = pos.down();
        if (player.abilities.creativeMode && state.get(HALF) == DoorBlock.Half.UPPER && world.getBlockState(blockPos).getBlock() == this) {
            world.removeBlock(blockPos);
        }
    }

    @Override
    public BlockLayer getRenderLayer() {
        return BlockLayer.CUTOUT;
    }

    @Override
    public BlockState resolveVirtualProperties(BlockState state, WorldView world, BlockPos pos) {
        if (state.get(HALF) == DoorBlock.Half.LOWER) {
            BlockState blockState = world.getBlockState(pos.up());
            if (blockState.getBlock() == this) {
                state = state.set(HINGE, blockState.get(HINGE)).set(POWERED, blockState.get(POWERED));
            }
        } else {
            BlockState blockState2 = world.getBlockState(pos.down());
            if (blockState2.getBlock() == this) {
                state = state.set(FACING, blockState2.get(FACING)).set(OPEN, blockState2.get(OPEN));
            }
        }

        return state;
    }

    @Override
    public BlockState getStateFromMetadata(int metadata) {
        return (metadata & 8) > 0
            ? this.defaultState()
                .set(HALF, DoorBlock.Half.UPPER)
                .set(HINGE, (metadata & 1) > 0 ? DoorBlock.Hinge.RIGHT : DoorBlock.Hinge.LEFT)
                .set(POWERED, (metadata & 2) > 0)
            : this.defaultState()
                .set(HALF, DoorBlock.Half.LOWER)
                .set(FACING, Direction.byIdHorizontal(metadata & 3).counterClockwiseY())
                .set(OPEN, (metadata & 4) > 0);
    }

    @Override
    public int getMetadataFromState(BlockState state) {
        int i = 0;
        if (state.get(HALF) == DoorBlock.Half.UPPER) {
            i |= 8;
            if (state.get(HINGE) == DoorBlock.Hinge.RIGHT) {
                i |= 1;
            }

            if (state.get(POWERED)) {
                i |= 2;
            }
        } else {
            i |= state.get(FACING).clockwiseY().getIdHorizontal();
            if (state.get(OPEN)) {
                i |= 4;
            }
        }

        return i;
    }

    protected static int getLowerHalfMetadata(int metadata) {
        return metadata & 7;
    }

    public static boolean isOpen(WorldView world, BlockPos pos) {
        return isOpen(getCombinedMetadata(world, pos));
    }

    public static Direction getFacing(WorldView world, BlockPos pos) {
        return getFacing(getCombinedMetadata(world, pos));
    }

    public static Direction getFacing(int metadata) {
        return Direction.byIdHorizontal(metadata & 3).counterClockwiseY();
    }

    protected static boolean isOpen(int metadata) {
        return (metadata & 4) != 0;
    }

    protected static boolean isUpperHalf(int metadata) {
        return (metadata & 8) != 0;
    }

    protected static boolean isRightHinge(int metadata) {
        return (metadata & 16) != 0;
    }

    @Override
    protected StateDefinition createStateDefinition() {
        return new StateDefinition(this, HALF, FACING, OPEN, HINGE, POWERED);
    }

    public enum Half implements StringSerializable {
        UPPER,
        LOWER;

        @Override
        public String toString() {
            return this.getSerializedName();
        }

        @Override
        public String getSerializedName() {
            return this == UPPER ? "upper" : "lower";
        }
    }

    public enum Hinge implements StringSerializable {
        LEFT,
        RIGHT;

        @Override
        public String toString() {
            return this.getSerializedName();
        }

        @Override
        public String getSerializedName() {
            return this == LEFT ? "left" : "right";
        }
    }
}
