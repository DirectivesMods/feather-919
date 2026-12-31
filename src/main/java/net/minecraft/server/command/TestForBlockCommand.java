package net.minecraft.server.command;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.state.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtException;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.SnbtParser;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.exception.InvalidNumberException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class TestForBlockCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "testforblock";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.testforblock.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 4) {
            throw new IncorrectUsageException("commands.testforblock.usage");
        }

        source.addResult(CommandResults.Type.AFFECTED_BLOCKS, 0);
        BlockPos blockPos = parseBlockPos(source, args, 0, false);
        Block block = Block.byKey(args[3]);
        if (block == null) {
            throw new InvalidNumberException("commands.setblock.notFound", args[3]);
        }

        int i = -1;
        if (args.length >= 5) {
            i = parseInt(args[4], -1, 15);
        }

        World world = source.getCommandSourceWorld();
        if (!world.isChunkLoaded(blockPos)) {
            throw new CommandException("commands.testforblock.outOfWorld");
        }

        NbtCompound nbtCompound = new NbtCompound();
        boolean bl = false;
        if (args.length >= 6 && block.hasBlockEntity()) {
            String string = parseText(source, args, 5).buildString();

            try {
                nbtCompound = SnbtParser.parse(string);
                bl = true;
            } catch (NbtException nbtException) {
                throw new CommandException("commands.setblock.tagError", nbtException.getMessage());
            }
        }

        BlockState blockState = world.getBlockState(blockPos);
        Block block2 = blockState.getBlock();
        if (block2 != block) {
            throw new CommandException(
                "commands.testforblock.failed.tile", blockPos.getX(), blockPos.getY(), blockPos.getZ(), block2.getName(), block.getName()
            );
        }

        if (i > -1) {
            int j = blockState.getBlock().getMetadataFromState(blockState);
            if (j != i) {
                throw new CommandException("commands.testforblock.failed.data", blockPos.getX(), blockPos.getY(), blockPos.getZ(), j, i);
            }
        }

        if (bl) {
            BlockEntity blockEntity = world.getBlockEntity(blockPos);
            if (blockEntity == null) {
                throw new CommandException("commands.testforblock.failed.tileEntity", blockPos.getX(), blockPos.getY(), blockPos.getZ());
            }

            NbtCompound nbtCompound2 = new NbtCompound();
            blockEntity.writeNbt(nbtCompound2);
            if (!NbtUtils.matches(nbtCompound, nbtCompound2, true)) {
                throw new CommandException("commands.testforblock.failed.nbt", blockPos.getX(), blockPos.getY(), blockPos.getZ());
            }
        }

        source.addResult(CommandResults.Type.AFFECTED_BLOCKS, 1);
        sendSuccess(source, this, "commands.testforblock.success", blockPos.getX(), blockPos.getY(), blockPos.getZ());
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length > 0 && args.length <= 3) {
            return suggestCoordinate(args, 0, pos);
        } else {
            return args.length == 4 ? suggestMatching(args, Block.REGISTRY.keySet()) : null;
        }
    }
}
