package net.minecraft.client.sound;

import net.minecraft.resource.Identifier;

public class Sound {
    private final Identifier location;
    private final boolean stream;
    private double pitch;
    private double volume;

    public Sound(Identifier location, double pitch, double volume, boolean stream) {
        this.location = location;
        this.pitch = pitch;
        this.volume = volume;
        this.stream = stream;
    }

    public Sound(Sound sound) {
        this.location = sound.location;
        this.pitch = sound.pitch;
        this.volume = sound.volume;
        this.stream = sound.stream;
    }

    public Identifier getLocation() {
        return this.location;
    }

    public double getPitch() {
        return this.pitch;
    }

    public void setPitch(double pitch) {
        this.pitch = pitch;
    }

    public double getVolume() {
        return this.volume;
    }

    public void setVolume(double volume) {
        this.volume = volume;
    }

    public boolean isStream() {
        return this.stream;
    }
}
