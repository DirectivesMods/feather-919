package net.minecraft.server;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.io.File;

public class Ops extends StoredUserList<GameProfile, OpEntry> {
    public Ops(File file) {
        super(file);
    }

    @Override
    protected StoredUserEntry<GameProfile> deserialize(JsonObject json) {
        return new OpEntry(json);
    }

    @Override
    public String[] getNames() {
        String[] strings = new String[this.getEntries().size()];
        int i = 0;

        for (OpEntry opEntry : this.getEntries().values()) {
            strings[i++] = opEntry.getUser().getName();
        }

        return strings;
    }

    public boolean bypassesPlayerLimit(GameProfile profile) {
        OpEntry opEntry = this.get(profile);
        return opEntry != null ? opEntry.bypassesPlayerLimit() : false;
    }

    protected String getKey(GameProfile user) {
        return user.getId().toString();
    }

    public GameProfile getProfile(String name) {
        for (OpEntry opEntry : this.getEntries().values()) {
            if (name.equalsIgnoreCase(opEntry.getUser().getName())) {
                return opEntry.getUser();
            }
        }

        return null;
    }
}
