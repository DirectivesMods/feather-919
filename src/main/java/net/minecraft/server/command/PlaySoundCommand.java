package net.minecraft.server.command;

import java.util.List;
import net.minecraft.network.packet.s2c.play.SoundEventS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class PlaySoundCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "playsound";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.playsound.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 2) {
            throw new IncorrectUsageException(this.getUsage(source));
        }

        int i = 0;
        String string = args[i++];
        ServerPlayerEntity serverPlayerEntity = parsePlayer(source, args[i++]);
        Vec3d vec3d = source.getCommandSourcePos();
        double d = vec3d.x;
        if (args.length > i) {
            d = parseCoordinate(d, args[i++], true);
        }

        double e = vec3d.y;
        if (args.length > i) {
            e = parseCoordinate(e, args[i++], 0, 0, false);
        }

        double f = vec3d.z;
        if (args.length > i) {
            f = parseCoordinate(f, args[i++], true);
        }

        double g = 1.0;
        if (args.length > i) {
            g = parseDouble(args[i++], 0.0, Float.MAX_VALUE);
        }

        double h = 1.0;
        if (args.length > i) {
            h = parseDouble(args[i++], 0.0, 2.0);
        }

        double j = 0.0;
        if (args.length > i) {
            j = parseDouble(args[i], 0.0, 1.0);
        }

        double k = g > 1.0 ? g * 16.0 : 16.0;
        double l = serverPlayerEntity.distanceTo(d, e, f);
        if (l > k) {
            if (j <= 0.0) {
                throw new CommandException("commands.playsound.playerTooFar", serverPlayerEntity.getName());
            }

            double m = d - serverPlayerEntity.x;
            double n = e - serverPlayerEntity.y;
            double o = f - serverPlayerEntity.z;
            double p = Math.sqrt(m * m + n * n + o * o);
            if (p > 0.0) {
                d = serverPlayerEntity.x + m / p * 2.0;
                e = serverPlayerEntity.y + n / p * 2.0;
                f = serverPlayerEntity.z + o / p * 2.0;
            }

            g = j;
        }

        serverPlayerEntity.networkHandler.sendPacket(new SoundEventS2CPacket(string, d, e, f, (float)g, (float)h));
        sendSuccess(source, this, "commands.playsound.success", string, serverPlayerEntity.getName());
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length == 2) {
            return suggestMatching(args, MinecraftServer.getInstance().getPlayerNames());
        } else {
            return args.length > 2 && args.length <= 5 ? suggestCoordinate(args, 2, pos) : null;
        }
    }

    @Override
    public boolean hasTargetSelectorAt(String[] args, int index) {
        return index == 1;
    }
}
