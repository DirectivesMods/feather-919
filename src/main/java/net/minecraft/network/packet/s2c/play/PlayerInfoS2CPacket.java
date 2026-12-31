package net.minecraft.network.packet.s2c.play;

import com.google.common.base.Objects;
import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.network.handler.ClientPlayPacketHandler;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.Packet;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.world.WorldSettings;

public class PlayerInfoS2CPacket implements Packet<ClientPlayPacketHandler> {
    private PlayerInfoS2CPacket.Action action;
    private final List<PlayerInfoS2CPacket.Entry> entries = Lists.newArrayList();

    public PlayerInfoS2CPacket() {
    }

    public PlayerInfoS2CPacket(PlayerInfoS2CPacket.Action action, ServerPlayerEntity... players) {
        this.action = action;

        for (ServerPlayerEntity serverPlayerEntity : players) {
            this.entries
                .add(
                    new PlayerInfoS2CPacket.Entry(
                        serverPlayerEntity.getGameProfile(),
                        serverPlayerEntity.ping,
                        serverPlayerEntity.interactionManager.getGameMode(),
                        serverPlayerEntity.getPlayerListName()
                    )
                );
        }
    }

    public PlayerInfoS2CPacket(PlayerInfoS2CPacket.Action action, Iterable<ServerPlayerEntity> players) {
        this.action = action;

        for (ServerPlayerEntity serverPlayerEntity : players) {
            this.entries
                .add(
                    new PlayerInfoS2CPacket.Entry(
                        serverPlayerEntity.getGameProfile(),
                        serverPlayerEntity.ping,
                        serverPlayerEntity.interactionManager.getGameMode(),
                        serverPlayerEntity.getPlayerListName()
                    )
                );
        }
    }

    @Override
    public void read(PacketByteBuf buffer) throws IOException {
        this.action = buffer.readEnum(PlayerInfoS2CPacket.Action.class);
        int i = buffer.readVarInt();

        for (int j = 0; j < i; j++) {
            GameProfile gameProfile = null;
            int k = 0;
            WorldSettings.GameMode gameMode = null;
            Text text = null;
            switch (this.action) {
                case ADD_PLAYER:
                    gameProfile = new GameProfile(buffer.readUuid(), buffer.readString(16));
                    int l = buffer.readVarInt();
                    int m = 0;

                    for (; m < l; m++) {
                        String string = buffer.readString(32767);
                        String string2 = buffer.readString(32767);
                        if (buffer.readBoolean()) {
                            gameProfile.getProperties().put(string, new Property(string, string2, buffer.readString(32767)));
                        } else {
                            gameProfile.getProperties().put(string, new Property(string, string2));
                        }
                    }

                    gameMode = WorldSettings.GameMode.byId(buffer.readVarInt());
                    k = buffer.readVarInt();
                    if (buffer.readBoolean()) {
                        text = buffer.readText();
                    }
                    break;
                case UPDATE_GAME_MODE:
                    gameProfile = new GameProfile(buffer.readUuid(), null);
                    gameMode = WorldSettings.GameMode.byId(buffer.readVarInt());
                    break;
                case UPDATE_PING:
                    gameProfile = new GameProfile(buffer.readUuid(), null);
                    k = buffer.readVarInt();
                    break;
                case UPDATE_DISPLAY_NAME:
                    gameProfile = new GameProfile(buffer.readUuid(), null);
                    if (buffer.readBoolean()) {
                        text = buffer.readText();
                    }
                    break;
                case REMOVE_PLAYER:
                    gameProfile = new GameProfile(buffer.readUuid(), null);
            }

            this.entries.add(new PlayerInfoS2CPacket.Entry(gameProfile, k, gameMode, text));
        }
    }

    @Override
    public void write(PacketByteBuf buffer) throws IOException {
        buffer.writeEnum(this.action);
        buffer.writeVarInt(this.entries.size());

        for (PlayerInfoS2CPacket.Entry entry : this.entries) {
            switch (this.action) {
                case ADD_PLAYER:
                    buffer.writeUuid(entry.getProfile().getId());
                    buffer.writeString(entry.getProfile().getName());
                    buffer.writeVarInt(entry.getProfile().getProperties().size());

                    for (Property property : entry.getProfile().getProperties().values()) {
                        buffer.writeString(property.getName());
                        buffer.writeString(property.getValue());
                        if (property.hasSignature()) {
                            buffer.writeBoolean(true);
                            buffer.writeString(property.getSignature());
                        } else {
                            buffer.writeBoolean(false);
                        }
                    }

                    buffer.writeVarInt(entry.getGameMode().getId());
                    buffer.writeVarInt(entry.getPing());
                    if (entry.getDisplayName() == null) {
                        buffer.writeBoolean(false);
                    } else {
                        buffer.writeBoolean(true);
                        buffer.writeText(entry.getDisplayName());
                    }
                    break;
                case UPDATE_GAME_MODE:
                    buffer.writeUuid(entry.getProfile().getId());
                    buffer.writeVarInt(entry.getGameMode().getId());
                    break;
                case UPDATE_PING:
                    buffer.writeUuid(entry.getProfile().getId());
                    buffer.writeVarInt(entry.getPing());
                    break;
                case UPDATE_DISPLAY_NAME:
                    buffer.writeUuid(entry.getProfile().getId());
                    if (entry.getDisplayName() == null) {
                        buffer.writeBoolean(false);
                    } else {
                        buffer.writeBoolean(true);
                        buffer.writeText(entry.getDisplayName());
                    }
                    break;
                case REMOVE_PLAYER:
                    buffer.writeUuid(entry.getProfile().getId());
            }
        }
    }

    public void handle(ClientPlayPacketHandler handler) {
        handler.handlePlayerInfo(this);
    }

    public List<PlayerInfoS2CPacket.Entry> getEntries() {
        return this.entries;
    }

    public PlayerInfoS2CPacket.Action getAction() {
        return this.action;
    }

    @Override
    public String toString() {
        return Objects.toStringHelper(this).add("action", this.action).add("entries", this.entries).toString();
    }

    public enum Action {
        ADD_PLAYER,
        UPDATE_GAME_MODE,
        UPDATE_PING,
        UPDATE_DISPLAY_NAME,
        REMOVE_PLAYER;
    }

    public class Entry {
        private final int ping;
        private final WorldSettings.GameMode gameMode;
        private final GameProfile profile;
        private final Text displayName;

        public Entry(GameProfile profile, int ping, WorldSettings.GameMode gameMode, Text displayName) {
            this.profile = profile;
            this.ping = ping;
            this.gameMode = gameMode;
            this.displayName = displayName;
        }

        public GameProfile getProfile() {
            return this.profile;
        }

        public int getPing() {
            return this.ping;
        }

        public WorldSettings.GameMode getGameMode() {
            return this.gameMode;
        }

        public Text getDisplayName() {
            return this.displayName;
        }

        @Override
        public String toString() {
            return Objects.toStringHelper(this)
                .add("latency", this.ping)
                .add("gameMode", this.gameMode)
                .add("profile", this.profile)
                .add("displayName", this.displayName == null ? null : Text.Serializer.toJson(this.displayName))
                .toString();
        }
    }
}
