package net.minecraft.entity.living.player;

import net.minecraft.nbt.NbtCompound;
import net.ornithemc.feather.constants.NbtTypes;

public class PlayerAbilities {
    public boolean invulnerable;
    public boolean flying;
    public boolean canFly;
    public boolean creativeMode;
    public boolean canModifyWorld = true;
    private float flySpeed = 0.05F;
    private float walkSpeed = 0.1F;

    public void writeNbt(NbtCompound nbt) {
        NbtCompound nbtCompound = new NbtCompound();
        nbtCompound.putBoolean("invulnerable", this.invulnerable);
        nbtCompound.putBoolean("flying", this.flying);
        nbtCompound.putBoolean("mayfly", this.canFly);
        nbtCompound.putBoolean("instabuild", this.creativeMode);
        nbtCompound.putBoolean("mayBuild", this.canModifyWorld);
        nbtCompound.putFloat("flySpeed", this.flySpeed);
        nbtCompound.putFloat("walkSpeed", this.walkSpeed);
        nbt.put("abilities", nbtCompound);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt.contains("abilities", NbtTypes.COMPOUND)) {
            NbtCompound nbtCompound = nbt.getCompound("abilities");
            this.invulnerable = nbtCompound.getBoolean("invulnerable");
            this.flying = nbtCompound.getBoolean("flying");
            this.canFly = nbtCompound.getBoolean("mayfly");
            this.creativeMode = nbtCompound.getBoolean("instabuild");
            if (nbtCompound.contains("flySpeed", 99)) {
                this.flySpeed = nbtCompound.getFloat("flySpeed");
                this.walkSpeed = nbtCompound.getFloat("walkSpeed");
            }

            if (nbtCompound.contains("mayBuild", NbtTypes.BYTE)) {
                this.canModifyWorld = nbtCompound.getBoolean("mayBuild");
            }
        }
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
