package net.minecraft.server;

import com.google.common.base.Charsets;
import com.google.common.collect.Iterators;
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
import com.mojang.authlib.Agent;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.ProfileLookupCallback;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.living.player.PlayerEntity;
import org.apache.commons.io.IOUtils;

public class GameProfileCache {
    public static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z");
    private final Map<String, GameProfileCache.Entry> profilesByName = Maps.newHashMap();
    private final Map<UUID, GameProfileCache.Entry> profilesByUuid = Maps.newHashMap();
    private final LinkedList<GameProfile> saveQueue = Lists.newLinkedList();
    private final MinecraftServer server;
    protected final Gson gson;
    private final File file;
    private static final ParameterizedType ENTRY_TYPE = new ParameterizedType() {
        @Override
        public Type[] getActualTypeArguments() {
            return new Type[]{GameProfileCache.Entry.class};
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

    public GameProfileCache(MinecraftServer server, File file) {
        this.server = server;
        this.file = file;
        GsonBuilder gsonBuilder = new GsonBuilder();
        gsonBuilder.registerTypeHierarchyAdapter(GameProfileCache.Entry.class, new GameProfileCache.Serializer());
        this.gson = gsonBuilder.create();
        this.load();
    }

    private static GameProfile find(MinecraftServer server, String name) {
        final GameProfile[] gameProfiles = new GameProfile[1];
        ProfileLookupCallback profileLookupCallback = new ProfileLookupCallback() {
            @Override
            public void onProfileLookupSucceeded(GameProfile gameProfile) {
                gameProfiles[0] = gameProfile;
            }

            @Override
            public void onProfileLookupFailed(GameProfile gameProfile, Exception exception) {
                gameProfiles[0] = null;
            }
        };
        server.getGameProfileRepository().findProfilesByNames(new String[]{name}, Agent.MINECRAFT, profileLookupCallback);
        if (!server.isOnlineMode() && gameProfiles[0] == null) {
            UUID uUID = PlayerEntity.getUuid(new GameProfile(null, name));
            GameProfile gameProfile = new GameProfile(uUID, name);
            profileLookupCallback.onProfileLookupSucceeded(gameProfile);
        }

        return gameProfiles[0];
    }

    public void add(GameProfile profile) {
        this.add(profile, null);
    }

    private void add(GameProfile profile, Date expirationDate) {
        UUID uUID = profile.getId();
        if (expirationDate == null) {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(new Date());
            calendar.add(2, 1);
            expirationDate = calendar.getTime();
        }

        String string = profile.getName().toLowerCase(Locale.ROOT);
        GameProfileCache.Entry entry = new GameProfileCache.Entry(profile, expirationDate);
        if (this.profilesByUuid.containsKey(uUID)) {
            GameProfileCache.Entry entry2 = this.profilesByUuid.get(uUID);
            this.profilesByName.remove(entry2.getProfile().getName().toLowerCase(Locale.ROOT));
            this.saveQueue.remove(profile);
        }

        this.profilesByName.put(profile.getName().toLowerCase(Locale.ROOT), entry);
        this.profilesByUuid.put(uUID, entry);
        this.saveQueue.addFirst(profile);
        this.save();
    }

    public GameProfile get(String name) {
        String string = name.toLowerCase(Locale.ROOT);
        GameProfileCache.Entry entry = this.profilesByName.get(string);
        if (entry != null && new Date().getTime() >= entry.expirationDate.getTime()) {
            this.profilesByUuid.remove(entry.getProfile().getId());
            this.profilesByName.remove(entry.getProfile().getName().toLowerCase(Locale.ROOT));
            this.saveQueue.remove(entry.getProfile());
            entry = null;
        }

        if (entry != null) {
            GameProfile gameProfile = entry.getProfile();
            this.saveQueue.remove(gameProfile);
            this.saveQueue.addFirst(gameProfile);
        } else {
            GameProfile gameProfile2 = find(this.server, string);
            if (gameProfile2 != null) {
                this.add(gameProfile2);
                entry = this.profilesByName.get(string);
            }
        }

        this.save();
        return entry == null ? null : entry.getProfile();
    }

    public String[] getNames() {
        List<String> list = Lists.newArrayList(this.profilesByName.keySet());
        return list.toArray(new String[list.size()]);
    }

    public GameProfile get(UUID uuid) {
        GameProfileCache.Entry entry = this.profilesByUuid.get(uuid);
        return entry == null ? null : entry.getProfile();
    }

    private GameProfileCache.Entry getEntry(UUID uuid) {
        GameProfileCache.Entry entry = this.profilesByUuid.get(uuid);
        if (entry != null) {
            GameProfile gameProfile = entry.getProfile();
            this.saveQueue.remove(gameProfile);
            this.saveQueue.addFirst(gameProfile);
        }

        return entry;
    }

    public void load() {
        BufferedReader bufferedReader = null;

        try {
            bufferedReader = Files.newReader(this.file, Charsets.UTF_8);
            List<GameProfileCache.Entry> list = this.gson.fromJson(bufferedReader, ENTRY_TYPE);
            this.profilesByName.clear();
            this.profilesByUuid.clear();
            this.saveQueue.clear();

            for (GameProfileCache.Entry entry : Lists.reverse(list)) {
                if (entry != null) {
                    this.add(entry.getProfile(), entry.getExpirationDate());
                }
            }
        } catch (FileNotFoundException var9) {
        } catch (JsonParseException var10) {
        } finally {
            IOUtils.closeQuietly(bufferedReader);
        }
    }

    public void save() {
        String string = this.gson.toJson(this.getSaveQueue(1000));
        BufferedWriter bufferedWriter = null;

        try {
            bufferedWriter = Files.newWriter(this.file, Charsets.UTF_8);
            bufferedWriter.write(string);
            return;
        } catch (FileNotFoundException fileNotFoundException) {
            return;
        } catch (IOException iOException) {
        } finally {
            IOUtils.closeQuietly(bufferedWriter);
        }
    }

    private List<GameProfileCache.Entry> getSaveQueue(int amount) {
        ArrayList<GameProfileCache.Entry> arrayList = Lists.newArrayList();

        for (GameProfile gameProfile : Lists.newArrayList(Iterators.limit(this.saveQueue.iterator(), amount))) {
            GameProfileCache.Entry entry = this.getEntry(gameProfile.getId());
            if (entry != null) {
                arrayList.add(entry);
            }
        }

        return arrayList;
    }

    class Entry {
        private final GameProfile profile;
        private final Date expirationDate;

        private Entry(GameProfile profile, Date expirationDate) {
            this.profile = profile;
            this.expirationDate = expirationDate;
        }

        public GameProfile getProfile() {
            return this.profile;
        }

        public Date getExpirationDate() {
            return this.expirationDate;
        }
    }

    class Serializer implements JsonDeserializer<GameProfileCache.Entry>, JsonSerializer<GameProfileCache.Entry> {
        private Serializer() {
        }

        public JsonElement serialize(GameProfileCache.Entry value, Type type, JsonSerializationContext ctx) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("name", value.getProfile().getName());
            UUID uUID = value.getProfile().getId();
            jsonObject.addProperty("uuid", uUID == null ? "" : uUID.toString());
            jsonObject.addProperty("expiresOn", GameProfileCache.DATE_FORMAT.format(value.getExpirationDate()));
            return jsonObject;
        }

        public GameProfileCache.Entry deserialize(JsonElement element, Type type, JsonDeserializationContext ctx) throws JsonParseException {
            if (element.isJsonObject()) {
                JsonObject jsonObject = element.getAsJsonObject();
                JsonElement jsonElement = jsonObject.get("name");
                JsonElement jsonElement2 = jsonObject.get("uuid");
                JsonElement jsonElement3 = jsonObject.get("expiresOn");
                if (jsonElement != null && jsonElement2 != null) {
                    String string = jsonElement2.getAsString();
                    String string2 = jsonElement.getAsString();
                    Date date = null;
                    if (jsonElement3 != null) {
                        try {
                            date = GameProfileCache.DATE_FORMAT.parse(jsonElement3.getAsString());
                        } catch (ParseException parseException) {
                            date = null;
                        }
                    }

                    if (string2 != null && string != null) {
                        UUID uUID;
                        try {
                            uUID = UUID.fromString(string);
                        } catch (Throwable throwable) {
                            return null;
                        }

                        return GameProfileCache.this.new Entry(new GameProfile(uUID, string2), date);
                    } else {
                        return null;
                    }
                } else {
                    return null;
                }
            } else {
                return null;
            }
        }
    }
}
