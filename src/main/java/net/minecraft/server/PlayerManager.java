package net.minecraft.server;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import java.io.File;
import java.net.SocketAddress;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.Entities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.effect.StatusEffectInstance;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.ChatMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.CustomPayloadS2CPacket;
import net.minecraft.network.packet.s2c.play.DifficultyS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket;
import net.minecraft.network.packet.s2c.play.GameEventS2CPacket;
import net.minecraft.network.packet.s2c.play.LoginS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerAbilitiesS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerInfoS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerXpS2CPacket;
import net.minecraft.network.packet.s2c.play.SelectSlotS2CPacket;
import net.minecraft.network.packet.s2c.play.SpawnPointS2CPacket;
import net.minecraft.network.packet.s2c.play.TeamS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldBorderS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldTimeS2CPacket;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.team.AbstractTeam;
import net.minecraft.scoreboard.team.Team;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.server.network.handler.ServerPlayNetworkHandler;
import net.minecraft.server.scoreboard.ServerScoreboard;
import net.minecraft.server.stat.ServerPlayerStats;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.text.Formatting;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldData;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.border.WorldBorderListener;
import net.minecraft.world.storage.PlayerDataStorage;
import net.ornithemc.feather.constants.NbtTypes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class PlayerManager {
    public static final File PLAYER_BANS_FILE = new File("banned-players.json");
    public static final File IP_BANS_FILE = new File("banned-ips.json");
    public static final File OPS_FILE = new File("ops.json");
    public static final File WHITELIST_FILE = new File("whitelist.json");
    private static final Logger LOGGER = LogManager.getLogger();
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd 'at' HH:mm:ss z");
    private final MinecraftServer server;
    private final List<ServerPlayerEntity> players = Lists.newArrayList();
    private final Map<UUID, ServerPlayerEntity> playersByUuid = Maps.newHashMap();
    private final PlayerBans bans = new PlayerBans(PLAYER_BANS_FILE);
    private final IpBans ipBans = new IpBans(IP_BANS_FILE);
    private final Ops ops = new Ops(OPS_FILE);
    private final Whitelist whitelist = new Whitelist(WHITELIST_FILE);
    private final Map<UUID, ServerPlayerStats> stats = Maps.newHashMap();
    private PlayerDataStorage dataStorage;
    private boolean enforceWhitelist;
    protected int maxPlayerCount;
    private int viewDistance;
    private WorldSettings.GameMode defaultGameMode;
    private boolean allowCommands;
    private int pingUpdateTime;

    public PlayerManager(MinecraftServer server) {
        this.server = server;
        this.bans.setEnabled(false);
        this.ipBans.setEnabled(false);
        this.maxPlayerCount = 8;
    }

    public void onLogin(Connection connection, ServerPlayerEntity player) {
        GameProfile gameProfile = player.getGameProfile();
        GameProfileCache gameProfileCache = this.server.getGameProfileCache();
        GameProfile gameProfile2 = gameProfileCache.get(gameProfile.getId());
        String string = gameProfile2 == null ? gameProfile.getName() : gameProfile2.getName();
        gameProfileCache.add(gameProfile);
        NbtCompound nbtCompound = this.load(player);
        player.setWorld(this.server.getWorld(player.dimension));
        player.interactionManager.setWorld((ServerWorld)player.world);
        String string2 = "local";
        if (connection.getAddress() != null) {
            string2 = connection.getAddress().toString();
        }

        LOGGER.info(
            player.getName()
                + "["
                + string2
                + "] logged in with entity id "
                + player.getNetworkId()
                + " at ("
                + player.x
                + ", "
                + player.y
                + ", "
                + player.z
                + ")"
        );
        ServerWorld serverWorld = this.server.getWorld(player.dimension);
        WorldData worldData = serverWorld.getData();
        BlockPos blockPos = serverWorld.getSpawnPoint();
        this.copyGameMode(player, null, serverWorld);
        ServerPlayNetworkHandler serverPlayNetworkHandler = new ServerPlayNetworkHandler(this.server, connection, player);
        serverPlayNetworkHandler.sendPacket(
            new LoginS2CPacket(
                player.getNetworkId(),
                player.interactionManager.getGameMode(),
                worldData.isHardcore(),
                serverWorld.dimension.getId(),
                serverWorld.getDifficulty(),
                this.getMaxCount(),
                worldData.getGeneratorType(),
                serverWorld.getGameRules().getBoolean("reducedDebugInfo")
            )
        );
        serverPlayNetworkHandler.sendPacket(
            new CustomPayloadS2CPacket("MC|Brand", new PacketByteBuf(Unpooled.buffer()).writeString(this.getServer().getServerModName()))
        );
        serverPlayNetworkHandler.sendPacket(new DifficultyS2CPacket(worldData.getDifficulty(), worldData.isDifficultyLocked()));
        serverPlayNetworkHandler.sendPacket(new SpawnPointS2CPacket(blockPos));
        serverPlayNetworkHandler.sendPacket(new PlayerAbilitiesS2CPacket(player.abilities));
        serverPlayNetworkHandler.sendPacket(new SelectSlotS2CPacket(player.inventory.selectedSlot));
        player.getStats().markAllDirty();
        player.getStats().sendAchievements(player);
        this.updateScoreboard((ServerScoreboard)serverWorld.getScoreboard(), player);
        this.server.forcePlayerSampleUpdate();
        TranslatableText translatableText;
        if (!player.getName().equalsIgnoreCase(string)) {
            translatableText = new TranslatableText("multiplayer.player.joined.renamed", player.getDisplayName(), string);
        } else {
            translatableText = new TranslatableText("multiplayer.player.joined", player.getDisplayName());
        }

        translatableText.getStyle().setColor(Formatting.YELLOW);
        this.sendSystemMessage(translatableText);
        this.add(player);
        serverPlayNetworkHandler.teleport(player.x, player.y, player.z, player.yaw, player.pitch);
        this.sendWorldInfo(player, serverWorld);
        if (this.server.getResourcePackUrl().length() > 0) {
            player.sendResourcePack(this.server.getResourcePackUrl(), this.server.getResourcePackHash());
        }

        for (StatusEffectInstance statusEffectInstance : player.getStatusEffects()) {
            serverPlayNetworkHandler.sendPacket(new EntityStatusEffectS2CPacket(player.getNetworkId(), statusEffectInstance));
        }

        player.initMenu();
        if (nbtCompound != null && nbtCompound.contains("Riding", NbtTypes.COMPOUND)) {
            Entity entity = Entities.create(nbtCompound.getCompound("Riding"), serverWorld);
            if (entity != null) {
                entity.teleporting = true;
                serverWorld.addEntity(entity);
                player.startRiding(entity);
                entity.teleporting = false;
            }
        }
    }

    protected void updateScoreboard(ServerScoreboard scoreboard, ServerPlayerEntity player) {
        Set<ScoreboardObjective> set = Sets.newHashSet();

        for (Team team : scoreboard.getTeams()) {
            player.networkHandler.sendPacket(new TeamS2CPacket(team, 0));
        }

        for (int i = 0; i < 19; i++) {
            ScoreboardObjective scoreboardObjective = scoreboard.getDisplayObjective(i);
            if (scoreboardObjective != null && !set.contains(scoreboardObjective)) {
                for (Packet packet : scoreboard.createStartDisplayingObjectivePackets(scoreboardObjective)) {
                    player.networkHandler.sendPacket(packet);
                }

                set.add(scoreboardObjective);
            }
        }
    }

    public void setWorld(ServerWorld[] worlds) {
        this.dataStorage = worlds[0].getStorage().getPlayerDataStorage();
        worlds[0].getWorldBorder().addListener(new WorldBorderListener() {
            @Override
            public void onSizeChanged(WorldBorder border, double size) {
                PlayerManager.this.sendPacket(new WorldBorderS2CPacket(border, WorldBorderS2CPacket.Type.SET_SIZE));
            }

            @Override
            public void onSizeChanged(WorldBorder border, double size, double sizeLerpTarget, long sizeLerpTime) {
                PlayerManager.this.sendPacket(new WorldBorderS2CPacket(border, WorldBorderS2CPacket.Type.LERP_SIZE));
            }

            @Override
            public void onCenterChanged(WorldBorder border, double centerX, double centerZ) {
                PlayerManager.this.sendPacket(new WorldBorderS2CPacket(border, WorldBorderS2CPacket.Type.SET_CENTER));
            }

            @Override
            public void onWarningTimeChanged(WorldBorder border, int warningTime) {
                PlayerManager.this.sendPacket(new WorldBorderS2CPacket(border, WorldBorderS2CPacket.Type.SET_WARNING_TIME));
            }

            @Override
            public void onWarningBlocksChanged(WorldBorder border, int warningBlocks) {
                PlayerManager.this.sendPacket(new WorldBorderS2CPacket(border, WorldBorderS2CPacket.Type.SET_WARNING_BLOCKS));
            }

            @Override
            public void onDamagePerBlockChanged(WorldBorder border, double damagePerBlock) {
            }

            @Override
            public void onSafeZoneChanged(WorldBorder border, double safeZone) {
            }
        });
    }

    public void onChangedDimension(ServerPlayerEntity player, ServerWorld prevWorld) {
        ServerWorld serverWorld = player.getServerWorld();
        if (prevWorld != null) {
            prevWorld.getChunkMap().removePlayer(player);
        }

        serverWorld.getChunkMap().addPlayer(player);
        serverWorld.chunkCache.loadChunk((int)player.x >> 4, (int)player.z >> 4);
    }

    public int getViewDistance() {
        return ChunkMap.getViewDistance(this.getChunkViewDistance());
    }

    public NbtCompound load(ServerPlayerEntity player) {
        NbtCompound nbtCompound = this.server.worlds[0].getData().getPlayerData();
        NbtCompound nbtCompound2;
        if (player.getName().equals(this.server.getUsername()) && nbtCompound != null) {
            player.readNbt(nbtCompound);
            nbtCompound2 = nbtCompound;
            LOGGER.debug("loading single player");
        } else {
            nbtCompound2 = this.dataStorage.loadPlayerData(player);
        }

        return nbtCompound2;
    }

    protected void save(ServerPlayerEntity player) {
        this.dataStorage.savePlayerData(player);
        ServerPlayerStats serverPlayerStats = this.stats.get(player.getUuid());
        if (serverPlayerStats != null) {
            serverPlayerStats.save();
        }
    }

    public void add(ServerPlayerEntity player) {
        this.players.add(player);
        this.playersByUuid.put(player.getUuid(), player);
        this.sendPacket(new PlayerInfoS2CPacket(PlayerInfoS2CPacket.Action.ADD_PLAYER, player));
        ServerWorld serverWorld = this.server.getWorld(player.dimension);
        serverWorld.addEntity(player);
        this.onChangedDimension(player, null);

        for (int i = 0; i < this.players.size(); i++) {
            ServerPlayerEntity serverPlayerEntity = this.players.get(i);
            player.networkHandler.sendPacket(new PlayerInfoS2CPacket(PlayerInfoS2CPacket.Action.ADD_PLAYER, serverPlayerEntity));
        }
    }

    public void move(ServerPlayerEntity player) {
        player.getServerWorld().getChunkMap().movePlayer(player);
    }

    public void remove(ServerPlayerEntity player) {
        player.incrementStat(Stats.GAMES_LEFT);
        this.save(player);
        ServerWorld serverWorld = player.getServerWorld();
        if (player.vehicle != null) {
            serverWorld.removeEntityNow(player.vehicle);
            LOGGER.debug("removing player mount");
        }

        serverWorld.removeEntity(player);
        serverWorld.getChunkMap().removePlayer(player);
        this.players.remove(player);
        UUID uUID = player.getUuid();
        ServerPlayerEntity serverPlayerEntity = this.playersByUuid.get(uUID);
        if (serverPlayerEntity == player) {
            this.playersByUuid.remove(uUID);
            this.stats.remove(uUID);
        }

        this.sendPacket(new PlayerInfoS2CPacket(PlayerInfoS2CPacket.Action.REMOVE_PLAYER, player));
    }

    public String canLogin(SocketAddress address, GameProfile profile) {
        if (this.bans.isBanned(profile)) {
            PlayerBanEntry playerBanEntry = this.bans.get(profile);
            String string = "You are banned from this server!\nReason: " + playerBanEntry.getReason();
            if (playerBanEntry.getExpirationDate() != null) {
                string = string + "\nYour ban will be removed on " + DATE_FORMAT.format(playerBanEntry.getExpirationDate());
            }

            return string;
        } else {
            if (!this.isWhitelisted(profile)) {
                return "You are not white-listed on this server!";
            }

            if (this.ipBans.isBanned(address)) {
                IpBanEntry ipBanEntry = this.ipBans.get(address);
                String string2 = "Your IP address is banned from this server!\nReason: " + ipBanEntry.getReason();
                if (ipBanEntry.getExpirationDate() != null) {
                    string2 = string2 + "\nYour ban will be removed on " + DATE_FORMAT.format(ipBanEntry.getExpirationDate());
                }

                return string2;
            } else {
                return this.players.size() >= this.maxPlayerCount && !this.canBypassPlayerLimit(profile) ? "The server is full!" : null;
            }
        }
    }

    public ServerPlayerEntity createForLogin(GameProfile profile) {
        UUID uUID = PlayerEntity.getUuid(profile);
        List<ServerPlayerEntity> list = Lists.newArrayList();

        for (int i = 0; i < this.players.size(); i++) {
            ServerPlayerEntity serverPlayerEntity = this.players.get(i);
            if (serverPlayerEntity.getUuid().equals(uUID)) {
                list.add(serverPlayerEntity);
            }
        }

        ServerPlayerEntity serverPlayerEntity2 = this.playersByUuid.get(profile.getId());
        if (serverPlayerEntity2 != null && !list.contains(serverPlayerEntity2)) {
            list.add(serverPlayerEntity2);
        }

        for (ServerPlayerEntity serverPlayerEntity3 : list) {
            serverPlayerEntity3.networkHandler.disconnect("You logged in from another location");
        }

        ServerPlayerInteractionManager serverPlayerInteractionManager;
        if (this.server.isDemo()) {
            serverPlayerInteractionManager = new DemoServerPlayerInteractionManager(this.server.getWorld(0));
        } else {
            serverPlayerInteractionManager = new ServerPlayerInteractionManager(this.server.getWorld(0));
        }

        return new ServerPlayerEntity(this.server, this.server.getWorld(0), profile, serverPlayerInteractionManager);
    }

    public ServerPlayerEntity respawn(ServerPlayerEntity player, int dimension, boolean alive) {
        player.getServerWorld().getEntityMap().onPlayerRespawn(player);
        player.getServerWorld().getEntityMap().onEntityRemoved(player);
        player.getServerWorld().getChunkMap().removePlayer(player);
        this.players.remove(player);
        this.server.getWorld(player.dimension).removeEntityNow(player);
        BlockPos blockPos = player.getSpawnPoint();
        boolean bl = player.isRespawnForced();
        player.dimension = dimension;
        ServerPlayerInteractionManager serverPlayerInteractionManager;
        if (this.server.isDemo()) {
            serverPlayerInteractionManager = new DemoServerPlayerInteractionManager(this.server.getWorld(player.dimension));
        } else {
            serverPlayerInteractionManager = new ServerPlayerInteractionManager(this.server.getWorld(player.dimension));
        }

        ServerPlayerEntity serverPlayerEntity = new ServerPlayerEntity(
            this.server, this.server.getWorld(player.dimension), player.getGameProfile(), serverPlayerInteractionManager
        );
        serverPlayerEntity.networkHandler = player.networkHandler;
        serverPlayerEntity.copyFrom(player, alive);
        serverPlayerEntity.setNetworkId(player.getNetworkId());
        serverPlayerEntity.copyCommandResults(player);
        ServerWorld serverWorld = this.server.getWorld(player.dimension);
        this.copyGameMode(serverPlayerEntity, player, serverWorld);
        if (blockPos != null) {
            BlockPos blockPos2 = PlayerEntity.loadSpawnPoint(this.server.getWorld(player.dimension), blockPos, bl);
            if (blockPos2 != null) {
                serverPlayerEntity.setPositionAndAngles(blockPos2.getX() + 0.5F, blockPos2.getY() + 0.1F, blockPos2.getZ() + 0.5F, 0.0F, 0.0F);
                serverPlayerEntity.setSpawnPoint(blockPos, bl);
            } else {
                serverPlayerEntity.networkHandler.sendPacket(new GameEventS2CPacket(0, 0.0F));
            }
        }

        serverWorld.chunkCache.loadChunk((int)serverPlayerEntity.x >> 4, (int)serverPlayerEntity.z >> 4);

        while (!serverWorld.getCollisions(serverPlayerEntity, serverPlayerEntity.getShape()).isEmpty() && serverPlayerEntity.y < 256.0) {
            serverPlayerEntity.setPosition(serverPlayerEntity.x, serverPlayerEntity.y + 1.0, serverPlayerEntity.z);
        }

        serverPlayerEntity.networkHandler
            .sendPacket(
                new PlayerRespawnS2CPacket(
                    serverPlayerEntity.dimension,
                    serverPlayerEntity.world.getDifficulty(),
                    serverPlayerEntity.world.getData().getGeneratorType(),
                    serverPlayerEntity.interactionManager.getGameMode()
                )
            );
        BlockPos blockPos3 = serverWorld.getSpawnPoint();
        serverPlayerEntity.networkHandler
            .teleport(serverPlayerEntity.x, serverPlayerEntity.y, serverPlayerEntity.z, serverPlayerEntity.yaw, serverPlayerEntity.pitch);
        serverPlayerEntity.networkHandler.sendPacket(new SpawnPointS2CPacket(blockPos3));
        serverPlayerEntity.networkHandler.sendPacket(new PlayerXpS2CPacket(serverPlayerEntity.xpProgress, serverPlayerEntity.xp, serverPlayerEntity.xpLevel));
        this.sendWorldInfo(serverPlayerEntity, serverWorld);
        serverWorld.getChunkMap().addPlayer(serverPlayerEntity);
        serverWorld.addEntity(serverPlayerEntity);
        this.players.add(serverPlayerEntity);
        this.playersByUuid.put(serverPlayerEntity.getUuid(), serverPlayerEntity);
        serverPlayerEntity.initMenu();
        serverPlayerEntity.setHealth(serverPlayerEntity.getHealth());
        return serverPlayerEntity;
    }

    public void changeDimension(ServerPlayerEntity player, int dimension) {
        int i = player.dimension;
        ServerWorld serverWorld = this.server.getWorld(player.dimension);
        player.dimension = dimension;
        ServerWorld serverWorld2 = this.server.getWorld(player.dimension);
        player.networkHandler
            .sendPacket(
                new PlayerRespawnS2CPacket(
                    player.dimension, player.world.getDifficulty(), player.world.getData().getGeneratorType(), player.interactionManager.getGameMode()
                )
            );
        serverWorld.removeEntityNow(player);
        player.removed = false;
        this.changeDimension(player, i, serverWorld, serverWorld2);
        this.onChangedDimension(player, serverWorld);
        player.networkHandler.teleport(player.x, player.y, player.z, player.yaw, player.pitch);
        player.interactionManager.setWorld(serverWorld2);
        this.sendWorldInfo(player, serverWorld2);
        this.sendPlayerInfo(player);

        for (StatusEffectInstance statusEffectInstance : player.getStatusEffects()) {
            player.networkHandler.sendPacket(new EntityStatusEffectS2CPacket(player.getNetworkId(), statusEffectInstance));
        }
    }

    public void changeDimension(Entity entity, int dimension, ServerWorld fromWorld, ServerWorld toWorld) {
        double d = entity.x;
        double e = entity.z;
        double f = 8.0;
        float g = entity.yaw;
        fromWorld.profiler.push("moving");
        if (entity.dimension == -1) {
            d = MathHelper.clamp(d / f, toWorld.getWorldBorder().getMinX() + 16.0, toWorld.getWorldBorder().getMaxX() - 16.0);
            e = MathHelper.clamp(e / f, toWorld.getWorldBorder().getMinZ() + 16.0, toWorld.getWorldBorder().getMaxZ() - 16.0);
            entity.setPositionAndAngles(d, entity.y, e, entity.yaw, entity.pitch);
            if (entity.isAlive()) {
                fromWorld.tickEntity(entity, false);
            }
        } else if (entity.dimension == 0) {
            d = MathHelper.clamp(d * f, toWorld.getWorldBorder().getMinX() + 16.0, toWorld.getWorldBorder().getMaxX() - 16.0);
            e = MathHelper.clamp(e * f, toWorld.getWorldBorder().getMinZ() + 16.0, toWorld.getWorldBorder().getMaxZ() - 16.0);
            entity.setPositionAndAngles(d, entity.y, e, entity.yaw, entity.pitch);
            if (entity.isAlive()) {
                fromWorld.tickEntity(entity, false);
            }
        } else {
            BlockPos blockPos;
            if (dimension == 1) {
                blockPos = toWorld.getSpawnPoint();
            } else {
                blockPos = toWorld.getForcedSpawnPoint();
            }

            d = blockPos.getX();
            entity.y = blockPos.getY();
            e = blockPos.getZ();
            entity.setPositionAndAngles(d, entity.y, e, 90.0F, 0.0F);
            if (entity.isAlive()) {
                fromWorld.tickEntity(entity, false);
            }
        }

        fromWorld.profiler.pop();
        if (dimension != 1) {
            fromWorld.profiler.push("placing");
            d = MathHelper.clamp((int)d, -29999872, 29999872);
            e = MathHelper.clamp((int)e, -29999872, 29999872);
            if (entity.isAlive()) {
                entity.setPositionAndAngles(d, entity.y, e, entity.yaw, entity.pitch);
                toWorld.getPortalForcer().onDimensionChanged(entity, g);
                toWorld.addEntity(entity);
                toWorld.tickEntity(entity, false);
            }

            fromWorld.profiler.pop();
        }

        entity.setWorld(toWorld);
    }

    public void tick() {
        if (++this.pingUpdateTime > 600) {
            this.sendPacket(new PlayerInfoS2CPacket(PlayerInfoS2CPacket.Action.UPDATE_PING, this.players));
            this.pingUpdateTime = 0;
        }
    }

    public void sendPacket(Packet packet) {
        for (int i = 0; i < this.players.size(); i++) {
            this.players.get(i).networkHandler.sendPacket(packet);
        }
    }

    public void sendPacket(Packet packet, int dimension) {
        for (int i = 0; i < this.players.size(); i++) {
            ServerPlayerEntity serverPlayerEntity = this.players.get(i);
            if (serverPlayerEntity.dimension == dimension) {
                serverPlayerEntity.networkHandler.sendPacket(packet);
            }
        }
    }

    public void sendMessageToTeamMembers(PlayerEntity source, Text message) {
        AbstractTeam abstractTeam = source.getScoreboardTeam();
        if (abstractTeam != null) {
            for (String string : abstractTeam.getMembers()) {
                ServerPlayerEntity serverPlayerEntity = this.get(string);
                if (serverPlayerEntity != null && serverPlayerEntity != source) {
                    serverPlayerEntity.sendMessage(message);
                }
            }
        }
    }

    public void sendMessageToNonTeamMembers(PlayerEntity source, Text message) {
        AbstractTeam abstractTeam = source.getScoreboardTeam();
        if (abstractTeam == null) {
            this.sendSystemMessage(message);
        } else {
            for (int i = 0; i < this.players.size(); i++) {
                ServerPlayerEntity serverPlayerEntity = this.players.get(i);
                if (serverPlayerEntity.getScoreboardTeam() != abstractTeam) {
                    serverPlayerEntity.sendMessage(message);
                }
            }
        }
    }

    public String listNames(boolean addScoreboardNames) {
        String string = "";
        List<ServerPlayerEntity> list = Lists.newArrayList(this.players);

        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                string = string + ", ";
            }

            string = string + list.get(i).getName();
            if (addScoreboardNames) {
                string = string + " (" + list.get(i).getUuid().toString() + ")";
            }
        }

        return string;
    }

    public String[] getNames() {
        String[] strings = new String[this.players.size()];

        for (int i = 0; i < this.players.size(); i++) {
            strings[i] = this.players.get(i).getName();
        }

        return strings;
    }

    public GameProfile[] getProfiles() {
        GameProfile[] gameProfiles = new GameProfile[this.players.size()];

        for (int i = 0; i < this.players.size(); i++) {
            gameProfiles[i] = this.players.get(i).getGameProfile();
        }

        return gameProfiles;
    }

    public PlayerBans getBans() {
        return this.bans;
    }

    public IpBans getIpBans() {
        return this.ipBans;
    }

    public void addOp(GameProfile profile) {
        this.ops.add(new OpEntry(profile, this.server.getOpPermissionLevel(), this.ops.bypassesPlayerLimit(profile)));
    }

    public void removeOp(GameProfile profile) {
        this.ops.remove(profile);
    }

    public boolean isWhitelisted(GameProfile profile) {
        return !this.enforceWhitelist || this.ops.contains(profile) || this.whitelist.contains(profile);
    }

    public boolean isOp(GameProfile profile) {
        return this.ops.contains(profile)
            || this.server.isSingleplayer() && this.server.worlds[0].getData().allowCommands() && this.server.getUsername().equalsIgnoreCase(profile.getName())
            || this.allowCommands;
    }

    public ServerPlayerEntity get(String name) {
        for (ServerPlayerEntity serverPlayerEntity : this.players) {
            if (serverPlayerEntity.getName().equalsIgnoreCase(name)) {
                return serverPlayerEntity;
            }
        }

        return null;
    }

    public void sendPacket(double x, double y, double z, double range, int dimension, Packet packet) {
        this.sendPacket(null, x, y, z, range, dimension, packet);
    }

    public void sendPacket(PlayerEntity source, double x, double y, double z, double range, int dimension, Packet packet) {
        for (int i = 0; i < this.players.size(); i++) {
            ServerPlayerEntity serverPlayerEntity = this.players.get(i);
            if (serverPlayerEntity != source && serverPlayerEntity.dimension == dimension) {
                double d = x - serverPlayerEntity.x;
                double e = y - serverPlayerEntity.y;
                double f = z - serverPlayerEntity.z;
                if (d * d + e * e + f * f < range * range) {
                    serverPlayerEntity.networkHandler.sendPacket(packet);
                }
            }
        }
    }

    public void saveAll() {
        for (int i = 0; i < this.players.size(); i++) {
            this.save(this.players.get(i));
        }
    }

    public void addToWhitelist(GameProfile profile) {
        this.whitelist.add(new WhitelistEntry(profile));
    }

    public void removeFromWhitelist(GameProfile profile) {
        this.whitelist.remove(profile);
    }

    public Whitelist getWhitelist() {
        return this.whitelist;
    }

    public String[] getWhitelistNames() {
        return this.whitelist.getNames();
    }

    public Ops getOps() {
        return this.ops;
    }

    public String[] getOpNames() {
        return this.ops.getNames();
    }

    public void reloadWhitelist() {
    }

    public void sendWorldInfo(ServerPlayerEntity player, ServerWorld world) {
        WorldBorder worldBorder = this.server.worlds[0].getWorldBorder();
        player.networkHandler.sendPacket(new WorldBorderS2CPacket(worldBorder, WorldBorderS2CPacket.Type.INITIALIZE));
        player.networkHandler.sendPacket(new WorldTimeS2CPacket(world.getTime(), world.getTimeOfDay(), world.getGameRules().getBoolean("doDaylightCycle")));
        if (world.isRaining()) {
            player.networkHandler.sendPacket(new GameEventS2CPacket(1, 0.0F));
            player.networkHandler.sendPacket(new GameEventS2CPacket(7, world.getRain(1.0F)));
            player.networkHandler.sendPacket(new GameEventS2CPacket(8, world.getThunder(1.0F)));
        }
    }

    public void sendPlayerInfo(ServerPlayerEntity player) {
        player.setMenu(player.playerMenu);
        player.markHealthDirty();
        player.networkHandler.sendPacket(new SelectSlotS2CPacket(player.inventory.selectedSlot));
    }

    public int getCount() {
        return this.players.size();
    }

    public int getMaxCount() {
        return this.maxPlayerCount;
    }

    public String[] getSavedIds() {
        return this.server.worlds[0].getStorage().getPlayerDataStorage().getSavedPlayerIds();
    }

    public void setEnforceWhitelist(boolean enforce) {
        this.enforceWhitelist = enforce;
    }

    public List<ServerPlayerEntity> getAtIp(String ip) {
        List<ServerPlayerEntity> list = Lists.newArrayList();

        for (ServerPlayerEntity serverPlayerEntity : this.players) {
            if (serverPlayerEntity.getIp().equals(ip)) {
                list.add(serverPlayerEntity);
            }
        }

        return list;
    }

    public int getChunkViewDistance() {
        return this.viewDistance;
    }

    public MinecraftServer getServer() {
        return this.server;
    }

    public NbtCompound getSingleplayerData() {
        return null;
    }

    public void setDefaultGameMode(WorldSettings.GameMode gameMode) {
        this.defaultGameMode = gameMode;
    }

    private void copyGameMode(ServerPlayerEntity player, ServerPlayerEntity fromPlayer, World world) {
        if (fromPlayer != null) {
            player.interactionManager.setGameMode(fromPlayer.interactionManager.getGameMode());
        } else if (this.defaultGameMode != null) {
            player.interactionManager.setGameMode(this.defaultGameMode);
        }

        player.interactionManager.setGameModeIfNotSet(world.getData().getDefaultGamemode());
    }

    public void setAllowCommands(boolean allowCommands) {
        this.allowCommands = allowCommands;
    }

    public void onServerClosed() {
        for (int i = 0; i < this.players.size(); i++) {
            this.players.get(i).networkHandler.disconnect("Server closed");
        }
    }

    public void sendMessage(Text message, boolean system) {
        this.server.sendMessage(message);
        byte b = (byte)(system ? 1 : 0);
        this.sendPacket(new ChatMessageS2CPacket(message, b));
    }

    public void sendSystemMessage(Text message) {
        this.sendMessage(message, true);
    }

    public ServerPlayerStats getStats(PlayerEntity player) {
        UUID uUID = player.getUuid();
        ServerPlayerStats serverPlayerStats = uUID == null ? null : this.stats.get(uUID);
        if (serverPlayerStats == null) {
            File file = new File(this.server.getWorld(0).getStorage().getDirectory(), "stats");
            File file2 = new File(file, uUID.toString() + ".json");
            if (!file2.exists()) {
                File file3 = new File(file, player.getName() + ".json");
                if (file3.exists() && file3.isFile()) {
                    file3.renameTo(file2);
                }
            }

            serverPlayerStats = new ServerPlayerStats(this.server, file2);
            serverPlayerStats.load();
            this.stats.put(uUID, serverPlayerStats);
        }

        return serverPlayerStats;
    }

    public void updateViewDistance(int viewDistance) {
        this.viewDistance = viewDistance;
        if (this.server.worlds != null) {
            for (ServerWorld serverWorld : this.server.worlds) {
                if (serverWorld != null) {
                    serverWorld.getChunkMap().updateViewDistance(viewDistance);
                }
            }
        }
    }

    public List<ServerPlayerEntity> getAll() {
        return this.players;
    }

    public ServerPlayerEntity get(UUID uuid) {
        return this.playersByUuid.get(uuid);
    }

    public boolean canBypassPlayerLimit(GameProfile profile) {
        return false;
    }
}
