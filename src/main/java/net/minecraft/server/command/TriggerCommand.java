package net.minecraft.server.command;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ScoreboardScore;
import net.minecraft.scoreboard.criterion.ScoreboardCriterion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public class TriggerCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "trigger";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.trigger.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 3) {
            throw new IncorrectUsageException("commands.trigger.usage");
        }

        ServerPlayerEntity serverPlayerEntity;
        if (source instanceof ServerPlayerEntity) {
            serverPlayerEntity = (ServerPlayerEntity)source;
        } else {
            Entity entity = source.asEntity();
            if (!(entity instanceof ServerPlayerEntity)) {
                throw new CommandException("commands.trigger.invalidPlayer");
            }

            serverPlayerEntity = (ServerPlayerEntity)entity;
        }

        Scoreboard scoreboard = MinecraftServer.getInstance().getWorld(0).getScoreboard();
        ScoreboardObjective scoreboardObjective = scoreboard.getObjective(args[0]);
        if (scoreboardObjective != null && scoreboardObjective.getCriterion() == ScoreboardCriterion.TRIGGER) {
            int i = parseInt(args[2]);
            if (!scoreboard.hasScore(serverPlayerEntity.getName(), scoreboardObjective)) {
                throw new CommandException("commands.trigger.invalidObjective", args[0]);
            }

            ScoreboardScore scoreboardScore = scoreboard.getScore(serverPlayerEntity.getName(), scoreboardObjective);
            if (scoreboardScore.isLocked()) {
                throw new CommandException("commands.trigger.disabled", args[0]);
            }

            if ("set".equals(args[1])) {
                scoreboardScore.set(i);
            } else {
                if (!"add".equals(args[1])) {
                    throw new CommandException("commands.trigger.invalidMode", args[1]);
                }

                scoreboardScore.increase(i);
            }

            scoreboardScore.setLocked(true);
            if (serverPlayerEntity.interactionManager.isCreative()) {
                sendSuccess(source, this, "commands.trigger.success", args[0], args[1], args[2]);
            }
        } else {
            throw new CommandException("commands.trigger.invalidObjective", args[0]);
        }
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length == 1) {
            Scoreboard scoreboard = MinecraftServer.getInstance().getWorld(0).getScoreboard();
            List<String> list = Lists.newArrayList();

            for (ScoreboardObjective scoreboardObjective : scoreboard.getObjectives()) {
                if (scoreboardObjective.getCriterion() == ScoreboardCriterion.TRIGGER) {
                    list.add(scoreboardObjective.getName());
                }
            }

            return suggestMatching(args, list.toArray(new String[list.size()]));
        } else {
            return args.length == 2 ? suggestMatching(args, "add", "set") : null;
        }
    }
}
