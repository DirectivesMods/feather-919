package net.minecraft.server.command.source;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ScoreboardScore;
import net.minecraft.server.command.AbstractCommand;
import net.minecraft.server.command.exception.EntityNotFoundException;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;

public class CommandResults {
    private static final int TYPE_COUNT = CommandResults.Type.values().length;
    private static final String[] EMPTY = new String[TYPE_COUNT];
    private String[] lastSourceByType = EMPTY;
    private String[] lastObjectiveByType = EMPTY;

    public void add(CommandSource source, CommandResults.Type type, int result) {
        String string = this.lastSourceByType[type.getId()];
        if (string != null) {
            CommandSource commandSource = new CommandSource() {
                @Override
                public String getName() {
                    return source.getName();
                }

                @Override
                public Text getDisplayName() {
                    return source.getDisplayName();
                }

                @Override
                public void sendMessage(Text message) {
                    source.sendMessage(message);
                }

                @Override
                public boolean canUseCommand(int permissionLevel, String command) {
                    return true;
                }

                @Override
                public BlockPos getCommandSourceBlockPos() {
                    return source.getCommandSourceBlockPos();
                }

                @Override
                public Vec3d getCommandSourcePos() {
                    return source.getCommandSourcePos();
                }

                @Override
                public World getCommandSourceWorld() {
                    return source.getCommandSourceWorld();
                }

                @Override
                public Entity asEntity() {
                    return source.asEntity();
                }

                @Override
                public boolean sendCommandSuccessToOps() {
                    return source.sendCommandSuccessToOps();
                }

                @Override
                public void addResult(CommandResults.Type type, int resultx) {
                    source.addResult(type, resultx);
                }
            };

            String string2;
            try {
                string2 = AbstractCommand.parseEntityName(commandSource, string);
            } catch (EntityNotFoundException entityNotFoundException) {
                return;
            }

            String string4 = this.lastObjectiveByType[type.getId()];
            if (string4 != null) {
                Scoreboard scoreboard = source.getCommandSourceWorld().getScoreboard();
                ScoreboardObjective scoreboardObjective = scoreboard.getObjective(string4);
                if (scoreboardObjective != null) {
                    if (scoreboard.hasScore(string2, scoreboardObjective)) {
                        ScoreboardScore scoreboardScore = scoreboard.getScore(string2, scoreboardObjective);
                        scoreboardScore.set(result);
                    }
                }
            }
        }
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt.contains("CommandStats", NbtTypes.COMPOUND)) {
            NbtCompound nbtCompound = nbt.getCompound("CommandStats");

            for (CommandResults.Type type : CommandResults.Type.values()) {
                String string = type.getName() + "Name";
                String string2 = type.getName() + "Objective";
                if (nbtCompound.contains(string, NbtTypes.STRING) && nbtCompound.contains(string2, NbtTypes.STRING)) {
                    String string3 = nbtCompound.getString(string);
                    String string4 = nbtCompound.getString(string2);
                    updateSourceAndObjective(this, type, string3, string4);
                }
            }
        }
    }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound nbtCompound = new NbtCompound();

        for (CommandResults.Type type : CommandResults.Type.values()) {
            String string = this.lastSourceByType[type.getId()];
            String string2 = this.lastObjectiveByType[type.getId()];
            if (string != null && string2 != null) {
                nbtCompound.putString(type.getName() + "Name", string);
                nbtCompound.putString(type.getName() + "Objective", string2);
            }
        }

        if (!nbtCompound.isEmpty()) {
            nbt.put("CommandStats", nbtCompound);
        }
    }

    public static void updateSourceAndObjective(CommandResults results, CommandResults.Type type, String source, String objective) {
        if (source != null && source.length() != 0 && objective != null && objective.length() != 0) {
            if (results.lastSourceByType == EMPTY || results.lastObjectiveByType == EMPTY) {
                results.lastSourceByType = new String[TYPE_COUNT];
                results.lastObjectiveByType = new String[TYPE_COUNT];
            }

            results.lastSourceByType[type.getId()] = source;
            results.lastObjectiveByType[type.getId()] = objective;
        } else {
            clearSourceAndObjective(results, type);
        }
    }

    private static void clearSourceAndObjective(CommandResults results, CommandResults.Type type) {
        if (results.lastSourceByType != EMPTY && results.lastObjectiveByType != EMPTY) {
            results.lastSourceByType[type.getId()] = null;
            results.lastObjectiveByType[type.getId()] = null;
            boolean bl = true;

            for (CommandResults.Type type2 : CommandResults.Type.values()) {
                if (results.lastSourceByType[type2.getId()] != null && results.lastObjectiveByType[type2.getId()] != null) {
                    bl = false;
                    break;
                }
            }

            if (bl) {
                results.lastSourceByType = EMPTY;
                results.lastObjectiveByType = EMPTY;
            }
        }
    }

    public void copy(CommandResults results) {
        for (CommandResults.Type type : CommandResults.Type.values()) {
            updateSourceAndObjective(this, type, results.lastSourceByType[type.getId()], results.lastObjectiveByType[type.getId()]);
        }
    }

    public enum Type {
        SUCCESS_COUNT(0, "SuccessCount"),
        AFFECTED_BLOCKS(1, "AffectedBlocks"),
        AFFECTED_ENTITIES(2, "AffectedEntities"),
        AFFECTED_ITEMS(3, "AffectedItems"),
        QUERY_RESULT(4, "QueryResult");

        final int id;
        final String name;

        Type(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() {
            return this.id;
        }

        public String getName() {
            return this.name;
        }

        public static String[] getNames() {
            String[] strings = new String[values().length];
            int i = 0;

            for (CommandResults.Type type : values()) {
                strings[i++] = type.getName();
            }

            return strings;
        }

        public static CommandResults.Type byName(String name) {
            for (CommandResults.Type type : values()) {
                if (type.getName().equals(name)) {
                    return type;
                }
            }

            return null;
        }
    }
}
