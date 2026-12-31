package net.minecraft.client.sound.system;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Multimap;
import io.netty.util.internal.ThreadLocalRandom;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.options.GameOptions;
import net.minecraft.client.sound.Sound;
import net.minecraft.client.sound.SoundCategory;
import net.minecraft.client.sound.SoundPool;
import net.minecraft.client.sound.instance.SoundInstance;
import net.minecraft.client.sound.instance.TickableSoundInstance;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.resource.Identifier;
import net.minecraft.util.math.MathHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import paulscode.sound.SoundSystem;
import paulscode.sound.SoundSystemConfig;
import paulscode.sound.SoundSystemException;
import paulscode.sound.SoundSystemLogger;
import paulscode.sound.Source;
import paulscode.sound.codecs.CodecJOrbis;
import paulscode.sound.libraries.LibraryLWJGLOpenAL;

public class SoundEngine {
    private static final Marker MARKER = MarkerManager.getMarker("SOUNDS");
    private static final Logger LOGGER = LogManager.getLogger();
    private final SoundManager manager;
    private final GameOptions options;
    private SoundEngine.System system;
    private boolean started;
    private int ticks = 0;
    private final Map<String, SoundInstance> eventsByChannel = HashBiMap.create();
    private final Map<SoundInstance, String> channelsByEvent = ((BiMap)this.eventsByChannel).inverse();
    private Map<SoundInstance, Sound> sources = Maps.newHashMap();
    private final Multimap<SoundCategory, String> channelsByCategory = HashMultimap.create();
    private final List<TickableSoundInstance> tickableEvents = Lists.newArrayList();
    private final Map<SoundInstance, Integer> delayedEvents = Maps.newHashMap();
    private final Map<String, Integer> soundBuffer = Maps.newHashMap();

    public SoundEngine(SoundManager manager, GameOptions options) {
        this.manager = manager;
        this.options = options;

        try {
            SoundSystemConfig.addLibrary(LibraryLWJGLOpenAL.class);
            SoundSystemConfig.setCodec("ogg", CodecJOrbis.class);
        } catch (SoundSystemException soundSystemException) {
            LOGGER.error(MARKER, "Error linking with the LibraryJavaSound plug-in", soundSystemException);
        }
    }

    public void reload() {
        this.close();
        this.start();
    }

    private synchronized void start() {
        if (!this.started) {
            try {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        SoundSystemConfig.setLogger(new SoundSystemLogger() {
                            @Override
                            public void message(String string, int i) {
                                if (!string.isEmpty()) {
                                    SoundEngine.LOGGER.info(string);
                                }
                            }

                            @Override
                            public void importantMessage(String string, int i) {
                                if (!string.isEmpty()) {
                                    SoundEngine.LOGGER.warn(string);
                                }
                            }

                            @Override
                            public void errorMessage(String string, String string2, int i) {
                                if (!string2.isEmpty()) {
                                    SoundEngine.LOGGER.error("Error in class '" + string + "'");
                                    SoundEngine.LOGGER.error(string2);
                                }
                            }
                        });
                        SoundEngine.this.system = SoundEngine.this.new System();
                        SoundEngine.this.started = true;
                        SoundEngine.this.system.setMasterVolume(SoundEngine.this.options.getSoundCategoryVolume(SoundCategory.MASTER));
                        SoundEngine.LOGGER.info(SoundEngine.MARKER, "Sound engine started");
                    }
                }, "Sound Library Loader").start();
            } catch (RuntimeException runtimeException) {
                LOGGER.error(MARKER, "Error starting SoundSystem. Turning off sounds & music", runtimeException);
                this.options.setSoundCategoryVolume(SoundCategory.MASTER, 0.0F);
                this.options.save();
            }
        }
    }

    private float getVolume(SoundCategory category) {
        return category != null && category != SoundCategory.MASTER ? this.options.getSoundCategoryVolume(category) : 1.0F;
    }

    public void setVolume(SoundCategory category, float volume) {
        if (this.started) {
            if (category == SoundCategory.MASTER) {
                this.system.setMasterVolume(volume);
            } else {
                for (String string : this.channelsByCategory.get(category)) {
                    SoundInstance soundInstance = this.eventsByChannel.get(string);
                    float f = this.getVolume(soundInstance, this.sources.get(soundInstance), category);
                    if (f <= 0.0F) {
                        this.stop(soundInstance);
                    } else {
                        this.system.setVolume(string, f);
                    }
                }
            }
        }
    }

    public void close() {
        if (this.started) {
            this.stop();
            this.system.cleanup();
            this.started = false;
        }
    }

    public void stop() {
        if (this.started) {
            for (String string : this.eventsByChannel.keySet()) {
                this.system.stop(string);
            }

            this.eventsByChannel.clear();
            this.delayedEvents.clear();
            this.tickableEvents.clear();
            this.channelsByCategory.clear();
            this.sources.clear();
            this.soundBuffer.clear();
        }
    }

    public void tick() {
        this.ticks++;

        for (TickableSoundInstance tickableSoundInstance : this.tickableEvents) {
            tickableSoundInstance.tick();
            if (tickableSoundInstance.isStopped()) {
                this.stop(tickableSoundInstance);
            } else {
                String string = this.channelsByEvent.get(tickableSoundInstance);
                this.system
                    .setVolume(
                        string,
                        this.getVolume(
                            tickableSoundInstance, this.sources.get(tickableSoundInstance), this.manager.get(tickableSoundInstance.getLocation()).getCategory()
                        )
                    );
                this.system.setPitch(string, this.getPitch(tickableSoundInstance, this.sources.get(tickableSoundInstance)));
                this.system.setPosition(string, tickableSoundInstance.getX(), tickableSoundInstance.getY(), tickableSoundInstance.getZ());
            }
        }

        Iterator<Entry<String, SoundInstance>> iterator2 = this.eventsByChannel.entrySet().iterator();

        while (iterator2.hasNext()) {
            Entry<String, SoundInstance> entry = iterator2.next();
            String string2 = entry.getKey();
            SoundInstance soundInstance = entry.getValue();
            if (!this.system.playing(string2)) {
                int i = this.soundBuffer.get(string2);
                if (i <= this.ticks) {
                    int j = soundInstance.getPeriod();
                    if (soundInstance.isLooping() && j > 0) {
                        this.delayedEvents.put(soundInstance, this.ticks + j);
                    }

                    iterator2.remove();
                    LOGGER.debug(MARKER, "Removed channel {} because it's not playing anymore", string2);
                    this.system.removeSource(string2);
                    this.soundBuffer.remove(string2);
                    this.sources.remove(soundInstance);

                    try {
                        this.channelsByCategory.remove(this.manager.get(soundInstance.getLocation()).getCategory(), string2);
                    } catch (RuntimeException var8) {
                    }

                    if (soundInstance instanceof TickableSoundInstance) {
                        this.tickableEvents.remove(soundInstance);
                    }
                }
            }
        }

        Iterator<Entry<SoundInstance, Integer>> iterator3 = this.delayedEvents.entrySet().iterator();

        while (iterator3.hasNext()) {
            Entry<SoundInstance, Integer> entry2 = iterator3.next();
            if (this.ticks >= entry2.getValue()) {
                SoundInstance soundInstance2 = entry2.getKey();
                if (soundInstance2 instanceof TickableSoundInstance) {
                    ((TickableSoundInstance)soundInstance2).tick();
                }

                this.play(soundInstance2);
                iterator3.remove();
            }
        }
    }

    public boolean isPlaying(SoundInstance sound) {
        if (!this.started) {
            return false;
        }

        String string = this.channelsByEvent.get(sound);
        return string == null ? false : this.system.playing(string) || this.soundBuffer.containsKey(string) && this.soundBuffer.get(string) <= this.ticks;
    }

    public void stop(SoundInstance sound) {
        if (this.started) {
            String string = this.channelsByEvent.get(sound);
            if (string != null) {
                this.system.stop(string);
            }
        }
    }

    public void play(SoundInstance sound) {
        if (this.started) {
            if (this.system.getMasterVolume() <= 0.0F) {
                LOGGER.debug(MARKER, "Skipped playing soundEvent: {}, master volume was zero", sound.getLocation());
            } else {
                SoundPool soundPool = this.manager.get(sound.getLocation());
                if (soundPool == null) {
                    LOGGER.warn(MARKER, "Unable to play unknown soundEvent: {}", sound.getLocation());
                } else {
                    Sound sound2 = soundPool.get();
                    if (sound2 == SoundManager.MISSING_SOUND) {
                        LOGGER.warn(MARKER, "Unable to play empty soundEvent: {}", soundPool.getLocation());
                    } else {
                        float f = sound.getVolume();
                        float g = 16.0F;
                        if (f > 1.0F) {
                            g *= f;
                        }

                        SoundCategory soundCategory = soundPool.getCategory();
                        float h = this.getVolume(sound, sound2, soundCategory);
                        double d = this.getPitch(sound, sound2);
                        Identifier identifier = sound2.getLocation();
                        if (h == 0.0F) {
                            LOGGER.debug(MARKER, "Skipped playing sound {}, volume was zero.", identifier);
                        } else {
                            boolean bl = sound.isLooping() && sound.getPeriod() == 0;
                            String string = MathHelper.nextUuid(ThreadLocalRandom.current()).toString();
                            if (sound2.isStream()) {
                                this.system
                                    .newStreamingSource(
                                        false,
                                        string,
                                        getSoundUrl(identifier),
                                        identifier.toString(),
                                        bl,
                                        sound.getX(),
                                        sound.getY(),
                                        sound.getZ(),
                                        sound.getAttenuationType().get(),
                                        g
                                    );
                            } else {
                                this.system
                                    .newSource(
                                        false,
                                        string,
                                        getSoundUrl(identifier),
                                        identifier.toString(),
                                        bl,
                                        sound.getX(),
                                        sound.getY(),
                                        sound.getZ(),
                                        sound.getAttenuationType().get(),
                                        g
                                    );
                            }

                            LOGGER.debug(MARKER, "Playing sound {} for event {} as channel {}", sound2.getLocation(), soundPool.getLocation(), string);
                            this.system.setPitch(string, (float)d);
                            this.system.setVolume(string, h);
                            this.system.play(string);
                            this.soundBuffer.put(string, this.ticks + 20);
                            this.eventsByChannel.put(string, sound);
                            this.sources.put(sound, sound2);
                            if (soundCategory != SoundCategory.MASTER) {
                                this.channelsByCategory.put(soundCategory, string);
                            }

                            if (sound instanceof TickableSoundInstance) {
                                this.tickableEvents.add((TickableSoundInstance)sound);
                            }
                        }
                    }
                }
            }
        }
    }

    private float getPitch(SoundInstance instance, Sound sound) {
        return (float)MathHelper.clamp(instance.getPitch() * sound.getPitch(), 0.5, 2.0);
    }

    private float getVolume(SoundInstance instance, Sound sound, SoundCategory category) {
        return (float)MathHelper.clamp(instance.getVolume() * sound.getVolume(), 0.0, 1.0) * this.getVolume(category);
    }

    public void pause() {
        for (String string : this.eventsByChannel.keySet()) {
            LOGGER.debug(MARKER, "Pausing channel {}", string);
            this.system.pause(string);
        }
    }

    public void resume() {
        for (String string : this.eventsByChannel.keySet()) {
            LOGGER.debug(MARKER, "Resuming channel {}", string);
            this.system.play(string);
        }
    }

    public void playLater(SoundInstance sound, int delay) {
        this.delayedEvents.put(sound, this.ticks + delay);
    }

    private static URL getSoundUrl(Identifier location) {
        String string = String.format("%s:%s:%s", "mcsounddomain", location.getNamespace(), location.getPath());
        URLStreamHandler uRLStreamHandler = new URLStreamHandler() {
            @Override
            protected URLConnection openConnection(URL uRL) {
                return new URLConnection(uRL) {
                    @Override
                    public void connect() throws IOException {
                    }

                    @Override
                    public InputStream getInputStream() throws IOException {
                        return Minecraft.getInstance().getResourceManager().getResource(location).asStream();
                    }
                };
            }
        };

        try {
            return new URL(null, string, uRLStreamHandler);
        } catch (MalformedURLException malformedURLException) {
            throw new Error("TODO: Sanely handle url exception! :D");
        }
    }

    public void update(PlayerEntity listener, float tickDelta) {
        if (this.started && listener != null) {
            float f = listener.lastPitch + (listener.pitch - listener.lastPitch) * tickDelta;
            float g = listener.lastYaw + (listener.yaw - listener.lastYaw) * tickDelta;
            double d = listener.lastX + (listener.x - listener.lastX) * tickDelta;
            double e = listener.lastY + (listener.y - listener.lastY) * tickDelta + listener.getEyeHeight();
            double h = listener.lastZ + (listener.z - listener.lastZ) * tickDelta;
            float i = MathHelper.cos((g + 90.0F) * (float) (Math.PI / 180.0));
            float j = MathHelper.sin((g + 90.0F) * (float) (Math.PI / 180.0));
            float k = MathHelper.cos(-f * (float) (Math.PI / 180.0));
            float l = MathHelper.sin(-f * (float) (Math.PI / 180.0));
            float m = MathHelper.cos((-f + 90.0F) * (float) (Math.PI / 180.0));
            float n = MathHelper.sin((-f + 90.0F) * (float) (Math.PI / 180.0));
            float o = i * k;
            float p = l;
            float q = j * k;
            float r = i * m;
            float s = n;
            float t = j * m;
            this.system.setListenerPosition((float)d, (float)e, (float)h);
            this.system.setListenerOrientation(o, p, q, r, s, t);
        }
    }

    class System extends SoundSystem {
        private System() {
        }

        @Override
        public boolean playing(String string) {
            synchronized (SoundSystemConfig.THREAD_SYNC) {
                if (this.soundLibrary == null) {
                    return false;
                }

                Source source = this.soundLibrary.getSources().get(string);
                return source == null ? false : source.playing() || source.paused() || source.preLoad;
            }
        }
    }
}
