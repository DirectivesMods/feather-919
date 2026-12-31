package net.minecraft.client.resource.language;

import com.google.common.base.Splitter;
import com.google.common.collect.Iterables;
import com.google.common.collect.Maps;
import java.io.IOException;
import java.io.InputStream;
import java.util.IllegalFormatException;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.client.resource.Resource;
import net.minecraft.client.resource.manager.ResourceManager;
import net.minecraft.resource.Identifier;
import org.apache.commons.io.Charsets;
import org.apache.commons.io.IOUtils;

public class Locale {
    private static final Splitter SPLITTER = Splitter.on('=').limit(2);
    private static final Pattern ILLEGAL_CHARACTERS_PATTERN = Pattern.compile("%(\\d+\\$)?[\\d\\.]*[df]");
    Map<String, String> translations = Maps.newHashMap();
    private boolean unicode;

    public synchronized void reload(ResourceManager resourceManager, List<String> languageCodes) {
        this.translations.clear();

        for (String string : languageCodes) {
            String string2 = String.format("lang/%s.lang", string);

            for (String string3 : resourceManager.getNamespaces()) {
                try {
                    this.loadFromResources(resourceManager.getResources(new Identifier(string3, string2)));
                } catch (IOException var9) {
                }
            }
        }

        this.checkUnicodeUsage();
    }

    public boolean isUnicode() {
        return this.unicode;
    }

    private void checkUnicodeUsage() {
        this.unicode = false;
        int i = 0;
        int j = 0;

        for (String string : this.translations.values()) {
            int k = string.length();
            j += k;

            for (int l = 0; l < k; l++) {
                if (string.charAt(l) >= 256) {
                    i++;
                }
            }
        }

        float f = (float)i / j;
        this.unicode = f > 0.1;
    }

    private void loadFromResources(List<Resource> resources) throws IOException {
        for (Resource resource : resources) {
            InputStream inputStream = resource.asStream();

            try {
                this.loadFrom(inputStream);
            } finally {
                IOUtils.closeQuietly(inputStream);
            }
        }
    }

    private void loadFrom(InputStream is) throws IOException {
        for (String string : IOUtils.readLines(is, Charsets.UTF_8)) {
            if (!string.isEmpty() && string.charAt(0) != '#') {
                String[] strings = Iterables.toArray(SPLITTER.split(string), String.class);
                if (strings != null && strings.length == 2) {
                    String string2 = strings[0];
                    String string3 = ILLEGAL_CHARACTERS_PATTERN.matcher(strings[1]).replaceAll("%$1s");
                    this.translations.put(string2, string3);
                }
            }
        }
    }

    private String getTranslationOrKey(String key) {
        String string = this.translations.get(key);
        return string == null ? key : string;
    }

    public String translate(String key, Object[] args) {
        String string = this.getTranslationOrKey(key);

        try {
            return String.format(string, args);
        } catch (IllegalFormatException illegalFormatException) {
            return "Format error: " + string;
        }
    }
}
