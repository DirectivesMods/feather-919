package net.minecraft.server.dedicated.command;

import com.mojang.authlib.GameProfile;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerBanEntry;
import net.minecraft.server.command.AbstractCommand;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public class BanCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "ban";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 3;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.ban.usage";
    }

    @Override
    public boolean canUse(CommandSource source) {
        return MinecraftServer.getInstance().getPlayerManager().getBans().isEnabled() && super.canUse(source);
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length >= 1 && args[0].length() > 0) {
            MinecraftServer minecraftServer = MinecraftServer.getInstance();
            GameProfile gameProfile = minecraftServer.getGameProfileCache().get(args[0]);
            if (gameProfile == null) {
                throw new CommandException("commands.ban.failed", args[0]);
            }

            String string = null;
            if (args.length >= 2) {
                string = parseText(source, args, 1).buildString();
            }

            PlayerBanEntry playerBanEntry = new PlayerBanEntry(gameProfile, null, source.getName(), null, string);
            minecraftServer.getPlayerManager().getBans().add(playerBanEntry);
            ServerPlayerEntity serverPlayerEntity = minecraftServer.getPlayerManager().get(args[0]);
            if (serverPlayerEntity != null) {
                serverPlayerEntity.networkHandler.disconnect("You are banned from this server.");
            }

            sendSuccess(source, this, "commands.ban.success", args[0]);
        } else {
            throw new IncorrectUsageException("commands.ban.usage");
        }
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        return args.length >= 1 ? suggestMatching(args, MinecraftServer.getInstance().getPlayerNames()) : null;
    }
}
