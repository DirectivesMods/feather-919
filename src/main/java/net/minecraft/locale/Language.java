package net.minecraft.locale;

import com.google.common.base.Splitter;
import com.google.common.collect.Iterables;
import com.google.common.collect.Maps;
import java.io.IOException;
import java.io.InputStream;
import java.util.IllegalFormatException;
import java.util.Map;
import java.util.regex.Pattern;
import org.apache.commons.io.Charsets;
import org.apache.commons.io.IOUtils;

public class Language {
    private static final Pattern ILLEGAL_CHARACTERS_PATTERN = Pattern.compile("%(\\d+\\$)?[\\d\\.]*[df]");
    private static final Splitter TRANSLATION_SPLITTER = Splitter.on('=').limit(2);
    private static Language INSTANCE = new Language();
    private final Map<String, String> translations = Maps.newHashMap();
    private long lastUpdateTime;

    public Language() {
        try {
            InputStream inputStream = Language.class.getResourceAsStream("/assets/minecraft/lang/en_US.lang");

            for (String string : IOUtils.readLines(inputStream, Charsets.UTF_8)) {
                if (!string.isEmpty() && string.charAt(0) != '#') {
                    String[] strings = Iterables.toArray(TRANSLATION_SPLITTER.split(string), String.class);
                    if (strings != null && strings.length == 2) {
                        String string2 = strings[0];
                        String string3 = ILLEGAL_CHARACTERS_PATTERN.matcher(strings[1]).replaceAll("%$1s");
                        this.translations.put(string2, string3);
                    }
                }
            }

            this.lastUpdateTime = System.currentTimeMillis();
        } catch (IOException var7) {
        }
    }

    static Language getInstance() {
        return INSTANCE;
    }

    public static synchronized void setTranslations(Map<String, String> translations) {
        INSTANCE.translations.clear();
        INSTANCE.translations.putAll(translations);
        INSTANCE.lastUpdateTime = System.currentTimeMillis();
    }

    public synchronized String translate(String key) {
        return this.getTranslationOrKey(key);
    }

    public synchronized String translate(String key, Object... args) {
        String string = this.getTranslationOrKey(key);

        try {
            return String.format(string, args);
        } catch (IllegalFormatException illegalFormatException) {
            return "Format error: " + string;
        }
    }

    private String getTranslationOrKey(String key) {
        String string = this.translations.get(key);
        return string == null ? key : string;
    }

    public synchronized boolean hasTranslation(String key) {
        return this.translations.containsKey(key);
    }

    public long getLastUpdateTime() {
        return this.lastUpdateTime;
    }
}
