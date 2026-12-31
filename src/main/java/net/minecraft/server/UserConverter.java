package net.minecraft.server;

import com.google.common.base.Predicate;
import com.google.common.collect.Iterators;
import com.google.common.collect.Lists;
import com.mojang.authlib.Agent;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.ProfileLookupCallback;
import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.text.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class UserConverter {
    private static final Logger LOGGER = LogManager.getLogger();
    public static final File IP_BANS_FILE = new File("banned-ips.txt");
    public static final File PLAYER_BANS_FILE = new File("banned-players.txt");
    public static final File OPS_FILE = new File("ops.txt");
    public static final File WHITELIST_FILE = new File("white-list.txt");

    private static void findProfiles(MinecraftServer server, Collection<String> names, ProfileLookupCallback callback) {
        String[] strings = Iterators.toArray(Iterators.filter(names.iterator(), new Predicate<String>() {
            public boolean apply(String input) {
                return !StringUtils.isStringEmpty(input);
            }
        }), String.class);
        if (server.isOnlineMode()) {
            server.getGameProfileRepository().findProfilesByNames(strings, Agent.MINECRAFT, callback);
        } else {
            for (String string : strings) {
                UUID uUID = PlayerEntity.getUuid(new GameProfile(null, string));
                GameProfile gameProfile = new GameProfile(uUID, string);
                callback.onProfileLookupSucceeded(gameProfile);
            }
        }
    }

    public static String convertMobOwner(String playerName) {
        if (!StringUtils.isStringEmpty(playerName) && playerName.length() <= 16) {
            final MinecraftServer minecraftServer = MinecraftServer.getInstance();
            GameProfile gameProfile = minecraftServer.getGameProfileCache().get(playerName);
            if (gameProfile != null && gameProfile.getId() != null) {
                return gameProfile.getId().toString();
            } else if (!minecraftServer.isSingleplayer() && minecraftServer.isOnlineMode()) {
                final List<GameProfile> list = Lists.newArrayList();
                ProfileLookupCallback profileLookupCallback = new ProfileLookupCallback() {
                    @Override
                    public void onProfileLookupSucceeded(GameProfile gameProfile) {
                        minecraftServer.getGameProfileCache().add(gameProfile);
                        list.add(gameProfile);
                    }

                    @Override
                    public void onProfileLookupFailed(GameProfile gameProfile, Exception exception) {
                        UserConverter.LOGGER.warn("Could not lookup user whitelist entry for " + gameProfile.getName(), exception);
                    }
                };
                findProfiles(minecraftServer, Lists.newArrayList(playerName), profileLookupCallback);
                return list.size() > 0 && list.get(0).getId() != null ? list.get(0).getId().toString() : "";
            } else {
                return PlayerEntity.getUuid(new GameProfile(null, playerName)).toString();
            }
        } else {
            return playerName;
        }
    }
}
