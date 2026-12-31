package net.minecraft.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Type;
import java.util.UUID;
import net.minecraft.text.Text;
import net.minecraft.util.JsonUtils;

public class ServerStatus {
    private Text description;
    private ServerStatus.Players players;
    private ServerStatus.Version version;
    private String favicon;

    public Text getDescription() {
        return this.description;
    }

    public void setDescription(Text description) {
        this.description = description;
    }

    public ServerStatus.Players getPlayers() {
        return this.players;
    }

    public void setPlayers(ServerStatus.Players players) {
        this.players = players;
    }

    public ServerStatus.Version getVersion() {
        return this.version;
    }

    public void setVersion(ServerStatus.Version version) {
        this.version = version;
    }

    public void setFavicon(String favicon) {
        this.favicon = favicon;
    }

    public String getFavicon() {
        return this.favicon;
    }

    public static class Players {
        private final int max;
        private final int online;
        private GameProfile[] profiles;

        public Players(int max, int online) {
            this.max = max;
            this.online = online;
        }

        public int getMax() {
            return this.max;
        }

        public int getOnline() {
            return this.online;
        }

        public GameProfile[] get() {
            return this.profiles;
        }

        public void set(GameProfile[] profiles) {
            this.profiles = profiles;
        }

        public static class Serializer implements JsonDeserializer<ServerStatus.Players>, JsonSerializer<ServerStatus.Players> {
            public ServerStatus.Players deserialize(JsonElement element, Type type, JsonDeserializationContext ctx) throws JsonParseException {
                JsonObject jsonObject = JsonUtils.asJsonObject(element, "players");
                ServerStatus.Players players = new ServerStatus.Players(JsonUtils.getInteger(jsonObject, "max"), JsonUtils.getInteger(jsonObject, "online"));
                if (JsonUtils.hasJsonArray(jsonObject, "sample")) {
                    JsonArray jsonArray = JsonUtils.getJsonArray(jsonObject, "sample");
                    if (jsonArray.size() > 0) {
                        GameProfile[] gameProfiles = new GameProfile[jsonArray.size()];

                        for (int i = 0; i < gameProfiles.length; i++) {
                            JsonObject jsonObject2 = JsonUtils.asJsonObject(jsonArray.get(i), "player[" + i + "]");
                            String string = JsonUtils.getString(jsonObject2, "id");
                            gameProfiles[i] = new GameProfile(UUID.fromString(string), JsonUtils.getString(jsonObject2, "name"));
                        }

                        players.set(gameProfiles);
                    }
                }

                return players;
            }

            public JsonElement serialize(ServerStatus.Players value, Type type, JsonSerializationContext ctx) {
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("max", value.getMax());
                jsonObject.addProperty("online", value.getOnline());
                if (value.get() != null && value.get().length > 0) {
                    JsonArray jsonArray = new JsonArray();

                    for (int i = 0; i < value.get().length; i++) {
                        JsonObject jsonObject2 = new JsonObject();
                        UUID uUID = value.get()[i].getId();
                        jsonObject2.addProperty("id", uUID == null ? "" : uUID.toString());
                        jsonObject2.addProperty("name", value.get()[i].getName());
                        jsonArray.add(jsonObject2);
                    }

                    jsonObject.add("sample", jsonArray);
                }

                return jsonObject;
            }
        }
    }

    public static class Serializer implements JsonDeserializer<ServerStatus>, JsonSerializer<ServerStatus> {
        public ServerStatus deserialize(JsonElement element, Type type, JsonDeserializationContext ctx) throws JsonParseException {
            JsonObject jsonObject = JsonUtils.asJsonObject(element, "status");
            ServerStatus serverStatus = new ServerStatus();
            if (jsonObject.has("description")) {
                serverStatus.setDescription(ctx.deserialize(jsonObject.get("description"), Text.class));
            }

            if (jsonObject.has("players")) {
                serverStatus.setPlayers(ctx.deserialize(jsonObject.get("players"), ServerStatus.Players.class));
            }

            if (jsonObject.has("version")) {
                serverStatus.setVersion(ctx.deserialize(jsonObject.get("version"), ServerStatus.Version.class));
            }

            if (jsonObject.has("favicon")) {
                serverStatus.setFavicon(JsonUtils.getString(jsonObject, "favicon"));
            }

            return serverStatus;
        }

        public JsonElement serialize(ServerStatus value, Type type, JsonSerializationContext ctx) {
            JsonObject jsonObject = new JsonObject();
            if (value.getDescription() != null) {
                jsonObject.add("description", ctx.serialize(value.getDescription()));
            }

            if (value.getPlayers() != null) {
                jsonObject.add("players", ctx.serialize(value.getPlayers()));
            }

            if (value.getVersion() != null) {
                jsonObject.add("version", ctx.serialize(value.getVersion()));
            }

            if (value.getFavicon() != null) {
                jsonObject.addProperty("favicon", value.getFavicon());
            }

            return jsonObject;
        }
    }

    public static class Version {
        private final String name;
        private final int protocol;

        public Version(String name, int protocol) {
            this.name = name;
            this.protocol = protocol;
        }

        public String getName() {
            return this.name;
        }

        public int getProtocol() {
            return this.protocol;
        }

        public static class Serializer implements JsonDeserializer<ServerStatus.Version>, JsonSerializer<ServerStatus.Version> {
            public ServerStatus.Version deserialize(JsonElement element, Type type, JsonDeserializationContext ctx) throws JsonParseException {
                JsonObject jsonObject = JsonUtils.asJsonObject(element, "version");
                return new ServerStatus.Version(JsonUtils.getString(jsonObject, "name"), JsonUtils.getInteger(jsonObject, "protocol"));
            }

            public JsonElement serialize(ServerStatus.Version value, Type type, JsonSerializationContext ctx) {
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("name", value.getName());
                jsonObject.addProperty("protocol", value.getProtocol());
                return jsonObject;
            }
        }
    }
}
