package net.minecraft.client.resource;

import com.google.common.base.Charsets;
import com.google.common.collect.Maps;
import com.google.common.io.Files;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.util.JsonUtils;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AssetIndex {
    private static final Logger LOGGER = LogManager.getLogger();
    private final Map<String, File> index = Maps.newHashMap();

    public AssetIndex(File dir, String index) {
        if (index != null) {
            File file = new File(dir, "objects");
            File file2 = new File(dir, "indexes/" + index + ".json");
            BufferedReader bufferedReader = null;

            try {
                bufferedReader = Files.newReader(file2, Charsets.UTF_8);
                JsonObject jsonObject = new JsonParser().parse(bufferedReader).getAsJsonObject();
                JsonObject jsonObject2 = JsonUtils.getJsonObjectOrDefault(jsonObject, "objects", null);
                if (jsonObject2 != null) {
                    for (Entry<String, JsonElement> entry : jsonObject2.entrySet()) {
                        JsonObject jsonObject3 = (JsonObject)entry.getValue();
                        String string = entry.getKey();
                        String[] strings = string.split("/", 2);
                        String string2 = strings.length == 1 ? strings[0] : strings[0] + ":" + strings[1];
                        String string3 = JsonUtils.getString(jsonObject3, "hash");
                        File file3 = new File(file, string3.substring(0, 2) + "/" + string3);
                        this.index.put(string2, file3);
                    }
                }
            } catch (JsonParseException jsonParseException) {
                LOGGER.error("Unable to parse resource index file: " + file2);
            } catch (FileNotFoundException fileNotFoundException) {
                LOGGER.error("Can't find the resource index file: " + file2);
            } finally {
                IOUtils.closeQuietly(bufferedReader);
            }
        }
    }

    public Map<String, File> getIndex() {
        return this.index;
    }
}
