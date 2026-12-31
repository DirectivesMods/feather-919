package net.minecraft;

public class SharedConstants {
    public static final char[] INVALID_FILE_CHARS = new char[]{'/', '\n', '\r', '\t', '\u0000', '\f', '`', '?', '*', '\\', '<', '>', '|', '"', ':'};

    public static boolean isValidChatChar(char chr) {
        return chr != 167 && chr >= ' ' && chr != 127;
    }

    public static String stripInvalidChars(String s) {
        StringBuilder stringBuilder = new StringBuilder();

        for (char c : s.toCharArray()) {
            if (isValidChatChar(c)) {
                stringBuilder.append(c);
            }
        }

        return stringBuilder.toString();
    }
}
