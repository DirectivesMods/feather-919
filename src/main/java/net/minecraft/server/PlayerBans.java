package net.minecraft.server;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.io.File;

public class PlayerBans extends StoredUserList<GameProfile, PlayerBanEntry> {
    public PlayerBans(File file) {
        super(file);
    }

    @Override
    protected StoredUserEntry<GameProfile> deserialize(JsonObject json) {
        return new PlayerBanEntry(json);
    }

    public boolean isBanned(GameProfile profile) {
        return this.contains(profile);
    }

    @Override
    public String[] getNames() {
        String[] strings = new String[this.getEntries().size()];
        int i = 0;

        for (PlayerBanEntry playerBanEntry : this.getEntries().values()) {
            strings[i++] = playerBanEntry.getUser().getName();
        }

        return strings;
    }

    protected String getKey(GameProfile user) {
        return user.getId().toString();
    }

    public GameProfile getProfile(String name) {
        for (PlayerBanEntry playerBanEntry : this.getEntries().values()) {
            if (name.equalsIgnoreCase(playerBanEntry.getUser().getName())) {
                return playerBanEntry.getUser();
            }
        }

        return null;
    }
}
