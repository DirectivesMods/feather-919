package net.minecraft.server.command;

import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.border.WorldBorder;

public class WorldBorderCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "worldborder";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.worldborder.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 1) {
            throw new IncorrectUsageException("commands.worldborder.usage");
        }

        WorldBorder worldBorder = this.getWorldBorder();
        if (args[0].equals("set")) {
            if (args.length != 2 && args.length != 3) {
                throw new IncorrectUsageException("commands.worldborder.set.usage");
            }

            double d = worldBorder.getSizeLerpTarget();
            double e = parseDouble(args[1], 1.0, 6.0E7);
            long l = args.length > 2 ? parseLong(args[2], 0L, 9223372036854775L) * 1000L : 0L;
            if (l > 0L) {
                worldBorder.setSize(d, e, l);
                if (d > e) {
                    sendSuccess(
                        source,
                        this,
                        "commands.worldborder.setSlowly.shrink.success",
                        String.format("%.1f", e),
                        String.format("%.1f", d),
                        Long.toString(l / 1000L)
                    );
                } else {
                    sendSuccess(
                        source,
                        this,
                        "commands.worldborder.setSlowly.grow.success",
                        String.format("%.1f", e),
                        String.format("%.1f", d),
                        Long.toString(l / 1000L)
                    );
                }
            } else {
                worldBorder.setSize(e);
                sendSuccess(source, this, "commands.worldborder.set.success", String.format("%.1f", e), String.format("%.1f", d));
            }
        } else if (args[0].equals("add")) {
            if (args.length != 2 && args.length != 3) {
                throw new IncorrectUsageException("commands.worldborder.add.usage");
            }

            double f = worldBorder.getLerpSize();
            double g = f + parseDouble(args[1], -f, 6.0E7 - f);
            long m = worldBorder.getLerpTime() + (args.length > 2 ? parseLong(args[2], 0L, 9223372036854775L) * 1000L : 0L);
            if (m > 0L) {
                worldBorder.setSize(f, g, m);
                if (f > g) {
                    sendSuccess(
                        source,
                        this,
                        "commands.worldborder.setSlowly.shrink.success",
                        String.format("%.1f", g),
                        String.format("%.1f", f),
                        Long.toString(m / 1000L)
                    );
                } else {
                    sendSuccess(
                        source,
                        this,
                        "commands.worldborder.setSlowly.grow.success",
                        String.format("%.1f", g),
                        String.format("%.1f", f),
                        Long.toString(m / 1000L)
                    );
                }
            } else {
                worldBorder.setSize(g);
                sendSuccess(source, this, "commands.worldborder.set.success", String.format("%.1f", g), String.format("%.1f", f));
            }
        } else if (args[0].equals("center")) {
            if (args.length != 3) {
                throw new IncorrectUsageException("commands.worldborder.center.usage");
            }

            BlockPos blockPos = source.getCommandSourceBlockPos();
            double h = parseCoordinate(blockPos.getX() + 0.5, args[1], true);
            double i = parseCoordinate(blockPos.getZ() + 0.5, args[2], true);
            worldBorder.setCenter(h, i);
            sendSuccess(source, this, "commands.worldborder.center.success", h, i);
        } else if (args[0].equals("damage")) {
            if (args.length < 2) {
                throw new IncorrectUsageException("commands.worldborder.damage.usage");
            }

            if (args[1].equals("buffer")) {
                if (args.length != 3) {
                    throw new IncorrectUsageException("commands.worldborder.damage.buffer.usage");
                }

                double j = parseDouble(args[2], 0.0);
                double k = worldBorder.getSafeZone();
                worldBorder.setSafeZone(j);
                sendSuccess(source, this, "commands.worldborder.damage.buffer.success", String.format("%.1f", j), String.format("%.1f", k));
            } else if (args[1].equals("amount")) {
                if (args.length != 3) {
                    throw new IncorrectUsageException("commands.worldborder.damage.amount.usage");
                }

                double n = parseDouble(args[2], 0.0);
                double o = worldBorder.getDamagePerBlock();
                worldBorder.setDamagePerBlock(n);
                sendSuccess(source, this, "commands.worldborder.damage.amount.success", String.format("%.2f", n), String.format("%.2f", o));
            }
        } else if (args[0].equals("warning")) {
            if (args.length < 2) {
                throw new IncorrectUsageException("commands.worldborder.warning.usage");
            }

            int p = parseInt(args[2], 0);
            if (args[1].equals("time")) {
                if (args.length != 3) {
                    throw new IncorrectUsageException("commands.worldborder.warning.time.usage");
                }

                int q = worldBorder.getWarningTime();
                worldBorder.setWarningTime(p);
                sendSuccess(source, this, "commands.worldborder.warning.time.success", p, q);
            } else if (args[1].equals("distance")) {
                if (args.length != 3) {
                    throw new IncorrectUsageException("commands.worldborder.warning.distance.usage");
                }

                int r = worldBorder.getWarningDistance();
                worldBorder.setWarningDistance(p);
                sendSuccess(source, this, "commands.worldborder.warning.distance.success", p, r);
            }
        } else {
            if (!args[0].equals("get")) {
                throw new IncorrectUsageException("commands.worldborder.usage");
            }

            double s = worldBorder.getLerpSize();
            source.addResult(CommandResults.Type.QUERY_RESULT, MathHelper.floor(s + 0.5));
            source.sendMessage(new TranslatableText("commands.worldborder.get.success", String.format("%.0f", s)));
        }
    }

    protected WorldBorder getWorldBorder() {
        return MinecraftServer.getInstance().worlds[0].getWorldBorder();
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return suggestMatching(args, "set", "center", "damage", "warning", "add", "get");
        } else if (args.length == 2 && args[0].equals("damage")) {
            return suggestMatching(args, "buffer", "amount");
        } else if (args.length >= 2 && args.length <= 3 && args[0].equals("center")) {
            return suggestHorizontalCoordinate(args, 1, pos);
        } else {
            return args.length == 2 && args[0].equals("warning") ? suggestMatching(args, "time", "distance") : null;
        }
    }
}
