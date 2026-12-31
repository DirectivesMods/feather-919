package net.minecraft.server.command;

import java.util.List;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtException;
import net.minecraft.nbt.SnbtParser;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class BlockDataCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "blockdata";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.blockdata.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 4) {
            throw new IncorrectUsageException("commands.blockdata.usage");
        }

        source.addResult(CommandResults.Type.AFFECTED_BLOCKS, 0);
        BlockPos blockPos = parseBlockPos(source, args, 0, false);
        World world = source.getCommandSourceWorld();
        if (!world.isChunkLoaded(blockPos)) {
            throw new CommandException("commands.blockdata.outOfWorld");
        }

        BlockEntity blockEntity = world.getBlockEntity(blockPos);
        if (blockEntity == null) {
            throw new CommandException("commands.blockdata.notValid");
        }

        NbtCompound nbtCompound = new NbtCompound();
        blockEntity.writeNbt(nbtCompound);
        NbtCompound nbtCompound2 = (NbtCompound)nbtCompound.copy();

        NbtCompound nbtCompound3;
        try {
            nbtCompound3 = SnbtParser.parse(parseText(source, args, 3).buildString());
        } catch (NbtException nbtException) {
            throw new CommandException("commands.blockdata.tagError", nbtException.getMessage());
        }

        nbtCompound.merge(nbtCompound3);
        nbtCompound.putInt("x", blockPos.getX());
        nbtCompound.putInt("y", blockPos.getY());
        nbtCompound.putInt("z", blockPos.getZ());
        if (nbtCompound.equals(nbtCompound2)) {
            throw new CommandException("commands.blockdata.failed", nbtCompound.toString());
        }

        blockEntity.readNbt(nbtCompound);
        blockEntity.markDirty();
        world.notifyBlockChanged(blockPos);
        source.addResult(CommandResults.Type.AFFECTED_BLOCKS, 1);
        sendSuccess(source, this, "commands.blockdata.success", nbtCompound.toString());
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        return args.length > 0 && args.length <= 3 ? suggestCoordinate(args, 0, pos) : null;
    }
}
