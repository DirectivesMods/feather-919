package net.minecraft.server.command;

import java.util.List;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.util.math.BlockPos;

public class ExperienceCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "xp";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.xp.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length <= 0) {
            throw new IncorrectUsageException("commands.xp.usage");
        }

        String string = args[0];
        boolean bl = string.endsWith("l") || string.endsWith("L");
        if (bl && string.length() > 1) {
            string = string.substring(0, string.length() - 1);
        }

        int i = parseInt(string);
        boolean bl2 = i < 0;
        if (bl2) {
            i *= -1;
        }

        PlayerEntity playerEntity = args.length > 1 ? parsePlayer(source, args[1]) : asPlayer(source);
        if (bl) {
            source.addResult(CommandResults.Type.QUERY_RESULT, playerEntity.xpLevel);
            if (bl2) {
                playerEntity.addXp(-i);
                sendSuccess(source, this, "commands.xp.success.negative.levels", i, playerEntity.getName());
            } else {
                playerEntity.addXp(i);
                sendSuccess(source, this, "commands.xp.success.levels", i, playerEntity.getName());
            }
        } else {
            source.addResult(CommandResults.Type.QUERY_RESULT, playerEntity.xp);
            if (bl2) {
                throw new CommandException("commands.xp.failure.widthdrawXp");
            }

            playerEntity.increaseXp(i);
            sendSuccess(source, this, "commands.xp.success", i, playerEntity.getName());
        }
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        return args.length == 2 ? suggestMatching(args, this.getPlayerNames()) : null;
    }

    protected String[] getPlayerNames() {
        return MinecraftServer.getInstance().getPlayerNames();
    }

    @Override
    public boolean hasTargetSelectorAt(String[] args, int index) {
        return index == 1;
    }
}
