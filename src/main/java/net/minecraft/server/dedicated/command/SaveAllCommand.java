package net.minecraft.server.dedicated.command;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.AbstractCommand;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.TranslatableText;
import net.minecraft.world.storage.exception.SessionLockException;

public class SaveAllCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "save-all";
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.save.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        MinecraftServer minecraftServer = MinecraftServer.getInstance();
        source.sendMessage(new TranslatableText("commands.save.start"));
        if (minecraftServer.getPlayerManager() != null) {
            minecraftServer.getPlayerManager().saveAll();
        }

        try {
            for (int i = 0; i < minecraftServer.worlds.length; i++) {
                if (minecraftServer.worlds[i] != null) {
                    ServerWorld serverWorld = minecraftServer.worlds[i];
                    boolean bl = serverWorld.savingDisabled;
                    serverWorld.savingDisabled = false;
                    serverWorld.save(true, null);
                    serverWorld.savingDisabled = bl;
                }
            }

            if (args.length > 0 && "flush".equals(args[0])) {
                source.sendMessage(new TranslatableText("commands.save.flushStart"));

                for (int j = 0; j < minecraftServer.worlds.length; j++) {
                    if (minecraftServer.worlds[j] != null) {
                        ServerWorld serverWorld2 = minecraftServer.worlds[j];
                        boolean bl2 = serverWorld2.savingDisabled;
                        serverWorld2.savingDisabled = false;
                        serverWorld2.flushChunks();
                        serverWorld2.savingDisabled = bl2;
                    }
                }

                source.sendMessage(new TranslatableText("commands.save.flushEnd"));
            }
        } catch (SessionLockException sessionLockException) {
            sendSuccess(source, this, "commands.save.failed", sessionLockException.getMessage());
            return;
        }

        sendSuccess(source, this, "commands.save.success");
    }
}
