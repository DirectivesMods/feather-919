package net.minecraft.nbt;

import com.google.common.base.Splitter;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import java.util.List;
import java.util.Stack;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SnbtParser {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Pattern PRIMITIVE_PATTERN = Pattern.compile("\\[[-+\\d|,\\s]+\\]");

    public static NbtCompound parse(String rawNbt) throws NbtException {
        rawNbt = rawNbt.trim();
        if (!rawNbt.startsWith("{")) {
            throw new NbtException("Invalid tag encountered, expected '{' as first char.");
        } else if (getTopElementCount(rawNbt) != 1) {
            throw new NbtException("Encountered multiple top tags, only one expected");
        } else {
            return (NbtCompound)parseNbtEntry("tag", rawNbt).getValue();
        }
    }

    static int getTopElementCount(String rawNbt) throws NbtException {
        int i = 0;
        boolean bl = false;
        Stack<Character> stack = new Stack<>();

        for (int j = 0; j < rawNbt.length(); j++) {
            char c = rawNbt.charAt(j);
            if (c == '"') {
                if (isEscaped(rawNbt, j)) {
                    if (!bl) {
                        throw new NbtException("Illegal use of \\\": " + rawNbt);
                    }
                } else {
                    bl = !bl;
                }
            } else if (!bl) {
                if (c != '{' && c != '[') {
                    if (c == '}' && (stack.isEmpty() || stack.pop() != '{')) {
                        throw new NbtException("Unbalanced curly brackets {}: " + rawNbt);
                    }

                    if (c == ']' && (stack.isEmpty() || stack.pop() != '[')) {
                        throw new NbtException("Unbalanced square brackets []: " + rawNbt);
                    }
                } else {
                    if (stack.isEmpty()) {
                        i++;
                    }

                    stack.push(c);
                }
            }
        }

        if (bl) {
            throw new NbtException("Unbalanced quotation: " + rawNbt);
        }

        if (!stack.isEmpty()) {
            throw new NbtException("Unbalanced brackets: " + rawNbt);
        }

        if (i == 0 && !rawNbt.isEmpty()) {
            i = 1;
        }

        return i;
    }

    static SnbtParser.Entry parseNbtEntry(String... rawEntry) throws NbtException {
        return parseNbtEntry(rawEntry[0], rawEntry[1]);
    }

    static SnbtParser.Entry parseNbtEntry(String key, String rawElement) throws NbtException {
        rawElement = rawElement.trim();
        if (rawElement.startsWith("{")) {
            rawElement = rawElement.substring(1, rawElement.length() - 1);
            SnbtParser.CompoundEntry compoundEntry = new SnbtParser.CompoundEntry(key);

            while (rawElement.length() > 0) {
                String string = getNextEntry(rawElement, true);
                if (string.length() > 0) {
                    boolean bl = false;
                    compoundEntry.entries.add(parseNbtEntry(string, bl));
                }

                if (rawElement.length() < string.length() + 1) {
                    break;
                }

                char c = rawElement.charAt(string.length());
                if (c != ',' && c != '{' && c != '}' && c != '[' && c != ']') {
                    throw new NbtException("Unexpected token '" + c + "' at: " + rawElement.substring(string.length()));
                }

                rawElement = rawElement.substring(string.length() + 1);
            }

            return compoundEntry;
        } else if (rawElement.startsWith("[") && !PRIMITIVE_PATTERN.matcher(rawElement).matches()) {
            rawElement = rawElement.substring(1, rawElement.length() - 1);
            SnbtParser.ListEntry listEntry = new SnbtParser.ListEntry(key);

            while (rawElement.length() > 0) {
                String string2 = getNextEntry(rawElement, false);
                if (string2.length() > 0) {
                    boolean bl2 = true;
                    listEntry.entries.add(parseNbtEntry(string2, bl2));
                }

                if (rawElement.length() < string2.length() + 1) {
                    break;
                }

                char d = rawElement.charAt(string2.length());
                if (d != ',' && d != '{' && d != '}' && d != '[' && d != ']') {
                    throw new NbtException("Unexpected token '" + d + "' at: " + rawElement.substring(string2.length()));
                }

                rawElement = rawElement.substring(string2.length() + 1);
            }

            return listEntry;
        } else {
            return new SnbtParser.PrimitiveEntry(key, rawElement);
        }
    }

    private static SnbtParser.Entry parseNbtEntry(String rawEntry, boolean allowNoSeparator) throws NbtException {
        String string = getKey(rawEntry, allowNoSeparator);
        String string2 = getValue(rawEntry, allowNoSeparator);
        return parseNbtEntry(string, string2);
    }

    private static String getNextEntry(String rawNbt, boolean expectSeparator) throws NbtException {
        int i = findSeparator(rawNbt, ':');
        int j = findSeparator(rawNbt, ',');
        if (expectSeparator) {
            if (i == -1) {
                throw new NbtException("Unable to locate name/value separator for string: " + rawNbt);
            }

            if (j != -1 && j < i) {
                throw new NbtException("Name error at: " + rawNbt);
            }
        } else if (i == -1 || i > j) {
            i = -1;
        }

        return getNextEntry(rawNbt, i);
    }

    private static String getNextEntry(String rawNbt, int separatorIndex) throws NbtException {
        Stack<Character> stack = new Stack<>();
        int i = separatorIndex + 1;
        boolean bl = false;
        boolean bl2 = false;
        boolean bl3 = false;
        int j = 0;

        while (i < rawNbt.length()) {
            char c = rawNbt.charAt(i);
            if (c == '"') {
                if (isEscaped(rawNbt, i)) {
                    if (!bl) {
                        throw new NbtException("Illegal use of \\\": " + rawNbt);
                    }
                } else {
                    bl = !bl;
                    if (bl && !bl3) {
                        bl2 = true;
                    }

                    if (!bl) {
                        j = i;
                    }
                }
            } else if (!bl) {
                if (c != '{' && c != '[') {
                    if (c == '}' && (stack.isEmpty() || stack.pop() != '{')) {
                        throw new NbtException("Unbalanced curly brackets {}: " + rawNbt);
                    }

                    if (c == ']' && (stack.isEmpty() || stack.pop() != '[')) {
                        throw new NbtException("Unbalanced square brackets []: " + rawNbt);
                    }

                    if (c == ',' && stack.isEmpty()) {
                        return rawNbt.substring(0, i);
                    }
                } else {
                    stack.push(c);
                }
            }

            if (!Character.isWhitespace(c)) {
                if (!bl && bl2 && j != i) {
                    return rawNbt.substring(0, j + 1);
                }

                bl3 = true;
            }

            i++;
        }

        return rawNbt.substring(0, i);
    }

    private static String getKey(String rawEntry, boolean allowNoSeparator) throws NbtException {
        if (allowNoSeparator) {
            rawEntry = rawEntry.trim();
            if (rawEntry.startsWith("{") || rawEntry.startsWith("[")) {
                return "";
            }
        }

        int i = findSeparator(rawEntry, ':');
        if (i != -1) {
            return rawEntry.substring(0, i).trim();
        } else if (allowNoSeparator) {
            return "";
        } else {
            throw new NbtException("Unable to locate name/value separator for string: " + rawEntry);
        }
    }

    private static String getValue(String rawEntry, boolean allowNoSeparator) throws NbtException {
        if (allowNoSeparator) {
            rawEntry = rawEntry.trim();
            if (rawEntry.startsWith("{") || rawEntry.startsWith("[")) {
                return rawEntry;
            }
        }

        int i = findSeparator(rawEntry, ':');
        if (i != -1) {
            return rawEntry.substring(i + 1).trim();
        } else if (allowNoSeparator) {
            return rawEntry;
        } else {
            throw new NbtException("Unable to locate name/value separator for string: " + rawEntry);
        }
    }

    private static int findSeparator(String rawNbt, char chr) {
        int i = 0;
        boolean bl = true;

        while (i < rawNbt.length()) {
            char c = rawNbt.charAt(i);
            if (c == '"') {
                if (!isEscaped(rawNbt, i)) {
                    bl = !bl;
                }
            } else if (bl) {
                if (c == chr) {
                    return i;
                }

                if (c == '{' || c == '[') {
                    return -1;
                }
            }

            i++;
        }

        return -1;
    }

    private static boolean isEscaped(String rawNbt, int index) {
        return index > 0 && rawNbt.charAt(index - 1) == '\\' && !isEscaped(rawNbt, index - 1);
    }

    static class CompoundEntry extends SnbtParser.Entry {
        protected List<SnbtParser.Entry> entries = Lists.newArrayList();

        public CompoundEntry(String key) {
            this.key = key;
        }

        @Override
        public NbtElement getValue() throws NbtException {
            NbtCompound nbtCompound = new NbtCompound();

            for (SnbtParser.Entry entry : this.entries) {
                nbtCompound.put(entry.key, entry.getValue());
            }

            return nbtCompound;
        }
    }

    abstract static class Entry {
        protected String key;

        public abstract NbtElement getValue() throws NbtException;
    }

    static class ListEntry extends SnbtParser.Entry {
        protected List<SnbtParser.Entry> entries = Lists.newArrayList();

        public ListEntry(String key) {
            this.key = key;
        }

        @Override
        public NbtElement getValue() throws NbtException {
            NbtList nbtList = new NbtList();

            for (SnbtParser.Entry entry : this.entries) {
                nbtList.addElement(entry.getValue());
            }

            return nbtList;
        }
    }

    static class PrimitiveEntry extends SnbtParser.Entry {
        private static final Pattern DOUBLE_WITH_SUFFIX_PATTERN = Pattern.compile("[-+]?[0-9]*\\.?[0-9]+[d|D]");
        private static final Pattern FLOAT_PATTERN = Pattern.compile("[-+]?[0-9]*\\.?[0-9]+[f|F]");
        private static final Pattern BYTE_PATTERN = Pattern.compile("[-+]?[0-9]+[b|B]");
        private static final Pattern LONG_PATTERN = Pattern.compile("[-+]?[0-9]+[l|L]");
        private static final Pattern SHORT_PATTERN = Pattern.compile("[-+]?[0-9]+[s|S]");
        private static final Pattern INT_PATTERN = Pattern.compile("[-+]?[0-9]+");
        private static final Pattern DOUBLE_PATTERN = Pattern.compile("[-+]?[0-9]*\\.?[0-9]+");
        private static final Splitter LIST_ELEMENT_SPLITTER = Splitter.on(',').omitEmptyStrings();
        protected String rawValue;

        public PrimitiveEntry(String key, String rawValue) {
            this.key = key;
            this.rawValue = rawValue;
        }

        @Override
        public NbtElement getValue() throws NbtException {
            try {
                if (DOUBLE_WITH_SUFFIX_PATTERN.matcher(this.rawValue).matches()) {
                    return new NbtDouble(Double.parseDouble(this.rawValue.substring(0, this.rawValue.length() - 1)));
                }

                if (FLOAT_PATTERN.matcher(this.rawValue).matches()) {
                    return new NbtFloat(Float.parseFloat(this.rawValue.substring(0, this.rawValue.length() - 1)));
                }

                if (BYTE_PATTERN.matcher(this.rawValue).matches()) {
                    return new NbtByte(Byte.parseByte(this.rawValue.substring(0, this.rawValue.length() - 1)));
                }

                if (LONG_PATTERN.matcher(this.rawValue).matches()) {
                    return new NbtLong(Long.parseLong(this.rawValue.substring(0, this.rawValue.length() - 1)));
                }

                if (SHORT_PATTERN.matcher(this.rawValue).matches()) {
                    return new NbtShort(Short.parseShort(this.rawValue.substring(0, this.rawValue.length() - 1)));
                }

                if (INT_PATTERN.matcher(this.rawValue).matches()) {
                    return new NbtInt(Integer.parseInt(this.rawValue));
                }

                if (DOUBLE_PATTERN.matcher(this.rawValue).matches()) {
                    return new NbtDouble(Double.parseDouble(this.rawValue));
                }

                if (this.rawValue.equalsIgnoreCase("true") || this.rawValue.equalsIgnoreCase("false")) {
                    return new NbtByte((byte)(Boolean.parseBoolean(this.rawValue) ? 1 : 0));
                }
            } catch (NumberFormatException numberFormatException) {
                this.rawValue = this.rawValue.replaceAll("\\\\\"", "\"");
                return new NbtString(this.rawValue);
            }

            if (this.rawValue.startsWith("[") && this.rawValue.endsWith("]")) {
                String string = this.rawValue.substring(1, this.rawValue.length() - 1);
                String[] strings = Iterables.toArray(LIST_ELEMENT_SPLITTER.split(string), String.class);

                try {
                    int[] is = new int[strings.length];

                    for (int i = 0; i < strings.length; i++) {
                        is[i] = Integer.parseInt(strings[i].trim());
                    }

                    return new NbtIntArray(is);
                } catch (NumberFormatException numberFormatException2) {
                    return new NbtString(this.rawValue);
                }
            } else {
                if (this.rawValue.startsWith("\"") && this.rawValue.endsWith("\"")) {
                    this.rawValue = this.rawValue.substring(1, this.rawValue.length() - 1);
                }

                this.rawValue = this.rawValue.replaceAll("\\\\\"", "\"");
                StringBuilder stringBuilder = new StringBuilder();

                for (int j = 0; j < this.rawValue.length(); j++) {
                    if (j < this.rawValue.length() - 1 && this.rawValue.charAt(j) == '\\' && this.rawValue.charAt(j + 1) == '\\') {
                        stringBuilder.append('\\');
                        j++;
                    } else {
                        stringBuilder.append(this.rawValue.charAt(j));
                    }
                }

                return new NbtString(stringBuilder.toString());
            }
        }
    }
}
