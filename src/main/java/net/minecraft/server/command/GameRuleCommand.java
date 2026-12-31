package net.minecraft.server.command;

import java.util.List;
import net.minecraft.network.packet.s2c.play.EntityEventS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.text.LiteralText;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;

public class GameRuleCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "gamerule";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.gamerule.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        GameRules gameRules = this.getGameRules();
        String string = args.length > 0 ? args[0] : "";
        String string2 = args.length > 1 ? parseString(args, 1) : "";
        switch (args.length) {
            case 0:
                source.sendMessage(new LiteralText(listArgs(gameRules.getAll())));
                break;
            case 1:
                if (!gameRules.contains(string)) {
                    throw new CommandException("commands.gamerule.norule", string);
                }

                String string3 = gameRules.get(string);
                source.sendMessage(new LiteralText(string).append(" = ").append(string3));
                source.addResult(CommandResults.Type.QUERY_RESULT, gameRules.getInt(string));
                break;
            default:
                if (gameRules.isType(string, GameRules.Type.BOOLEAN_VALUE) && !"true".equals(string2) && !"false".equals(string2)) {
                    throw new CommandException("commands.generic.boolean.invalid", string2);
                }

                gameRules.set(string, string2);
                dispatchEntityEvent(gameRules, string);
                sendSuccess(source, this, "commands.gamerule.success");
        }
    }

    public static void dispatchEntityEvent(GameRules gameRules, String ruleName) {
        if ("reducedDebugInfo".equals(ruleName)) {
            byte b = (byte)(gameRules.getBoolean(ruleName) ? 22 : 23);

            for (ServerPlayerEntity serverPlayerEntity : MinecraftServer.getInstance().getPlayerManager().getAll()) {
                serverPlayerEntity.networkHandler.sendPacket(new EntityEventS2CPacket(serverPlayerEntity, b));
            }
        }
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return suggestMatching(args, this.getGameRules().getAll());
        }

        if (args.length == 2) {
            GameRules gameRules = this.getGameRules();
            if (gameRules.isType(args[0], GameRules.Type.BOOLEAN_VALUE)) {
                return suggestMatching(args, "true", "false");
            }
        }

        return null;
    }

    private GameRules getGameRules() {
        return MinecraftServer.getInstance().getWorld(0).getGameRules();
    }
}
