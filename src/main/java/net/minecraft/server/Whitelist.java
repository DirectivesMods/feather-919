package net.minecraft.server;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.io.File;

public class Whitelist extends StoredUserList<GameProfile, WhitelistEntry> {
    public Whitelist(File file) {
        super(file);
    }

    @Override
    protected StoredUserEntry<GameProfile> deserialize(JsonObject json) {
        return new WhitelistEntry(json);
    }

    @Override
    public String[] getNames() {
        String[] strings = new String[this.getEntries().size()];
        int i = 0;

        for (WhitelistEntry whitelistEntry : this.getEntries().values()) {
            strings[i++] = whitelistEntry.getUser().getName();
        }

        return strings;
    }

    protected String getKey(GameProfile user) {
        return user.getId().toString();
    }

    public GameProfile getProfile(String name) {
        for (WhitelistEntry whitelistEntry : this.getEntries().values()) {
            if (name.equalsIgnoreCase(whitelistEntry.getUser().getName())) {
                return whitelistEntry.getUser();
            }
        }

        return null;
    }
}
