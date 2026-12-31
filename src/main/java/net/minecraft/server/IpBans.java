package net.minecraft.server;

import com.google.gson.JsonObject;
import java.io.File;
import java.net.SocketAddress;

public class IpBans extends StoredUserList<String, IpBanEntry> {
    public IpBans(File file) {
        super(file);
    }

    @Override
    protected StoredUserEntry<String> deserialize(JsonObject json) {
        return new IpBanEntry(json);
    }

    public boolean isBanned(SocketAddress adress) {
        String string = this.getIp(adress);
        return this.contains(string);
    }

    public IpBanEntry get(SocketAddress address) {
        String string = this.getIp(address);
        return this.get(string);
    }

    private String getIp(SocketAddress address) {
        String string = address.toString();
        if (string.contains("/")) {
            string = string.substring(string.indexOf(47) + 1);
        }

        if (string.contains(":")) {
            string = string.substring(0, string.indexOf(58));
        }

        return string;
    }
}
