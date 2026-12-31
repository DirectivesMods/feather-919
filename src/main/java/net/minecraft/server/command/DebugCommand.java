package net.minecraft.server.command;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.profiler.Profiler;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class DebugCommand extends AbstractCommand {
    private static final Logger LOGGER = LogManager.getLogger();
    private long startMillis;
    private int startTicks;

    @Override
    public String getName() {
        return "debug";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 3;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.debug.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 1) {
            throw new IncorrectUsageException("commands.debug.usage");
        }

        if (args[0].equals("start")) {
            if (args.length != 1) {
                throw new IncorrectUsageException("commands.debug.usage");
            }

            sendSuccess(source, this, "commands.debug.start");
            MinecraftServer.getInstance().enableProfiling();
            this.startMillis = MinecraftServer.getTimeMillis();
            this.startTicks = MinecraftServer.getInstance().getTicks();
        } else {
            if (!args[0].equals("stop")) {
                throw new IncorrectUsageException("commands.debug.usage");
            }

            if (args.length != 1) {
                throw new IncorrectUsageException("commands.debug.usage");
            }

            if (!MinecraftServer.getInstance().profiler.profiling) {
                throw new CommandException("commands.debug.notStarted");
            }

            long l = MinecraftServer.getTimeMillis();
            int i = MinecraftServer.getInstance().getTicks();
            long m = l - this.startMillis;
            int j = i - this.startTicks;
            this.stop(m, j);
            MinecraftServer.getInstance().profiler.profiling = false;
            sendSuccess(source, this, "commands.debug.stop", (float)m / 1000.0F, j);
        }
    }

    private void stop(long durationMillis, int durationTicks) {
        File file = new File(
            MinecraftServer.getInstance().getFile("debug"), "profile-results-" + new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date()) + ".txt"
        );
        file.getParentFile().mkdirs();

        try {
            FileWriter fileWriter = new FileWriter(file);
            fileWriter.write(this.buildReport(durationMillis, durationTicks));
            fileWriter.close();
        } catch (Throwable throwable) {
            LOGGER.error("Could not save profiler results to " + file, throwable);
        }
    }

    private String buildReport(long durationMillis, int durationTicks) {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("---- Minecraft Profiler Results ----\n");
        stringBuilder.append("// ");
        stringBuilder.append(getWittyComment());
        stringBuilder.append("\n\n");
        stringBuilder.append("Time span: ").append(durationMillis).append(" ms\n");
        stringBuilder.append("Tick span: ").append(durationTicks).append(" ticks\n");
        stringBuilder.append("// This is approximately ")
            .append(String.format("%.2f", durationTicks / ((float)durationMillis / 1000.0F)))
            .append(" ticks per second. It should be ")
            .append(20)
            .append(" ticks per second\n\n");
        stringBuilder.append("--- BEGIN PROFILE DUMP ---\n\n");
        this.addResults(0, "root", stringBuilder);
        stringBuilder.append("--- END PROFILE DUMP ---\n\n");
        return stringBuilder.toString();
    }

    private void addResults(int spacing, String location, StringBuilder report) {
        List<Profiler.Result> list = MinecraftServer.getInstance().profiler.getResults(location);
        if (list != null && list.size() >= 3) {
            for (int i = 1; i < list.size(); i++) {
                Profiler.Result result = list.get(i);
                report.append(String.format("[%02d] ", spacing));

                for (int j = 0; j < spacing; j++) {
                    report.append(" ");
                }

                report.append(result.location)
                    .append(" - ")
                    .append(String.format("%.2f", result.percentageOfParent))
                    .append("%/")
                    .append(String.format("%.2f", result.percentageOfTotal))
                    .append("%\n");
                if (!result.location.equals("unspecified")) {
                    try {
                        this.addResults(spacing + 1, location + "." + result.location, report);
                    } catch (Exception exception) {
                        report.append("[[ EXCEPTION ").append(exception).append(" ]]");
                    }
                }
            }
        }
    }

    private static String getWittyComment() {
        String[] strings = new String[]{
            "Shiny numbers!",
            "Am I not running fast enough? :(",
            "I'm working as hard as I can!",
            "Will I ever be good enough for you? :(",
            "Speedy. Zoooooom!",
            "Hello world",
            "40% better than a crash report.",
            "Now with extra numbers",
            "Now with less numbers",
            "Now with the same numbers",
            "You should add flames to things, it makes them go faster!",
            "Do you feel the need for... optimization?",
            "*cracks redstone whip*",
            "Maybe if you treated it better then it'll have more motivation to work faster! Poor server."
        };

        try {
            return strings[(int)(System.nanoTime() % strings.length)];
        } catch (Throwable throwable) {
            return "Witty comment unavailable :(";
        }
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        return args.length == 1 ? suggestMatching(args, "start", "stop") : null;
    }
}
