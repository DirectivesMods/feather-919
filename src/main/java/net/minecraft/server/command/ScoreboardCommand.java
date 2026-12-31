package net.minecraft.server.command;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtException;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.SnbtParser;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ScoreboardScore;
import net.minecraft.scoreboard.criterion.ScoreboardCriterion;
import net.minecraft.scoreboard.team.AbstractTeam;
import net.minecraft.scoreboard.team.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.CommandSyntaxException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.text.Formatting;
import net.minecraft.text.LiteralText;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.math.BlockPos;

public class ScoreboardCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "scoreboard";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.scoreboard.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (!this.runWildcard(source, args)) {
            if (args.length < 1) {
                throw new IncorrectUsageException("commands.scoreboard.usage");
            }

            if (args[0].equalsIgnoreCase("objectives")) {
                if (args.length == 1) {
                    throw new IncorrectUsageException("commands.scoreboard.objectives.usage");
                }

                if (args[1].equalsIgnoreCase("list")) {
                    this.listObjectives(source);
                } else if (args[1].equalsIgnoreCase("add")) {
                    if (args.length < 4) {
                        throw new IncorrectUsageException("commands.scoreboard.objectives.add.usage");
                    }

                    this.addObjective(source, args, 2);
                } else if (args[1].equalsIgnoreCase("remove")) {
                    if (args.length != 3) {
                        throw new IncorrectUsageException("commands.scoreboard.objectives.remove.usage");
                    }

                    this.removeObjective(source, args[2]);
                } else {
                    if (!args[1].equalsIgnoreCase("setdisplay")) {
                        throw new IncorrectUsageException("commands.scoreboard.objectives.usage");
                    }

                    if (args.length != 3 && args.length != 4) {
                        throw new IncorrectUsageException("commands.scoreboard.objectives.setdisplay.usage");
                    }

                    this.setDisplayObjective(source, args, 2);
                }
            } else if (args[0].equalsIgnoreCase("players")) {
                if (args.length == 1) {
                    throw new IncorrectUsageException("commands.scoreboard.players.usage");
                }

                if (args[1].equalsIgnoreCase("list")) {
                    if (args.length > 3) {
                        throw new IncorrectUsageException("commands.scoreboard.players.list.usage");
                    }

                    this.listPlayers(source, args, 2);
                } else if (args[1].equalsIgnoreCase("add")) {
                    if (args.length < 5) {
                        throw new IncorrectUsageException("commands.scoreboard.players.add.usage");
                    }

                    this.setScore(source, args, 2);
                } else if (args[1].equalsIgnoreCase("remove")) {
                    if (args.length < 5) {
                        throw new IncorrectUsageException("commands.scoreboard.players.remove.usage");
                    }

                    this.setScore(source, args, 2);
                } else if (args[1].equalsIgnoreCase("set")) {
                    if (args.length < 5) {
                        throw new IncorrectUsageException("commands.scoreboard.players.set.usage");
                    }

                    this.setScore(source, args, 2);
                } else if (args[1].equalsIgnoreCase("reset")) {
                    if (args.length != 3 && args.length != 4) {
                        throw new IncorrectUsageException("commands.scoreboard.players.reset.usage");
                    }

                    this.resetScore(source, args, 2);
                } else if (args[1].equalsIgnoreCase("enable")) {
                    if (args.length != 4) {
                        throw new IncorrectUsageException("commands.scoreboard.players.enable.usage");
                    }

                    this.enableTrigger(source, args, 2);
                } else if (args[1].equalsIgnoreCase("test")) {
                    if (args.length != 5 && args.length != 6) {
                        throw new IncorrectUsageException("commands.scoreboard.players.test.usage");
                    }

                    this.testScore(source, args, 2);
                } else {
                    if (!args[1].equalsIgnoreCase("operation")) {
                        throw new IncorrectUsageException("commands.scoreboard.players.usage");
                    }

                    if (args.length != 7) {
                        throw new IncorrectUsageException("commands.scoreboard.players.operation.usage");
                    }

                    this.modifyScore(source, args, 2);
                }
            } else {
                if (!args[0].equalsIgnoreCase("teams")) {
                    throw new IncorrectUsageException("commands.scoreboard.usage");
                }

                if (args.length == 1) {
                    throw new IncorrectUsageException("commands.scoreboard.teams.usage");
                }

                if (args[1].equalsIgnoreCase("list")) {
                    if (args.length > 3) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.list.usage");
                    }

                    this.listTeams(source, args, 2);
                } else if (args[1].equalsIgnoreCase("add")) {
                    if (args.length < 3) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.add.usage");
                    }

                    this.addTeam(source, args, 2);
                } else if (args[1].equalsIgnoreCase("remove")) {
                    if (args.length != 3) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.remove.usage");
                    }

                    this.removeTeam(source, args, 2);
                } else if (args[1].equalsIgnoreCase("empty")) {
                    if (args.length != 3) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.empty.usage");
                    }

                    this.emptyTeam(source, args, 2);
                } else if (args[1].equalsIgnoreCase("join")) {
                    if (args.length < 4 && (args.length != 3 || !(source instanceof PlayerEntity))) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.join.usage");
                    }

                    this.joinTeam(source, args, 2);
                } else if (args[1].equalsIgnoreCase("leave")) {
                    if (args.length < 3 && !(source instanceof PlayerEntity)) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.leave.usage");
                    }

                    this.leaveTeam(source, args, 2);
                } else {
                    if (!args[1].equalsIgnoreCase("option")) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.usage");
                    }

                    if (args.length != 4 && args.length != 5) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.option.usage");
                    }

                    this.updateTeam(source, args, 2);
                }
            }
        }
    }

    private boolean runWildcard(CommandSource source, String[] args) throws CommandException {
        int i = -1;

        for (int j = 0; j < args.length; j++) {
            if (this.hasTargetSelectorAt(args, j) && "*".equals(args[j])) {
                if (i >= 0) {
                    throw new CommandException("commands.scoreboard.noMultiWildcard");
                }

                i = j;
            }
        }

        if (i < 0) {
            return false;
        }

        List<String> list = Lists.newArrayList(this.getScoreboard().getScoreOwners());
        String string = args[i];
        List<String> list2 = Lists.newArrayList();

        for (String string2 : list) {
            args[i] = string2;

            try {
                this.run(source, args);
                list2.add(string2);
            } catch (CommandException commandException) {
                TranslatableText translatableText = new TranslatableText(commandException.getMessage(), commandException.getArgs());
                translatableText.getStyle().setColor(Formatting.RED);
                source.sendMessage(translatableText);
            }
        }

        args[i] = string;
        source.addResult(CommandResults.Type.AFFECTED_ENTITIES, list2.size());
        if (list2.size() == 0) {
            throw new IncorrectUsageException("commands.scoreboard.allMatchesFailed");
        } else {
            return true;
        }
    }

    protected Scoreboard getScoreboard() {
        return MinecraftServer.getInstance().getWorld(0).getScoreboard();
    }

    protected ScoreboardObjective getObjective(String name, boolean write) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        ScoreboardObjective scoreboardObjective = scoreboard.getObjective(name);
        if (scoreboardObjective == null) {
            throw new CommandException("commands.scoreboard.objectiveNotFound", name);
        } else if (write && scoreboardObjective.getCriterion().isReadOnly()) {
            throw new CommandException("commands.scoreboard.objectiveReadOnly", name);
        } else {
            return scoreboardObjective;
        }
    }

    protected Team getTeam(String name) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        Team team = scoreboard.getTeam(name);
        if (team == null) {
            throw new CommandException("commands.scoreboard.teamNotFound", name);
        } else {
            return team;
        }
    }

    protected void addObjective(CommandSource source, String[] args, int index) throws CommandException {
        String string = args[index++];
        String string2 = args[index++];
        Scoreboard scoreboard = this.getScoreboard();
        ScoreboardCriterion scoreboardCriterion = ScoreboardCriterion.BY_NAME.get(string2);
        if (scoreboardCriterion == null) {
            throw new IncorrectUsageException("commands.scoreboard.objectives.add.wrongType", string2);
        }

        if (scoreboard.getObjective(string) != null) {
            throw new CommandException("commands.scoreboard.objectives.add.alreadyExists", string);
        }

        if (string.length() > 16) {
            throw new CommandSyntaxException("commands.scoreboard.objectives.add.tooLong", string, 16);
        }

        if (string.length() == 0) {
            throw new IncorrectUsageException("commands.scoreboard.objectives.add.usage");
        }

        if (args.length > index) {
            String string3 = parseText(source, args, index).buildString();
            if (string3.length() > 32) {
                throw new CommandSyntaxException("commands.scoreboard.objectives.add.displayTooLong", string3, 32);
            }

            if (string3.length() > 0) {
                scoreboard.createObjective(string, scoreboardCriterion).setDisplayName(string3);
            } else {
                scoreboard.createObjective(string, scoreboardCriterion);
            }
        } else {
            scoreboard.createObjective(string, scoreboardCriterion);
        }

        sendSuccess(source, this, "commands.scoreboard.objectives.add.success", string);
    }

    protected void addTeam(CommandSource source, String[] args, int index) throws CommandException {
        String string = args[index++];
        Scoreboard scoreboard = this.getScoreboard();
        if (scoreboard.getTeam(string) != null) {
            throw new CommandException("commands.scoreboard.teams.add.alreadyExists", string);
        }

        if (string.length() > 16) {
            throw new CommandSyntaxException("commands.scoreboard.teams.add.tooLong", string, 16);
        }

        if (string.length() == 0) {
            throw new IncorrectUsageException("commands.scoreboard.teams.add.usage");
        }

        if (args.length > index) {
            String string2 = parseText(source, args, index).buildString();
            if (string2.length() > 32) {
                throw new CommandSyntaxException("commands.scoreboard.teams.add.displayTooLong", string2, 32);
            }

            if (string2.length() > 0) {
                scoreboard.addTeam(string).setDisplayName(string2);
            } else {
                scoreboard.addTeam(string);
            }
        } else {
            scoreboard.addTeam(string);
        }

        sendSuccess(source, this, "commands.scoreboard.teams.add.success", string);
    }

    protected void updateTeam(CommandSource source, String[] args, int index) throws CommandException {
        Team team = this.getTeam(args[index++]);
        if (team != null) {
            String string = args[index++].toLowerCase();
            if (!string.equalsIgnoreCase("color")
                && !string.equalsIgnoreCase("friendlyfire")
                && !string.equalsIgnoreCase("seeFriendlyInvisibles")
                && !string.equalsIgnoreCase("nametagVisibility")
                && !string.equalsIgnoreCase("deathMessageVisibility")) {
                throw new IncorrectUsageException("commands.scoreboard.teams.option.usage");
            }

            if (args.length == 4) {
                if (string.equalsIgnoreCase("color")) {
                    throw new IncorrectUsageException("commands.scoreboard.teams.option.noValue", string, listArgs(Formatting.getNames(true, false)));
                } else if (string.equalsIgnoreCase("friendlyfire") || string.equalsIgnoreCase("seeFriendlyInvisibles")) {
                    throw new IncorrectUsageException("commands.scoreboard.teams.option.noValue", string, listArgs(Arrays.asList("true", "false")));
                } else if (!string.equalsIgnoreCase("nametagVisibility") && !string.equalsIgnoreCase("deathMessageVisibility")) {
                    throw new IncorrectUsageException("commands.scoreboard.teams.option.usage");
                } else {
                    throw new IncorrectUsageException("commands.scoreboard.teams.option.noValue", string, listArgs(AbstractTeam.Visibility.getKeys()));
                }
            } else {
                String string2 = args[index];
                if (string.equalsIgnoreCase("color")) {
                    Formatting formatting = Formatting.byName(string2);
                    if (formatting == null || formatting.isModifier()) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.option.noValue", string, listArgs(Formatting.getNames(true, false)));
                    }

                    team.setColor(formatting);
                    team.setPrefix(formatting.toString());
                    team.setSuffix(Formatting.RESET.toString());
                } else if (string.equalsIgnoreCase("friendlyfire")) {
                    if (!string2.equalsIgnoreCase("true") && !string2.equalsIgnoreCase("false")) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.option.noValue", string, listArgs(Arrays.asList("true", "false")));
                    }

                    team.setAllowFriendlyFire(string2.equalsIgnoreCase("true"));
                } else if (string.equalsIgnoreCase("seeFriendlyInvisibles")) {
                    if (!string2.equalsIgnoreCase("true") && !string2.equalsIgnoreCase("false")) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.option.noValue", string, listArgs(Arrays.asList("true", "false")));
                    }

                    team.setShowFriendlyInvisibles(string2.equalsIgnoreCase("true"));
                } else if (string.equalsIgnoreCase("nametagVisibility")) {
                    AbstractTeam.Visibility visibility = AbstractTeam.Visibility.byKey(string2);
                    if (visibility == null) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.option.noValue", string, listArgs(AbstractTeam.Visibility.getKeys()));
                    }

                    team.setNameTagVisibility(visibility);
                } else if (string.equalsIgnoreCase("deathMessageVisibility")) {
                    AbstractTeam.Visibility visibility2 = AbstractTeam.Visibility.byKey(string2);
                    if (visibility2 == null) {
                        throw new IncorrectUsageException("commands.scoreboard.teams.option.noValue", string, listArgs(AbstractTeam.Visibility.getKeys()));
                    }

                    team.setDeathMessageVisibility(visibility2);
                }

                sendSuccess(source, this, "commands.scoreboard.teams.option.success", string, team.getName(), string2);
            }
        }
    }

    protected void removeTeam(CommandSource source, String[] args, int index) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        Team team = this.getTeam(args[index]);
        if (team != null) {
            scoreboard.removeTeam(team);
            sendSuccess(source, this, "commands.scoreboard.teams.remove.success", team.getName());
        }
    }

    protected void listTeams(CommandSource source, String[] args, int index) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        if (args.length > index) {
            Team team = this.getTeam(args[index]);
            if (team == null) {
                return;
            }

            Collection<String> collection = team.getMembers();
            source.addResult(CommandResults.Type.QUERY_RESULT, collection.size());
            if (collection.size() <= 0) {
                throw new CommandException("commands.scoreboard.teams.list.player.empty", team.getName());
            }

            TranslatableText translatableText = new TranslatableText("commands.scoreboard.teams.list.player.count", collection.size(), team.getName());
            translatableText.getStyle().setColor(Formatting.DARK_GREEN);
            source.sendMessage(translatableText);
            source.sendMessage(new LiteralText(listArgs(collection.toArray())));
        } else {
            Collection<Team> collection2 = scoreboard.getTeams();
            source.addResult(CommandResults.Type.QUERY_RESULT, collection2.size());
            if (collection2.size() <= 0) {
                throw new CommandException("commands.scoreboard.teams.list.empty");
            }

            TranslatableText translatableText2 = new TranslatableText("commands.scoreboard.teams.list.count", collection2.size());
            translatableText2.getStyle().setColor(Formatting.DARK_GREEN);
            source.sendMessage(translatableText2);

            for (Team team2 : collection2) {
                source.sendMessage(
                    new TranslatableText("commands.scoreboard.teams.list.entry", team2.getName(), team2.getDisplayName(), team2.getMembers().size())
                );
            }
        }
    }

    protected void joinTeam(CommandSource source, String[] args, int index) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        String string = args[index++];
        Set<String> set = Sets.newHashSet();
        Set<String> set2 = Sets.newHashSet();
        if (source instanceof PlayerEntity && index == args.length) {
            String string2 = asPlayer(source).getName();
            if (scoreboard.addMemberToTeam(string2, string)) {
                set.add(string2);
            } else {
                set2.add(string2);
            }
        } else {
            while (index < args.length) {
                String string3 = args[index++];
                if (string3.startsWith("@")) {
                    for (Entity entity : parseEntities(source, string3)) {
                        String string4 = parseEntityName(source, entity.getUuid().toString());
                        if (scoreboard.addMemberToTeam(string4, string)) {
                            set.add(string4);
                        } else {
                            set2.add(string4);
                        }
                    }
                } else {
                    String string5 = parseEntityName(source, string3);
                    if (scoreboard.addMemberToTeam(string5, string)) {
                        set.add(string5);
                    } else {
                        set2.add(string5);
                    }
                }
            }
        }

        if (!set.isEmpty()) {
            source.addResult(CommandResults.Type.AFFECTED_ENTITIES, set.size());
            sendSuccess(source, this, "commands.scoreboard.teams.join.success", set.size(), string, listArgs(set.toArray(new String[set.size()])));
        }

        if (!set2.isEmpty()) {
            throw new CommandException("commands.scoreboard.teams.join.failure", set2.size(), string, listArgs(set2.toArray(new String[set2.size()])));
        }
    }

    protected void leaveTeam(CommandSource source, String[] args, int index) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        Set<String> set = Sets.newHashSet();
        Set<String> set2 = Sets.newHashSet();
        if (source instanceof PlayerEntity && index == args.length) {
            String string = asPlayer(source).getName();
            if (scoreboard.removeMemberFromTeam(string)) {
                set.add(string);
            } else {
                set2.add(string);
            }
        } else {
            while (index < args.length) {
                String string2 = args[index++];
                if (string2.startsWith("@")) {
                    for (Entity entity : parseEntities(source, string2)) {
                        String string3 = parseEntityName(source, entity.getUuid().toString());
                        if (scoreboard.removeMemberFromTeam(string3)) {
                            set.add(string3);
                        } else {
                            set2.add(string3);
                        }
                    }
                } else {
                    String string4 = parseEntityName(source, string2);
                    if (scoreboard.removeMemberFromTeam(string4)) {
                        set.add(string4);
                    } else {
                        set2.add(string4);
                    }
                }
            }
        }

        if (!set.isEmpty()) {
            source.addResult(CommandResults.Type.AFFECTED_ENTITIES, set.size());
            sendSuccess(source, this, "commands.scoreboard.teams.leave.success", set.size(), listArgs(set.toArray(new String[set.size()])));
        }

        if (!set2.isEmpty()) {
            throw new CommandException("commands.scoreboard.teams.leave.failure", set2.size(), listArgs(set2.toArray(new String[set2.size()])));
        }
    }

    protected void emptyTeam(CommandSource source, String[] args, int index) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        Team team = this.getTeam(args[index]);
        if (team != null) {
            Collection<String> collection = Lists.newArrayList(team.getMembers());
            source.addResult(CommandResults.Type.AFFECTED_ENTITIES, collection.size());
            if (collection.isEmpty()) {
                throw new CommandException("commands.scoreboard.teams.empty.alreadyEmpty", team.getName());
            }

            for (String string : collection) {
                scoreboard.removeMemberFromTeam(string, team);
            }

            sendSuccess(source, this, "commands.scoreboard.teams.empty.success", collection.size(), team.getName());
        }
    }

    protected void removeObjective(CommandSource source, String name) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        ScoreboardObjective scoreboardObjective = this.getObjective(name, false);
        scoreboard.removeObjective(scoreboardObjective);
        sendSuccess(source, this, "commands.scoreboard.objectives.remove.success", name);
    }

    protected void listObjectives(CommandSource source) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        Collection<ScoreboardObjective> collection = scoreboard.getObjectives();
        if (collection.size() <= 0) {
            throw new CommandException("commands.scoreboard.objectives.list.empty");
        }

        TranslatableText translatableText = new TranslatableText("commands.scoreboard.objectives.list.count", collection.size());
        translatableText.getStyle().setColor(Formatting.DARK_GREEN);
        source.sendMessage(translatableText);

        for (ScoreboardObjective scoreboardObjective : collection) {
            source.sendMessage(
                new TranslatableText(
                    "commands.scoreboard.objectives.list.entry",
                    scoreboardObjective.getName(),
                    scoreboardObjective.getDisplayName(),
                    scoreboardObjective.getCriterion().getName()
                )
            );
        }
    }

    protected void setDisplayObjective(CommandSource source, String[] args, int index) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        String string = args[index++];
        int i = Scoreboard.getDisplaySlot(string);
        ScoreboardObjective scoreboardObjective = null;
        if (args.length == 4) {
            scoreboardObjective = this.getObjective(args[index], false);
        }

        if (i < 0) {
            throw new CommandException("commands.scoreboard.objectives.setdisplay.invalidSlot", string);
        }

        scoreboard.setDisplayObjective(i, scoreboardObjective);
        if (scoreboardObjective != null) {
            sendSuccess(source, this, "commands.scoreboard.objectives.setdisplay.successSet", Scoreboard.getDisplayLocation(i), scoreboardObjective.getName());
        } else {
            sendSuccess(source, this, "commands.scoreboard.objectives.setdisplay.successCleared", Scoreboard.getDisplayLocation(i));
        }
    }

    protected void listPlayers(CommandSource source, String[] args, int index) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        if (args.length > index) {
            String string = parseEntityName(source, args[index]);
            Map<ScoreboardObjective, ScoreboardScore> map = scoreboard.getScores(string);
            source.addResult(CommandResults.Type.QUERY_RESULT, map.size());
            if (map.size() <= 0) {
                throw new CommandException("commands.scoreboard.players.list.player.empty", string);
            }

            TranslatableText translatableText = new TranslatableText("commands.scoreboard.players.list.player.count", map.size(), string);
            translatableText.getStyle().setColor(Formatting.DARK_GREEN);
            source.sendMessage(translatableText);

            for (ScoreboardScore scoreboardScore : map.values()) {
                source.sendMessage(
                    new TranslatableText(
                        "commands.scoreboard.players.list.player.entry",
                        scoreboardScore.get(),
                        scoreboardScore.getObjective().getDisplayName(),
                        scoreboardScore.getObjective().getName()
                    )
                );
            }
        } else {
            Collection<String> collection = scoreboard.getScoreOwners();
            source.addResult(CommandResults.Type.QUERY_RESULT, collection.size());
            if (collection.size() <= 0) {
                throw new CommandException("commands.scoreboard.players.list.empty");
            }

            TranslatableText translatableText2 = new TranslatableText("commands.scoreboard.players.list.count", collection.size());
            translatableText2.getStyle().setColor(Formatting.DARK_GREEN);
            source.sendMessage(translatableText2);
            source.sendMessage(new LiteralText(listArgs(collection.toArray())));
        }
    }

    protected void setScore(CommandSource source, String[] args, int index) throws CommandException {
        String string = args[index - 1];
        int i = index;
        String string2 = parseEntityName(source, args[index++]);
        if (string2.length() > 40) {
            throw new CommandSyntaxException("commands.scoreboard.players.name.tooLong", string2, 40);
        }

        ScoreboardObjective scoreboardObjective = this.getObjective(args[index++], true);
        int j = string.equalsIgnoreCase("set") ? parseInt(args[index++]) : parseInt(args[index++], 0);
        if (args.length > index) {
            Entity entity = parseEntity(source, args[i]);

            try {
                NbtCompound nbtCompound = SnbtParser.parse(parseString(args, index));
                NbtCompound nbtCompound2 = new NbtCompound();
                entity.writeNbtWithoutId(nbtCompound2);
                if (!NbtUtils.matches(nbtCompound, nbtCompound2, true)) {
                    throw new CommandException("commands.scoreboard.players.set.tagMismatch", string2);
                }
            } catch (NbtException nbtException) {
                throw new CommandException("commands.scoreboard.players.set.tagError", nbtException.getMessage());
            }
        }

        Scoreboard scoreboard = this.getScoreboard();
        ScoreboardScore scoreboardScore = scoreboard.getScore(string2, scoreboardObjective);
        if (string.equalsIgnoreCase("set")) {
            scoreboardScore.set(j);
        } else if (string.equalsIgnoreCase("add")) {
            scoreboardScore.increase(j);
        } else {
            scoreboardScore.decrease(j);
        }

        sendSuccess(source, this, "commands.scoreboard.players.set.success", scoreboardObjective.getName(), string2, scoreboardScore.get());
    }

    protected void resetScore(CommandSource source, String[] args, int index) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        String string = parseEntityName(source, args[index++]);
        if (args.length > index) {
            ScoreboardObjective scoreboardObjective = this.getObjective(args[index++], false);
            scoreboard.removeScore(string, scoreboardObjective);
            sendSuccess(source, this, "commands.scoreboard.players.resetscore.success", scoreboardObjective.getName(), string);
        } else {
            scoreboard.removeScore(string, null);
            sendSuccess(source, this, "commands.scoreboard.players.reset.success", string);
        }
    }

    protected void enableTrigger(CommandSource source, String[] args, int index) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        String string = parsePlayerName(source, args[index++]);
        if (string.length() > 40) {
            throw new CommandSyntaxException("commands.scoreboard.players.name.tooLong", string, 40);
        }

        ScoreboardObjective scoreboardObjective = this.getObjective(args[index], false);
        if (scoreboardObjective.getCriterion() != ScoreboardCriterion.TRIGGER) {
            throw new CommandException("commands.scoreboard.players.enable.noTrigger", scoreboardObjective.getName());
        }

        ScoreboardScore scoreboardScore = scoreboard.getScore(string, scoreboardObjective);
        scoreboardScore.setLocked(false);
        sendSuccess(source, this, "commands.scoreboard.players.enable.success", scoreboardObjective.getName(), string);
    }

    protected void testScore(CommandSource source, String[] args, int index) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        String string = parseEntityName(source, args[index++]);
        if (string.length() > 40) {
            throw new CommandSyntaxException("commands.scoreboard.players.name.tooLong", string, 40);
        }

        ScoreboardObjective scoreboardObjective = this.getObjective(args[index++], false);
        if (!scoreboard.hasScore(string, scoreboardObjective)) {
            throw new CommandException("commands.scoreboard.players.test.notFound", scoreboardObjective.getName(), string);
        }

        int i = args[index].equals("*") ? Integer.MIN_VALUE : parseInt(args[index]);
        index++;
        int j = index < args.length && !args[index].equals("*") ? parseInt(args[index], i) : Integer.MAX_VALUE;
        ScoreboardScore scoreboardScore = scoreboard.getScore(string, scoreboardObjective);
        if (scoreboardScore.get() >= i && scoreboardScore.get() <= j) {
            sendSuccess(source, this, "commands.scoreboard.players.test.success", scoreboardScore.get(), i, j);
        } else {
            throw new CommandException("commands.scoreboard.players.test.failed", scoreboardScore.get(), i, j);
        }
    }

    protected void modifyScore(CommandSource source, String[] args, int index) throws CommandException {
        Scoreboard scoreboard = this.getScoreboard();
        String string = parseEntityName(source, args[index++]);
        ScoreboardObjective scoreboardObjective = this.getObjective(args[index++], true);
        String string2 = args[index++];
        String string3 = parseEntityName(source, args[index++]);
        ScoreboardObjective scoreboardObjective2 = this.getObjective(args[index], false);
        if (string.length() > 40) {
            throw new CommandSyntaxException("commands.scoreboard.players.name.tooLong", string, 40);
        }

        if (string3.length() > 40) {
            throw new CommandSyntaxException("commands.scoreboard.players.name.tooLong", string3, 40);
        }

        ScoreboardScore scoreboardScore = scoreboard.getScore(string, scoreboardObjective);
        if (!scoreboard.hasScore(string3, scoreboardObjective2)) {
            throw new CommandException("commands.scoreboard.players.operation.notFound", scoreboardObjective2.getName(), string3);
        }

        ScoreboardScore scoreboardScore2 = scoreboard.getScore(string3, scoreboardObjective2);
        if (string2.equals("+=")) {
            scoreboardScore.set(scoreboardScore.get() + scoreboardScore2.get());
        } else if (string2.equals("-=")) {
            scoreboardScore.set(scoreboardScore.get() - scoreboardScore2.get());
        } else if (string2.equals("*=")) {
            scoreboardScore.set(scoreboardScore.get() * scoreboardScore2.get());
        } else if (string2.equals("/=")) {
            if (scoreboardScore2.get() != 0) {
                scoreboardScore.set(scoreboardScore.get() / scoreboardScore2.get());
            }
        } else if (string2.equals("%=")) {
            if (scoreboardScore2.get() != 0) {
                scoreboardScore.set(scoreboardScore.get() % scoreboardScore2.get());
            }
        } else if (string2.equals("=")) {
            scoreboardScore.set(scoreboardScore2.get());
        } else if (string2.equals("<")) {
            scoreboardScore.set(Math.min(scoreboardScore.get(), scoreboardScore2.get()));
        } else if (string2.equals(">")) {
            scoreboardScore.set(Math.max(scoreboardScore.get(), scoreboardScore2.get()));
        } else {
            if (!string2.equals("><")) {
                throw new CommandException("commands.scoreboard.players.operation.invalidOperation", string2);
            }

            int i = scoreboardScore.get();
            scoreboardScore.set(scoreboardScore2.get());
            scoreboardScore2.set(i);
        }

        sendSuccess(source, this, "commands.scoreboard.players.operation.success");
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return suggestMatching(args, "objectives", "players", "teams");
        }

        if (args[0].equalsIgnoreCase("objectives")) {
            if (args.length == 2) {
                return suggestMatching(args, "list", "add", "remove", "setdisplay");
            }

            if (args[1].equalsIgnoreCase("add")) {
                if (args.length == 4) {
                    Set<String> set = ScoreboardCriterion.BY_NAME.keySet();
                    return suggestMatching(args, set);
                }
            } else if (args[1].equalsIgnoreCase("remove")) {
                if (args.length == 3) {
                    return suggestMatching(args, this.getObjectives(false));
                }
            } else if (args[1].equalsIgnoreCase("setdisplay")) {
                if (args.length == 3) {
                    return suggestMatching(args, Scoreboard.getDisplayLocations());
                }

                if (args.length == 4) {
                    return suggestMatching(args, this.getObjectives(false));
                }
            }
        } else if (args[0].equalsIgnoreCase("players")) {
            if (args.length == 2) {
                return suggestMatching(args, "set", "add", "remove", "reset", "list", "enable", "test", "operation");
            }

            if (!args[1].equalsIgnoreCase("set")
                && !args[1].equalsIgnoreCase("add")
                && !args[1].equalsIgnoreCase("remove")
                && !args[1].equalsIgnoreCase("reset")) {
                if (args[1].equalsIgnoreCase("enable")) {
                    if (args.length == 3) {
                        return suggestMatching(args, MinecraftServer.getInstance().getPlayerNames());
                    }

                    if (args.length == 4) {
                        return suggestMatching(args, this.getTriggers());
                    }
                } else if (!args[1].equalsIgnoreCase("list") && !args[1].equalsIgnoreCase("test")) {
                    if (args[1].equalsIgnoreCase("operation")) {
                        if (args.length == 3) {
                            return suggestMatching(args, this.getScoreboard().getScoreOwners());
                        }

                        if (args.length == 4) {
                            return suggestMatching(args, this.getObjectives(true));
                        }

                        if (args.length == 5) {
                            return suggestMatching(args, "+=", "-=", "*=", "/=", "%=", "=", "<", ">", "><");
                        }

                        if (args.length == 6) {
                            return suggestMatching(args, MinecraftServer.getInstance().getPlayerNames());
                        }

                        if (args.length == 7) {
                            return suggestMatching(args, this.getObjectives(false));
                        }
                    }
                } else {
                    if (args.length == 3) {
                        return suggestMatching(args, this.getScoreboard().getScoreOwners());
                    }

                    if (args.length == 4 && args[1].equalsIgnoreCase("test")) {
                        return suggestMatching(args, this.getObjectives(false));
                    }
                }
            } else {
                if (args.length == 3) {
                    return suggestMatching(args, MinecraftServer.getInstance().getPlayerNames());
                }

                if (args.length == 4) {
                    return suggestMatching(args, this.getObjectives(true));
                }
            }
        } else if (args[0].equalsIgnoreCase("teams")) {
            if (args.length == 2) {
                return suggestMatching(args, "add", "remove", "join", "leave", "empty", "list", "option");
            }

            if (args[1].equalsIgnoreCase("join")) {
                if (args.length == 3) {
                    return suggestMatching(args, this.getScoreboard().getTeamNames());
                }

                if (args.length >= 4) {
                    return suggestMatching(args, MinecraftServer.getInstance().getPlayerNames());
                }
            } else {
                if (args[1].equalsIgnoreCase("leave")) {
                    return suggestMatching(args, MinecraftServer.getInstance().getPlayerNames());
                }

                if (!args[1].equalsIgnoreCase("empty") && !args[1].equalsIgnoreCase("list") && !args[1].equalsIgnoreCase("remove")) {
                    if (args[1].equalsIgnoreCase("option")) {
                        if (args.length == 3) {
                            return suggestMatching(args, this.getScoreboard().getTeamNames());
                        }

                        if (args.length == 4) {
                            return suggestMatching(args, "color", "friendlyfire", "seeFriendlyInvisibles", "nametagVisibility", "deathMessageVisibility");
                        }

                        if (args.length == 5) {
                            if (args[3].equalsIgnoreCase("color")) {
                                return suggestMatching(args, Formatting.getNames(true, false));
                            }

                            if (args[3].equalsIgnoreCase("nametagVisibility") || args[3].equalsIgnoreCase("deathMessageVisibility")) {
                                return suggestMatching(args, AbstractTeam.Visibility.getKeys());
                            }

                            if (args[3].equalsIgnoreCase("friendlyfire") || args[3].equalsIgnoreCase("seeFriendlyInvisibles")) {
                                return suggestMatching(args, "true", "false");
                            }
                        }
                    }
                } else if (args.length == 3) {
                    return suggestMatching(args, this.getScoreboard().getTeamNames());
                }
            }
        }

        return null;
    }

    protected List<String> getObjectives(boolean write) {
        Collection<ScoreboardObjective> collection = this.getScoreboard().getObjectives();
        List<String> list = Lists.newArrayList();

        for (ScoreboardObjective scoreboardObjective : collection) {
            if (!write || !scoreboardObjective.getCriterion().isReadOnly()) {
                list.add(scoreboardObjective.getName());
            }
        }

        return list;
    }

    protected List<String> getTriggers() {
        Collection<ScoreboardObjective> collection = this.getScoreboard().getObjectives();
        List<String> list = Lists.newArrayList();

        for (ScoreboardObjective scoreboardObjective : collection) {
            if (scoreboardObjective.getCriterion() == ScoreboardCriterion.TRIGGER) {
                list.add(scoreboardObjective.getName());
            }
        }

        return list;
    }

    @Override
    public boolean hasTargetSelectorAt(String[] args, int index) {
        if (!args[0].equalsIgnoreCase("players")) {
            return args[0].equalsIgnoreCase("teams") ? index == 2 : false;
        } else {
            return args.length > 1 && args[1].equalsIgnoreCase("operation") ? index == 2 || index == 5 : index == 2;
        }
    }
}
