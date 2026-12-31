package net.minecraft.server.command.handler;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.entity.Entity;
import net.minecraft.server.command.AbstractCommand;
import net.minecraft.server.command.Command;
import net.minecraft.server.command.TargetSelector;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.text.Formatting;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class CommandRegistry implements CommandHandler {
    private static final Logger LOGGER = LogManager.getLogger();
    private final Map<String, Command> commandsByName = Maps.newHashMap();
    private final Set<Command> commands = Sets.newHashSet();

    @Override
    public int run(CommandSource source, String command) {
        command = command.trim();
        if (command.startsWith("/")) {
            command = command.substring(1);
        }

        String[] strings = command.split(" ");
        String string = strings[0];
        strings = getCommandArgs(strings);
        Command command2 = this.commandsByName.get(string);
        int i = this.getIndexOfTargetSelector(command2, strings);
        int j = 0;
        if (command2 == null) {
            TranslatableText translatableText = new TranslatableText("commands.generic.notFound");
            translatableText.getStyle().setColor(Formatting.RED);
            source.sendMessage(translatableText);
        } else if (command2.canUse(source)) {
            if (i > -1) {
                List<Entity> list = TargetSelector.select(source, strings[i], Entity.class);
                String string2 = strings[i];
                source.addResult(CommandResults.Type.AFFECTED_ENTITIES, list.size());

                for (Entity entity : list) {
                    strings[i] = entity.getUuid().toString();
                    if (this.run(source, strings, command2, command)) {
                        j++;
                    }
                }

                strings[i] = string2;
            } else {
                source.addResult(CommandResults.Type.AFFECTED_ENTITIES, 1);
                if (this.run(source, strings, command2, command)) {
                    j++;
                }
            }
        } else {
            TranslatableText translatableText2 = new TranslatableText("commands.generic.permission");
            translatableText2.getStyle().setColor(Formatting.RED);
            source.sendMessage(translatableText2);
        }

        source.addResult(CommandResults.Type.SUCCESS_COUNT, j);
        return j;
    }

    protected boolean run(CommandSource source, String[] args, Command command, String rawCommand) {
        try {
            command.run(source, args);
            return true;
        } catch (IncorrectUsageException incorrectUsageException) {
            TranslatableText translatableText = new TranslatableText(
                "commands.generic.usage", new TranslatableText(incorrectUsageException.getMessage(), incorrectUsageException.getArgs())
            );
            translatableText.getStyle().setColor(Formatting.RED);
            source.sendMessage(translatableText);
        } catch (CommandException commandException) {
            TranslatableText translatableText2 = new TranslatableText(commandException.getMessage(), commandException.getArgs());
            translatableText2.getStyle().setColor(Formatting.RED);
            source.sendMessage(translatableText2);
        } catch (Throwable throwable) {
            TranslatableText translatableText3 = new TranslatableText("commands.generic.exception");
            translatableText3.getStyle().setColor(Formatting.RED);
            source.sendMessage(translatableText3);
            LOGGER.warn("Couldn't process command: '" + rawCommand + "'");
        }

        return false;
    }

    public Command register(Command command) {
        this.commandsByName.put(command.getName(), command);
        this.commands.add(command);

        for (String string : command.getAliases()) {
            Command command2 = this.commandsByName.get(string);
            if (command2 == null || !command2.getName().equals(string)) {
                this.commandsByName.put(string, command);
            }
        }

        return command;
    }

    private static String[] getCommandArgs(String[] args) {
        String[] strings = new String[args.length - 1];
        System.arraycopy(args, 1, strings, 0, args.length - 1);
        return strings;
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String command, BlockPos pos) {
        String[] strings = command.split(" ", -1);
        String string = strings[0];
        if (strings.length == 1) {
            List<String> list = Lists.newArrayList();

            for (Entry<String, Command> entry : this.commandsByName.entrySet()) {
                if (AbstractCommand.doesStringStartWith(string, entry.getKey()) && entry.getValue().canUse(source)) {
                    list.add(entry.getKey());
                }
            }

            return list;
        } else {
            if (strings.length > 1) {
                Command command2 = this.commandsByName.get(string);
                if (command2 != null && command2.canUse(source)) {
                    return command2.getSuggestions(source, getCommandArgs(strings), pos);
                }
            }

            return null;
        }
    }

    @Override
    public List<Command> getAvailableCommands(CommandSource source) {
        List<Command> list = Lists.newArrayList();

        for (Command command : this.commands) {
            if (command.canUse(source)) {
                list.add(command);
            }
        }

        return list;
    }

    @Override
    public Map<String, Command> getCommands() {
        return this.commandsByName;
    }

    private int getIndexOfTargetSelector(Command command, String[] args) {
        if (command == null) {
            return -1;
        }

        for (int i = 0; i < args.length; i++) {
            if (command.hasTargetSelectorAt(args, i) && TargetSelector.matchesMultiple(args[i])) {
                return i;
            }
        }

        return -1;
    }
}
