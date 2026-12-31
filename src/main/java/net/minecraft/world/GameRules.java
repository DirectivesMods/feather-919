package net.minecraft.world;

import java.util.Set;
import java.util.TreeMap;
import net.minecraft.nbt.NbtCompound;

public class GameRules {
    private TreeMap<String, GameRules.Value> values = new TreeMap<>();

    public GameRules() {
        this.add("doFireTick", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("mobGriefing", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("keepInventory", "false", GameRules.Type.BOOLEAN_VALUE);
        this.add("doMobSpawning", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("doMobLoot", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("doTileDrops", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("doEntityDrops", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("commandBlockOutput", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("naturalRegeneration", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("doDaylightCycle", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("logAdminCommands", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("showDeathMessages", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("randomTickSpeed", "3", GameRules.Type.NUMERICAL_VALUE);
        this.add("sendCommandFeedback", "true", GameRules.Type.BOOLEAN_VALUE);
        this.add("reducedDebugInfo", "false", GameRules.Type.BOOLEAN_VALUE);
    }

    public void add(String name, String defaultValue, GameRules.Type type) {
        this.values.put(name, new GameRules.Value(defaultValue, type));
    }

    public void set(String name, String value) {
        GameRules.Value value2 = this.values.get(name);
        if (value2 != null) {
            value2.set(value);
        } else {
            this.add(name, value, GameRules.Type.ANY_VALUE);
        }
    }

    public String get(String name) {
        GameRules.Value value = this.values.get(name);
        return value != null ? value.get() : "";
    }

    public boolean getBoolean(String name) {
        GameRules.Value value = this.values.get(name);
        return value != null ? value.getBoolean() : false;
    }

    public int getInt(String name) {
        GameRules.Value value = this.values.get(name);
        return value != null ? value.getInt() : 0;
    }

    public NbtCompound toNbt() {
        NbtCompound nbtCompound = new NbtCompound();

        for (String string : this.values.keySet()) {
            GameRules.Value value = this.values.get(string);
            nbtCompound.putString(string, value.get());
        }

        return nbtCompound;
    }

    public void readNbt(NbtCompound nbt) {
        for (String string : nbt.getKeys()) {
            String string2 = string;
            String string3 = nbt.getString(string);
            this.set(string2, string3);
        }
    }

    public String[] getAll() {
        Set<String> set = this.values.keySet();
        return set.toArray(new String[set.size()]);
    }

    public boolean contains(String name) {
        return this.values.containsKey(name);
    }

    public boolean isType(String name, GameRules.Type type) {
        GameRules.Value value = this.values.get(name);
        return value != null && (value.getType() == type || type == GameRules.Type.ANY_VALUE);
    }

    public enum Type {
        ANY_VALUE,
        BOOLEAN_VALUE,
        NUMERICAL_VALUE;
    }

    static class Value {
        private String value;
        private boolean booleanValue;
        private int intValue;
        private double doubleValue;
        private final GameRules.Type type;

        public Value(String value, GameRules.Type type) {
            this.type = type;
            this.set(value);
        }

        public void set(String value) {
            this.value = value;
            this.booleanValue = Boolean.parseBoolean(value);
            this.intValue = this.booleanValue ? 1 : 0;

            try {
                this.intValue = Integer.parseInt(value);
            } catch (NumberFormatException var4) {
            }

            try {
                this.doubleValue = Double.parseDouble(value);
            } catch (NumberFormatException var3) {
            }
        }

        public String get() {
            return this.value;
        }

        public boolean getBoolean() {
            return this.booleanValue;
        }

        public int getInt() {
            return this.intValue;
        }

        public GameRules.Type getType() {
            return this.type;
        }
    }
}
