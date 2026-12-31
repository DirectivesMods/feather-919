package net.minecraft.network.packet.s2c.play;

import java.io.IOException;
import net.minecraft.client.network.handler.ClientPlayPacketHandler;
import net.minecraft.entity.living.player.PlayerAbilities;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.Packet;

public class PlayerAbilitiesS2CPacket implements Packet<ClientPlayPacketHandler> {
    private boolean invulnerable;
    private boolean flying;
    private boolean allowFlying;
    private boolean creativeMode;
    private float flySpeed;
    private float walkSpeed;

    public PlayerAbilitiesS2CPacket() {
    }

    public PlayerAbilitiesS2CPacket(PlayerAbilities abilities) {
        this.setInvulnerable(abilities.invulnerable);
        this.setFlying(abilities.flying);
        this.setAllowFlying(abilities.canFly);
        this.setCreativeMode(abilities.creativeMode);
        this.setFlySpeed(abilities.getFlySpeed());
        this.setWalkSpeed(abilities.getWalkSpeed());
    }

    @Override
    public void read(PacketByteBuf buffer) throws IOException {
        byte b = buffer.readByte();
        this.setInvulnerable((b & 1) > 0);
        this.setFlying((b & 2) > 0);
        this.setAllowFlying((b & 4) > 0);
        this.setCreativeMode((b & 8) > 0);
        this.setFlySpeed(buffer.readFloat());
        this.setWalkSpeed(buffer.readFloat());
    }

    @Override
    public void write(PacketByteBuf buffer) throws IOException {
        byte b = 0;
        if (this.isInvulnerable()) {
            b = (byte)(b | 1);
        }

        if (this.isFlying()) {
            b = (byte)(b | 2);
        }

        if (this.allowsFlying()) {
            b = (byte)(b | 4);
        }

        if (this.isCreativeMode()) {
            b = (byte)(b | 8);
        }

        buffer.writeByte(b);
        buffer.writeFloat(this.flySpeed);
        buffer.writeFloat(this.walkSpeed);
    }

    public void handle(ClientPlayPacketHandler handler) {
        handler.handlePlayerAbilities(this);
    }

    public boolean isInvulnerable() {
        return this.invulnerable;
    }

    public void setInvulnerable(boolean invulnerable) {
        this.invulnerable = invulnerable;
    }

    public boolean isFlying() {
        return this.flying;
    }

    public void setFlying(boolean flying) {
        this.flying = flying;
    }

    public boolean allowsFlying() {
        return this.allowFlying;
    }

    public void setAllowFlying(boolean allowFlying) {
        this.allowFlying = allowFlying;
    }

    public boolean isCreativeMode() {
        return this.creativeMode;
    }

    public void setCreativeMode(boolean creativeMode) {
        this.creativeMode = creativeMode;
    }

    public float getFlySpeed() {
        return this.flySpeed;
    }

    public void setFlySpeed(float flySpeed) {
        this.flySpeed = flySpeed;
    }

    public float getWalkSpeed() {
        return this.walkSpeed;
    }

    public void setWalkSpeed(float walkSpeed) {
        this.walkSpeed = walkSpeed;
    }
}
