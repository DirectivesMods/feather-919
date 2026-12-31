package net.minecraft.realms;

import net.minecraft.client.network.ServerAddress;

public class RealmsServerAddress {
    private final String address;
    private final int port;

    protected RealmsServerAddress(String string, int i) {
        this.address = string;
        this.port = i;
    }

    public String getAddress() {
        return this.address;
    }

    public int getPort() {
        return this.port;
    }

    public static RealmsServerAddress parse(String address) {
        ServerAddress serverAddress = ServerAddress.parse(address);
        return new RealmsServerAddress(serverAddress.getAddress(), serverAddress.getPort());
    }
}
