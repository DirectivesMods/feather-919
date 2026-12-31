package net.minecraft.network.packet.s2c.login;

import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.util.UUID;
import net.minecraft.client.network.handler.ClientLoginPacketHandler;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.Packet;

public class LoginSuccessS2CPacket implements Packet<ClientLoginPacketHandler> {
    private GameProfile profile;

    public LoginSuccessS2CPacket() {
    }

    public LoginSuccessS2CPacket(GameProfile profile) {
        this.profile = profile;
    }

    @Override
    public void read(PacketByteBuf buffer) throws IOException {
        String string = buffer.readString(36);
        String string2 = buffer.readString(16);
        UUID uUID = UUID.fromString(string);
        this.profile = new GameProfile(uUID, string2);
    }

    @Override
    public void write(PacketByteBuf buffer) throws IOException {
        UUID uUID = this.profile.getId();
        buffer.writeString(uUID == null ? "" : uUID.toString());
        buffer.writeString(this.profile.getName());
    }

    public void handle(ClientLoginPacketHandler handler) {
        handler.handleLoginSuccess(this);
    }

    public GameProfile getProfile() {
        return this.profile;
    }
}
