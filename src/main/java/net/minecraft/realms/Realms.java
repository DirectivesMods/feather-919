package net.minecraft.realms;

import com.google.common.util.concurrent.ListenableFuture;
import com.mojang.authlib.GameProfile;
import com.mojang.util.UUIDTypeAdapter;
import java.net.Proxy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Session;
import net.minecraft.client.gui.screen.menu.TitleScreen;
import net.minecraft.client.options.GameOptions;
import net.minecraft.world.WorldSettings;

public class Realms {
    public static boolean isTouchScreen() {
        return Minecraft.getInstance().options.touchscreen;
    }

    public static Proxy getNetworkProxy() {
        return Minecraft.getInstance().getNetworkProxy();
    }

    public static String getSessionIdNullable() {
        Session session = Minecraft.getInstance().getSession();
        return session == null ? null : session.getSessionId();
    }

    public static String getUsernameNullable() {
        Session session = Minecraft.getInstance().getSession();
        return session == null ? null : session.getUsername();
    }

    public static long getTime() {
        return Minecraft.getTime();
    }

    public static String getSessionId() {
        return Minecraft.getInstance().getSession().getSessionId();
    }

    public static String getSessionUuid() {
        return Minecraft.getInstance().getSession().getUuid();
    }

    public static String getUsername() {
        return Minecraft.getInstance().getSession().getUsername();
    }

    public static String getNameFromUuid(String uuid) {
        return Minecraft.getInstance().getSessionService().fillProfileProperties(new GameProfile(UUIDTypeAdapter.fromString(uuid), null), false).getName();
    }

    public static void setScreen(RealmsScreen screen) {
        Minecraft.getInstance().openScreen(screen.getWrapped());
    }

    public static String getGameDirAbsolutePath() {
        return Minecraft.getInstance().gameDir.getAbsolutePath();
    }

    public static int getSurvivalId() {
        return WorldSettings.GameMode.SURVIVAL.getId();
    }

    public static int getCreativeId() {
        return WorldSettings.GameMode.CREATIVE.getId();
    }

    public static int getAdventureId() {
        return WorldSettings.GameMode.ADVENTURE.getId();
    }

    public static int getSpectatorId() {
        return WorldSettings.GameMode.SPECTATOR.getId();
    }

    public static void setConnectedToRealms(boolean connected) {
        Minecraft.getInstance().setConnectedToRealms(connected);
    }

    public static ListenableFuture<Object> downloadServerPack(String url, String hash) {
        return Minecraft.getInstance().getResourcePacks().downloadServerPack(url, hash);
    }

    public static void removeServerPack() {
        Minecraft.getInstance().getResourcePacks().removeServerPack();
    }

    public static boolean isRealmsNotifications() {
        return Minecraft.getInstance().options.getBoolean(GameOptions.Option.REALMS_NOTIFICATIONS);
    }

    public static boolean isInTitleScreen() {
        return Minecraft.getInstance().screen != null && Minecraft.getInstance().screen instanceof TitleScreen;
    }
}
