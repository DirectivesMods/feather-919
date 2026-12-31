package net.minecraft.server.command;

import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import com.google.common.collect.ComparisonChain;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.entity.Entities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFilter;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ScoreboardScore;
import net.minecraft.scoreboard.team.AbstractTeam;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.text.Formatting;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;

public class TargetSelector {
    private static final Pattern TARGET_SELECTOR_PATTERN = Pattern.compile("^@([pare])(?:\\[([\\w=,!-]*)\\])?$");
    private static final Pattern VALUE_PATTERN = Pattern.compile("\\G([-!]?[\\w-]*)(?:$|,)");
    private static final Pattern ARG_PATTERN = Pattern.compile("\\G(\\w+)=([-!]?[\\w-]*)(?:$|,)");
    private static final Set<String> POS_ARGS = Sets.newHashSet("x", "y", "z", "dx", "dy", "dz", "rm", "r");

    public static ServerPlayerEntity selectFirstPlayer(CommandSource source, String s) {
        return selectFirst(source, s, ServerPlayerEntity.class);
    }

    public static <T extends Entity> T selectFirst(CommandSource source, String s, Class<? extends T> type) {
        List<T> list = select(source, s, type);
        return list.size() == 1 ? list.get(0) : null;
    }

    public static Text getSelectionAsText(CommandSource source, String s) {
        List<Entity> list = select(source, s, Entity.class);
        if (list.isEmpty()) {
            return null;
        }

        List<Text> list2 = Lists.newArrayList();

        for (Entity entity : list) {
            list2.add(entity.getDisplayName());
        }

        return AbstractCommand.listText(list2);
    }

    public static <T extends Entity> List<T> select(CommandSource source, String s, Class<? extends T> type) {
        Matcher matcher = TARGET_SELECTOR_PATTERN.matcher(s);
        if (matcher.matches() && source.canUseCommand(1, "@")) {
            Map<String, String> map = parseArgs(matcher.group(2));
            if (!hasTypeArg(source, map)) {
                return Collections.emptyList();
            }

            String string = matcher.group(1);
            BlockPos blockPos = parsePos(map, source.getCommandSourceBlockPos());
            List<World> list = getWorlds(source, map);
            List<T> list2 = Lists.newArrayList();

            for (World world : list) {
                if (world != null) {
                    List<Predicate<Entity>> list3 = Lists.newArrayList();
                    list3.addAll(getTypePredicates(map, string));
                    list3.addAll(getXpPredicates(map));
                    list3.addAll(getGameModePredicates(map));
                    list3.addAll(getTeamPredicates(map));
                    list3.addAll(getScoreboardPredicates(map));
                    list3.addAll(getNamePredicates(map));
                    list3.addAll(getDistancePredicates(map, blockPos));
                    list3.addAll(getRotationPredicates(map));
                    list2.addAll(select(map, type, list3, string, world, blockPos));
                }
            }

            return filterSelection(list2, map, source, type, string, blockPos);
        } else {
            return Collections.emptyList();
        }
    }

    private static List<World> getWorlds(CommandSource source, Map<String, String> args) {
        List<World> list = Lists.newArrayList();
        if (hasPosArg(args)) {
            list.add(source.getCommandSourceWorld());
        } else {
            Collections.addAll(list, MinecraftServer.getInstance().worlds);
        }

        return list;
    }

    private static <T extends Entity> boolean hasTypeArg(CommandSource source, Map<String, String> args) {
        String string = getArg(args, "type");
        string = string != null && string.startsWith("!") ? string.substring(1) : string;
        if (string != null && !Entities.isKey(string)) {
            TranslatableText translatableText = new TranslatableText("commands.generic.entity.invalidType", string);
            translatableText.getStyle().setColor(Formatting.RED);
            source.sendMessage(translatableText);
            return false;
        } else {
            return true;
        }
    }

    private static List<Predicate<Entity>> getTypePredicates(Map<String, String> args, String s) {
        List<Predicate<Entity>> list = Lists.newArrayList();
        String string = getArg(args, "type");
        final boolean bl = string != null && string.startsWith("!");
        if (bl) {
            string = string.substring(1);
        }

        final String string2 = string;
        boolean bl2 = !s.equals("e");
        boolean bl3 = s.equals("r") && string != null;
        if ((string == null || !s.equals("e")) && !bl3) {
            if (bl2) {
                list.add(new Predicate<Entity>() {
                    public boolean apply(Entity input) {
                        return input instanceof PlayerEntity;
                    }
                });
            }
        } else {
            list.add(new Predicate<Entity>() {
                public boolean apply(Entity input) {
                    return Entities.is(input, string2) != bl;
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getXpPredicates(Map<String, String> args) {
        List<Predicate<Entity>> list = Lists.newArrayList();
        final int i = parseInt(args, "lm", -1);
        final int j = parseInt(args, "l", -1);
        if (i > -1 || j > -1) {
            list.add(new Predicate<Entity>() {
                public boolean apply(Entity input) {
                    if (!(input instanceof ServerPlayerEntity)) {
                        return false;
                    }

                    ServerPlayerEntity serverPlayerEntity = (ServerPlayerEntity)input;
                    return (i <= -1 || serverPlayerEntity.xpLevel >= i) && (j <= -1 || serverPlayerEntity.xpLevel <= j);
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getGameModePredicates(Map<String, String> args) {
        List<Predicate<Entity>> list = Lists.newArrayList();
        final int i = parseInt(args, "m", WorldSettings.GameMode.NOT_SET.getId());
        if (i != WorldSettings.GameMode.NOT_SET.getId()) {
            list.add(new Predicate<Entity>() {
                public boolean apply(Entity input) {
                    if (!(input instanceof ServerPlayerEntity)) {
                        return false;
                    }

                    ServerPlayerEntity serverPlayerEntity = (ServerPlayerEntity)input;
                    return serverPlayerEntity.interactionManager.getGameMode().getId() == i;
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getTeamPredicates(Map<String, String> args) {
        List<Predicate<Entity>> list = Lists.newArrayList();
        String string = getArg(args, "team");
        final boolean bl = string != null && string.startsWith("!");
        if (bl) {
            string = string.substring(1);
        }

        final String string2 = string;
        if (string != null) {
            list.add(new Predicate<Entity>() {
                public boolean apply(Entity input) {
                    if (!(input instanceof LivingEntity)) {
                        return false;
                    }

                    LivingEntity livingEntity = (LivingEntity)input;
                    AbstractTeam abstractTeam = livingEntity.getScoreboardTeam();
                    String stringx = abstractTeam == null ? "" : abstractTeam.getName();
                    return stringx.equals(string2) != bl;
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getScoreboardPredicates(Map<String, String> args) {
        List<Predicate<Entity>> list = Lists.newArrayList();
        final Map<String, Integer> map = parseScoreboardScores(args);
        if (map != null && map.size() > 0) {
            list.add(new Predicate<Entity>() {
                public boolean apply(Entity input) {
                    Scoreboard scoreboard = MinecraftServer.getInstance().getWorld(0).getScoreboard();

                    for (Entry<String, Integer> entry : map.entrySet()) {
                        String string = entry.getKey();
                        boolean bl = false;
                        if (string.endsWith("_min") && string.length() > 4) {
                            bl = true;
                            string = string.substring(0, string.length() - 4);
                        }

                        ScoreboardObjective scoreboardObjective = scoreboard.getObjective(string);
                        if (scoreboardObjective == null) {
                            return false;
                        }

                        String string2 = input instanceof ServerPlayerEntity ? input.getName() : input.getUuid().toString();
                        if (!scoreboard.hasScore(string2, scoreboardObjective)) {
                            return false;
                        }

                        ScoreboardScore scoreboardScore = scoreboard.getScore(string2, scoreboardObjective);
                        int i = scoreboardScore.get();
                        if (i < entry.getValue() && bl) {
                            return false;
                        }

                        if (i > entry.getValue() && !bl) {
                            return false;
                        }
                    }

                    return true;
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getNamePredicates(Map<String, String> args) {
        List<Predicate<Entity>> list = Lists.newArrayList();
        String string = getArg(args, "name");
        final boolean bl = string != null && string.startsWith("!");
        if (bl) {
            string = string.substring(1);
        }

        final String string2 = string;
        if (string != null) {
            list.add(new Predicate<Entity>() {
                public boolean apply(Entity input) {
                    return input.getName().equals(string2) != bl;
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getDistancePredicates(Map<String, String> args, BlockPos pos) {
        List<Predicate<Entity>> list = Lists.newArrayList();
        final int i = parseInt(args, "rm", -1);
        final int j = parseInt(args, "r", -1);
        if (pos != null && (i >= 0 || j >= 0)) {
            final int k = i * i;
            final int l = j * j;
            list.add(new Predicate<Entity>() {
                public boolean apply(Entity input) {
                    int ix = (int)input.getSquaredDistanceToCenter(pos);
                    return (i < 0 || ix >= k) && (j < 0 || ix <= l);
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getRotationPredicates(Map<String, String> args) {
        List<Predicate<Entity>> list = Lists.newArrayList();
        if (args.containsKey("rym") || args.containsKey("ry")) {
            final int i = wrapDegrees(parseInt(args, "rym", 0));
            final int j = wrapDegrees(parseInt(args, "ry", 359));
            list.add(new Predicate<Entity>() {
                public boolean apply(Entity input) {
                    int ix = TargetSelector.wrapDegrees((int)Math.floor(input.yaw));
                    return i > j ? ix >= i || ix <= j : ix >= i && ix <= j;
                }
            });
        }

        if (args.containsKey("rxm") || args.containsKey("rx")) {
            final int k = wrapDegrees(parseInt(args, "rxm", 0));
            final int l = wrapDegrees(parseInt(args, "rx", 359));
            list.add(new Predicate<Entity>() {
                public boolean apply(Entity input) {
                    int i = TargetSelector.wrapDegrees((int)Math.floor(input.pitch));
                    return k > l ? i >= k || i <= l : i >= k && i <= l;
                }
            });
        }

        return list;
    }

    private static <T extends Entity> List<T> select(
        Map<String, String> args, Class<? extends T> type, List<Predicate<Entity>> predicates, String rawTarget, World world, BlockPos pos
    ) {
        List<T> list = Lists.newArrayList();
        String string = getArg(args, "type");
        string = string != null && string.startsWith("!") ? string.substring(1) : string;
        boolean bl = !rawTarget.equals("e");
        boolean bl2 = rawTarget.equals("r") && string != null;
        int i = parseInt(args, "dx", 0);
        int j = parseInt(args, "dy", 0);
        int k = parseInt(args, "dz", 0);
        int l = parseInt(args, "r", -1);
        Predicate<Entity> predicate = Predicates.and(predicates);
        Predicate<Entity> predicate2 = Predicates.and(EntityFilter.ALIVE, predicate);
        if (pos != null) {
            int m = world.players.size();
            int n = world.entities.size();
            boolean bl3 = m < n / 16;
            if (args.containsKey("dx") || args.containsKey("dy") || args.containsKey("dz")) {
                final Box box = getBox(pos, i, j, k);
                if (bl && bl3 && !bl2) {
                    Predicate<Entity> predicate3 = new Predicate<Entity>() {
                        public boolean apply(Entity input) {
                            return input.x < box.minX || input.y < box.minY || input.z < box.minZ
                                ? false
                                : !(input.x >= box.maxX) && !(input.y >= box.maxY) && !(input.z >= box.maxZ);
                        }
                    };
                    list.addAll(world.getPlayers(type, Predicates.and(predicate2, predicate3)));
                } else {
                    list.addAll(world.getEntitiesOfType(type, box, predicate2));
                }
            } else if (l >= 0) {
                Box box2 = new Box(pos.getX() - l, pos.getY() - l, pos.getZ() - l, pos.getX() + l + 1, pos.getY() + l + 1, pos.getZ() + l + 1);
                if (bl && bl3 && !bl2) {
                    list.addAll(world.getPlayers(type, predicate2));
                } else {
                    list.addAll(world.getEntitiesOfType(type, box2, predicate2));
                }
            } else if (rawTarget.equals("a")) {
                list.addAll(world.getPlayers(type, predicate));
            } else if (!rawTarget.equals("p") && (!rawTarget.equals("r") || bl2)) {
                list.addAll(world.getEntities(type, predicate2));
            } else {
                list.addAll(world.getPlayers(type, predicate2));
            }
        } else if (rawTarget.equals("a")) {
            list.addAll(world.getPlayers(type, predicate));
        } else if (!rawTarget.equals("p") && (!rawTarget.equals("r") || bl2)) {
            list.addAll(world.getEntities(type, predicate2));
        } else {
            list.addAll(world.getPlayers(type, predicate2));
        }

        return list;
    }

    private static <T extends Entity> List<T> filterSelection(
        List<T> entities, Map<String, String> args, CommandSource source, Class<? extends T> type, String rawTarget, BlockPos pos
    ) {
        int i = parseInt(args, "c", !rawTarget.equals("a") && !rawTarget.equals("e") ? 1 : 0);
        if (!rawTarget.equals("p") && !rawTarget.equals("a") && !rawTarget.equals("e")) {
            if (rawTarget.equals("r")) {
                Collections.shuffle(entities);
            }
        } else if (pos != null) {
            Collections.sort(entities, new Comparator<Entity>() {
                public int compare(Entity u, Entity t) {
                    return ComparisonChain.start().compare(u.getSquaredDistanceTo(pos), t.getSquaredDistanceTo(pos)).result();
                }
            });
        }

        Entity entity = source.asEntity();
        if (entity != null && type.isAssignableFrom(entity.getClass()) && i == 1 && entities.contains(entity) && !"r".equals(rawTarget)) {
            entities = Lists.newArrayList((T[])(new Entity[]{entity}));
        }

        if (i != 0) {
            if (i < 0) {
                Collections.reverse(entities);
            }

            entities = entities.subList(0, Math.min(Math.abs(i), entities.size()));
        }

        return entities;
    }

    private static Box getBox(BlockPos pos, int dx, int dy, int dz) {
        boolean bl = dx < 0;
        boolean bl2 = dy < 0;
        boolean bl3 = dz < 0;
        int i = pos.getX() + (bl ? dx : 0);
        int j = pos.getY() + (bl2 ? dy : 0);
        int k = pos.getZ() + (bl3 ? dz : 0);
        int l = pos.getX() + (bl ? 0 : dx) + 1;
        int m = pos.getY() + (bl2 ? 0 : dy) + 1;
        int n = pos.getZ() + (bl3 ? 0 : dz) + 1;
        return new Box(i, j, k, l, m, n);
    }

    public static int wrapDegrees(int degrees) {
        degrees %= 360;
        if (degrees >= 160) {
            degrees -= 360;
        }

        if (degrees < 0) {
            degrees += 360;
        }

        return degrees;
    }

    private static BlockPos parsePos(Map<String, String> args, BlockPos defaultValue) {
        return new BlockPos(parseInt(args, "x", defaultValue.getX()), parseInt(args, "y", defaultValue.getY()), parseInt(args, "z", defaultValue.getZ()));
    }

    private static boolean hasPosArg(Map<String, String> args) {
        for (String string : POS_ARGS) {
            if (args.containsKey(string)) {
                return true;
            }
        }

        return false;
    }

    private static int parseInt(Map<String, String> args, String key, int defaultValue) {
        return args.containsKey(key) ? MathHelper.parseInt(args.get(key), defaultValue) : defaultValue;
    }

    private static String getArg(Map<String, String> args, String key) {
        return args.get(key);
    }

    public static Map<String, Integer> parseScoreboardScores(Map<String, String> args) {
        Map<String, Integer> map = Maps.newHashMap();

        for (String string : args.keySet()) {
            if (string.startsWith("score_") && string.length() > "score_".length()) {
                map.put(string.substring("score_".length()), MathHelper.parseInt(args.get(string), 1));
            }
        }

        return map;
    }

    public static boolean matchesMultiple(String s) {
        Matcher matcher = TARGET_SELECTOR_PATTERN.matcher(s);
        if (!matcher.matches()) {
            return false;
        }

        Map<String, String> map = parseArgs(matcher.group(2));
        String string = matcher.group(1);
        int i = !"a".equals(string) && !"e".equals(string) ? 1 : 0;
        return parseInt(map, "c", i) != 1;
    }

    public static boolean isValid(String s) {
        return TARGET_SELECTOR_PATTERN.matcher(s).matches();
    }

    private static Map<String, String> parseArgs(String s) {
        Map<String, String> map = Maps.newHashMap();
        if (s == null) {
            return map;
        }

        int i = 0;
        int j = -1;

        for (Matcher matcher = VALUE_PATTERN.matcher(s); matcher.find(); j = matcher.end()) {
            String string = null;
            switch (i++) {
                case 0:
                    string = "x";
                    break;
                case 1:
                    string = "y";
                    break;
                case 2:
                    string = "z";
                    break;
                case 3:
                    string = "r";
            }

            if (string != null && matcher.group(1).length() > 0) {
                map.put(string, matcher.group(1));
            }
        }

        if (j < s.length()) {
            Matcher matcher2 = ARG_PATTERN.matcher(j == -1 ? s : s.substring(j));

            while (matcher2.find()) {
                map.put(matcher2.group(1), matcher2.group(2));
            }
        }

        return map;
    }
}
