package net.minecraft.server;

import com.google.common.base.Charsets;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.io.Files;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class StoredUserList<K, V extends StoredUserEntry<K>> {
    protected static final Logger LOGGER = LogManager.getLogger();
    protected final Gson gson;
    private final File file;
    private final Map<String, V> users = Maps.newHashMap();
    private boolean enabled = true;
    private static final ParameterizedType ENTRY_TYPE = new ParameterizedType() {
        @Override
        public Type[] getActualTypeArguments() {
            return new Type[]{StoredUserEntry.class};
        }

        @Override
        public Type getRawType() {
            return List.class;
        }

        @Override
        public Type getOwnerType() {
            return null;
        }
    };

    public StoredUserList(File file) {
        this.file = file;
        GsonBuilder gsonBuilder = new GsonBuilder().setPrettyPrinting();
        gsonBuilder.registerTypeHierarchyAdapter(StoredUserEntry.class, new StoredUserList.Serializer());
        this.gson = gsonBuilder.create();
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void add(V entry) {
        this.users.put(this.getKey(entry.getUser()), entry);

        try {
            this.save();
        } catch (IOException iOException) {
            LOGGER.warn("Could not save the list after adding a user.", iOException);
        }
    }

    public V get(K user) {
        this.removeExpiredEntries();
        return this.users.get(this.getKey(user));
    }

    public void remove(K user) {
        this.users.remove(this.getKey(user));

        try {
            this.save();
        } catch (IOException iOException) {
            LOGGER.warn("Could not save the list after removing a user.", iOException);
        }
    }

    public String[] getNames() {
        return this.users.keySet().toArray(new String[this.users.size()]);
    }

    protected String getKey(K user) {
        return user.toString();
    }

    protected boolean contains(K user) {
        return this.users.containsKey(this.getKey(user));
    }

    private void removeExpiredEntries() {
        List<K> list = Lists.newArrayList();

        for (V storedUserEntry : this.users.values()) {
            if (storedUserEntry.hasExpired()) {
                list.add(storedUserEntry.getUser());
            }
        }

        for (K object : list) {
            this.users.remove(object);
        }
    }

    protected StoredUserEntry<K> deserialize(JsonObject json) {
        return new StoredUserEntry<>(null, json);
    }

    protected Map<String, V> getEntries() {
        return this.users;
    }

    public void save() throws IOException {
        Collection<V> collection = this.users.values();
        String string = this.gson.toJson(collection);
        BufferedWriter bufferedWriter = null;

        try {
            bufferedWriter = Files.newWriter(this.file, Charsets.UTF_8);
            bufferedWriter.write(string);
        } finally {
            IOUtils.closeQuietly(bufferedWriter);
        }
    }

    class Serializer implements JsonDeserializer<StoredUserEntry<K>>, JsonSerializer<StoredUserEntry<K>> {
        private Serializer() {
        }

        public JsonElement serialize(StoredUserEntry<K> value, Type type, JsonSerializationContext ctx) {
            JsonObject jsonObject = new JsonObject();
            value.serialize(jsonObject);
            return jsonObject;
        }

        public StoredUserEntry<K> deserialize(JsonElement element, Type type, JsonDeserializationContext ctx) throws JsonParseException {
            if (element.isJsonObject()) {
                JsonObject jsonObject = element.getAsJsonObject();
                return StoredUserList.this.deserialize(jsonObject);
            } else {
                return null;
            }
        }
    }
}
