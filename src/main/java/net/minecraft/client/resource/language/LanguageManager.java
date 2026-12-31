package net.minecraft.client.resource.language;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import net.minecraft.client.resource.manager.ResourceManager;
import net.minecraft.client.resource.manager.ResourceReloadListener;
import net.minecraft.client.resource.metadata.LanguageMetadata;
import net.minecraft.client.resource.metadata.ResourceMetadataSerializers;
import net.minecraft.client.resource.pack.ResourcePack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class LanguageManager implements ResourceReloadListener {
    private static final Logger LOGGER = LogManager.getLogger();
    private final ResourceMetadataSerializers metadataSerializers;
    private String currentCode;
    protected static final Locale LOCALE = new Locale();
    private Map<String, Language> languages = Maps.newHashMap();

    public LanguageManager(ResourceMetadataSerializers metadataSerializers, String currentLanguage) {
        this.metadataSerializers = metadataSerializers;
        this.currentCode = currentLanguage;
        I18n.setLocale(LOCALE);
    }

    public void reload(List<ResourcePack> resourcePacks) {
        this.languages.clear();

        for (ResourcePack resourcePack : resourcePacks) {
            try {
                LanguageMetadata languageMetadata = resourcePack.getMetadataSection(this.metadataSerializers, "language");
                if (languageMetadata != null) {
                    for (Language language : languageMetadata.getLanguages()) {
                        if (!this.languages.containsKey(language.getCode())) {
                            this.languages.put(language.getCode(), language);
                        }
                    }
                }
            } catch (RuntimeException runtimeException) {
                LOGGER.warn("Unable to parse metadata section of resourcepack: " + resourcePack.getName(), runtimeException);
            } catch (IOException iOException) {
                LOGGER.warn("Unable to parse metadata section of resourcepack: " + resourcePack.getName(), iOException);
            }
        }
    }

    @Override
    public void reload(ResourceManager resourceManager) {
        List<String> list = Lists.newArrayList("en_US");
        if (!"en_US".equals(this.currentCode)) {
            list.add(this.currentCode);
        }

        LOCALE.reload(resourceManager, list);
        net.minecraft.locale.Language.setTranslations(LOCALE.translations);
    }

    public boolean isUnicode() {
        return LOCALE.isUnicode();
    }

    public boolean isBidirectional() {
        return this.getLanguage() != null && this.getLanguage().isBidirectional();
    }

    public void setLanguage(Language language) {
        this.currentCode = language.getCode();
    }

    public Language getLanguage() {
        return this.languages.containsKey(this.currentCode) ? this.languages.get(this.currentCode) : this.languages.get("en_US");
    }

    public SortedSet<Language> getLanguages() {
        return Sets.newTreeSet(this.languages.values());
    }
}
