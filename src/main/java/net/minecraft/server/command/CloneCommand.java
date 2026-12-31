package net.minecraft.server.command;

import com.google.common.collect.Lists;
import java.util.LinkedList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.state.BlockState;
import net.minecraft.inventory.Inventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.server.world.ScheduledTick;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBox;
import net.ornithemc.feather.constants.SetBlockFlags;

public class CloneCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "clone";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.clone.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 9) {
            throw new IncorrectUsageException("commands.clone.usage");
        }

        source.addResult(CommandResults.Type.AFFECTED_BLOCKS, 0);
        BlockPos blockPos = parseBlockPos(source, args, 0, false);
        BlockPos blockPos2 = parseBlockPos(source, args, 3, false);
        BlockPos blockPos3 = parseBlockPos(source, args, 6, false);
        StructureBox structureBox = new StructureBox(blockPos, blockPos2);
        StructureBox structureBox2 = new StructureBox(blockPos3, blockPos3.add(structureBox.getDiagonal()));
        int i = structureBox.getSpanX() * structureBox.getSpanY() * structureBox.getSpanZ();
        if (i > 32768) {
            throw new CommandException("commands.clone.tooManyBlocks", i, 32768);
        }

        boolean bl = false;
        Block block = null;
        int j = -1;
        if ((args.length < 11 || !args[10].equals("force") && !args[10].equals("move")) && structureBox.intersects(structureBox2)) {
            throw new CommandException("commands.clone.noOverlap");
        }

        if (args.length >= 11 && args[10].equals("move")) {
            bl = true;
        }

        if (structureBox.minY >= 0 && structureBox.maxY < 256 && structureBox2.minY >= 0 && structureBox2.maxY < 256) {
            World world = source.getCommandSourceWorld();
            if (world.isAreaLoaded(structureBox) && world.isAreaLoaded(structureBox2)) {
                boolean bl2 = false;
                if (args.length >= 10) {
                    if (args[9].equals("masked")) {
                        bl2 = true;
                    } else if (args[9].equals("filtered")) {
                        if (args.length < 12) {
                            throw new IncorrectUsageException("commands.clone.usage");
                        }

                        block = parseBlock(source, args[11]);
                        if (args.length >= 13) {
                            j = parseInt(args[12], 0, 15);
                        }
                    }
                }

                List<CloneCommand.ClonedBlock> list = Lists.newArrayList();
                List<CloneCommand.ClonedBlock> list2 = Lists.newArrayList();
                List<CloneCommand.ClonedBlock> list3 = Lists.newArrayList();
                LinkedList<BlockPos> linkedList = Lists.newLinkedList();
                BlockPos blockPos4 = new BlockPos(
                    structureBox2.minX - structureBox.minX, structureBox2.minY - structureBox.minY, structureBox2.minZ - structureBox.minZ
                );

                for (int k = structureBox.minZ; k <= structureBox.maxZ; k++) {
                    for (int l = structureBox.minY; l <= structureBox.maxY; l++) {
                        for (int m = structureBox.minX; m <= structureBox.maxX; m++) {
                            BlockPos blockPos5 = new BlockPos(m, l, k);
                            BlockPos blockPos6 = blockPos5.add(blockPos4);
                            BlockState blockState = world.getBlockState(blockPos5);
                            if ((!bl2 || blockState.getBlock() != Blocks.AIR)
                                && (block == null || blockState.getBlock() == block && (j < 0 || blockState.getBlock().getMetadataFromState(blockState) == j))) {
                                BlockEntity blockEntity = world.getBlockEntity(blockPos5);
                                if (blockEntity != null) {
                                    NbtCompound nbtCompound = new NbtCompound();
                                    blockEntity.writeNbt(nbtCompound);
                                    list2.add(new CloneCommand.ClonedBlock(blockPos6, blockState, nbtCompound));
                                    linkedList.addLast(blockPos5);
                                } else if (!blockState.getBlock().isOpaque() && !blockState.getBlock().isCube()) {
                                    list3.add(new CloneCommand.ClonedBlock(blockPos6, blockState, null));
                                    linkedList.addFirst(blockPos5);
                                } else {
                                    list.add(new CloneCommand.ClonedBlock(blockPos6, blockState, null));
                                    linkedList.addLast(blockPos5);
                                }
                            }
                        }
                    }
                }

                if (bl) {
                    for (BlockPos blockPos7 : linkedList) {
                        BlockEntity blockEntity2 = world.getBlockEntity(blockPos7);
                        if (blockEntity2 instanceof Inventory) {
                            ((Inventory)blockEntity2).clear();
                        }

                        world.setBlockState(blockPos7, Blocks.BARRIER.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                    }

                    for (BlockPos blockPos8 : linkedList) {
                        world.setBlockState(blockPos8, Blocks.AIR.defaultState(), SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS);
                    }
                }

                List<CloneCommand.ClonedBlock> list4 = Lists.newArrayList();
                list4.addAll(list);
                list4.addAll(list2);
                list4.addAll(list3);
                List<CloneCommand.ClonedBlock> list5 = Lists.reverse(list4);

                for (CloneCommand.ClonedBlock clonedBlock : list5) {
                    BlockEntity blockEntity3 = world.getBlockEntity(clonedBlock.dstPos);
                    if (blockEntity3 instanceof Inventory) {
                        ((Inventory)blockEntity3).clear();
                    }

                    world.setBlockState(clonedBlock.dstPos, Blocks.BARRIER.defaultState(), SetBlockFlags.NOTIFY_LISTENERS);
                }

                i = 0;

                for (CloneCommand.ClonedBlock clonedBlock2 : list4) {
                    if (world.setBlockState(clonedBlock2.dstPos, clonedBlock2.state, SetBlockFlags.NOTIFY_LISTENERS)) {
                        i++;
                    }
                }

                for (CloneCommand.ClonedBlock clonedBlock3 : list2) {
                    BlockEntity blockEntity4 = world.getBlockEntity(clonedBlock3.dstPos);
                    if (clonedBlock3.nbt != null && blockEntity4 != null) {
                        clonedBlock3.nbt.putInt("x", clonedBlock3.dstPos.getX());
                        clonedBlock3.nbt.putInt("y", clonedBlock3.dstPos.getY());
                        clonedBlock3.nbt.putInt("z", clonedBlock3.dstPos.getZ());
                        blockEntity4.readNbt(clonedBlock3.nbt);
                        blockEntity4.markDirty();
                    }

                    world.setBlockState(clonedBlock3.dstPos, clonedBlock3.state, SetBlockFlags.NOTIFY_LISTENERS);
                }

                for (CloneCommand.ClonedBlock clonedBlock4 : list5) {
                    world.onBlockChanged(clonedBlock4.dstPos, clonedBlock4.state.getBlock());
                }

                List<ScheduledTick> list6 = world.getScheduledTicks(structureBox, false);
                if (list6 != null) {
                    for (ScheduledTick scheduledTick : list6) {
                        if (structureBox.contains(scheduledTick.pos)) {
                            BlockPos blockPos9 = scheduledTick.pos.add(blockPos4);
                            world.loadScheduledTick(
                                blockPos9, scheduledTick.getBlock(), (int)(scheduledTick.time - world.getData().getTime()), scheduledTick.priority
                            );
                        }
                    }
                }

                if (i <= 0) {
                    throw new CommandException("commands.clone.failed");
                }

                source.addResult(CommandResults.Type.AFFECTED_BLOCKS, i);
                sendSuccess(source, this, "commands.clone.success", i);
            } else {
                throw new CommandException("commands.clone.outOfWorld");
            }
        } else {
            throw new CommandException("commands.clone.outOfWorld");
        }
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length > 0 && args.length <= 3) {
            return suggestCoordinate(args, 0, pos);
        } else if (args.length > 3 && args.length <= 6) {
            return suggestCoordinate(args, 3, pos);
        } else if (args.length > 6 && args.length <= 9) {
            return suggestCoordinate(args, 6, pos);
        } else if (args.length == 10) {
            return suggestMatching(args, "replace", "masked", "filtered");
        } else if (args.length == 11) {
            return suggestMatching(args, "normal", "force", "move");
        } else {
            return args.length == 12 && "filtered".equals(args[9]) ? suggestMatching(args, Block.REGISTRY.keySet()) : null;
        }
    }

    static class ClonedBlock {
        public final BlockPos dstPos;
        public final BlockState state;
        public final NbtCompound nbt;

        public ClonedBlock(BlockPos pos, BlockState state, NbtCompound nbt) {
            this.dstPos = pos;
            this.state = state;
            this.nbt = nbt;
        }
    }
}
