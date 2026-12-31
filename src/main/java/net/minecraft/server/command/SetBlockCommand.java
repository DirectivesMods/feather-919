package net.minecraft.server.command;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.state.BlockState;
import net.minecraft.inventory.Inventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtException;
import net.minecraft.nbt.SnbtParser;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.SetBlockFlags;

public class SetBlockCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "setblock";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.setblock.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 4) {
            throw new IncorrectUsageException("commands.setblock.usage");
        }

        source.addResult(CommandResults.Type.AFFECTED_BLOCKS, 0);
        BlockPos blockPos = parseBlockPos(source, args, 0, false);
        Block block = AbstractCommand.parseBlock(source, args[3]);
        int i = 0;
        if (args.length >= 5) {
            i = parseInt(args[4], 0, 15);
        }

        World world = source.getCommandSourceWorld();
        if (!world.isChunkLoaded(blockPos)) {
            throw new CommandException("commands.setblock.outOfWorld");
        }

        NbtCompound nbtCompound = new NbtCompound();
        boolean bl = false;
        if (args.length >= 7 && block.hasBlockEntity()) {
            String string = parseText(source, args, 6).buildString();

            try {
                nbtCompound = SnbtParser.parse(string);
                bl = true;
            } catch (NbtException nbtException) {
                throw new CommandException("commands.setblock.tagError", nbtException.getMessage());
            }
        }

        if (args.length >= 6) {
            if (args[5].equals("destroy")) {
                world.breakBlock(blockPos, true);
                if (block == Blocks.AIR) {
                    sendSuccess(source, this, "commands.setblock.success");
                    return;
                }
            } else if (args[5].equals("keep") && !world.isAir(blockPos)) {
                throw new CommandException("commands.setblock.noChange");
            }
        }

        BlockEntity blockEntity = world.getBlockEntity(blockPos);
        if (blockEntity != null) {
            if (blockEntity instanceof Inventory) {
                ((Inventory)blockEntity).clear();
            }

            world.setBlockState(blockPos, Blocks.AIR.defaultState(), block == Blocks.AIR ? SetBlockFlags.NOTIFY_LISTENERS : SetBlockFlags.NO_REDRAW);
        }

        BlockState blockState = block.getStateFromMetadata(i);
        if (!world.setBlockState(blockPos, blockState, SetBlockFlags.NOTIFY_LISTENERS)) {
            throw new CommandException("commands.setblock.noChange");
        }

        if (bl) {
            BlockEntity blockEntity2 = world.getBlockEntity(blockPos);
            if (blockEntity2 != null) {
                nbtCompound.putInt("x", blockPos.getX());
                nbtCompound.putInt("y", blockPos.getY());
                nbtCompound.putInt("z", blockPos.getZ());
                blockEntity2.readNbt(nbtCompound);
            }
        }

        world.onBlockChanged(blockPos, blockState.getBlock());
        source.addResult(CommandResults.Type.AFFECTED_BLOCKS, 1);
        sendSuccess(source, this, "commands.setblock.success");
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length > 0 && args.length <= 3) {
            return suggestCoordinate(args, 0, pos);
        } else if (args.length == 4) {
            return suggestMatching(args, Block.REGISTRY.keySet());
        } else {
            return args.length == 6 ? suggestMatching(args, "replace", "destroy", "keep") : null;
        }
    }
}
