package net.minecraft.server.command;

import com.google.common.base.Functions;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.google.common.primitives.Doubles;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.resource.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.EntityNotFoundException;
import net.minecraft.server.command.exception.InvalidNumberException;
import net.minecraft.server.command.exception.PlayerNotFoundException;
import net.minecraft.server.command.handler.CommandListener;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public abstract class AbstractCommand implements Command {
    private static CommandListener listener;

    public int getRequiredPermissionLevel() {
        return 4;
    }

    @Override
    public List<String> getAliases() {
        return Collections.emptyList();
    }

    @Override
    public boolean canUse(CommandSource source) {
        return source.canUseCommand(this.getRequiredPermissionLevel(), this.getName());
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        return null;
    }

    public static int parseInt(String s) throws InvalidNumberException {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException numberFormatException) {
            throw new InvalidNumberException("commands.generic.num.invalid", s);
        }
    }

    public static int parseInt(String s, int min) throws InvalidNumberException {
        return parseInt(s, min, Integer.MAX_VALUE);
    }

    public static int parseInt(String s, int min, int max) throws InvalidNumberException {
        int i = parseInt(s);
        if (i < min) {
            throw new InvalidNumberException("commands.generic.num.tooSmall", i, min);
        } else if (i > max) {
            throw new InvalidNumberException("commands.generic.num.tooBig", i, max);
        } else {
            return i;
        }
    }

    public static long parseLong(String s) throws InvalidNumberException {
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException numberFormatException) {
            throw new InvalidNumberException("commands.generic.num.invalid", s);
        }
    }

    public static long parseLong(String s, long min, long max) throws InvalidNumberException {
        long l = parseLong(s);
        if (l < min) {
            throw new InvalidNumberException("commands.generic.num.tooSmall", l, min);
        } else if (l > max) {
            throw new InvalidNumberException("commands.generic.num.tooBig", l, max);
        } else {
            return l;
        }
    }

    public static BlockPos parseBlockPos(CommandSource source, String[] args, int startIndex, boolean center) throws InvalidNumberException {
        BlockPos blockPos = source.getCommandSourceBlockPos();
        return new BlockPos(
            parseCoordinate(blockPos.getX(), args[startIndex], -30000000, 30000000, center),
            parseCoordinate(blockPos.getY(), args[startIndex + 1], 0, 256, false),
            parseCoordinate(blockPos.getZ(), args[startIndex + 2], -30000000, 30000000, center)
        );
    }

    public static double parseDouble(String s) throws InvalidNumberException {
        try {
            double d = Double.parseDouble(s);
            if (!Doubles.isFinite(d)) {
                throw new InvalidNumberException("commands.generic.num.invalid", s);
            } else {
                return d;
            }
        } catch (NumberFormatException numberFormatException) {
            throw new InvalidNumberException("commands.generic.num.invalid", s);
        }
    }

    public static double parseDouble(String s, double min) throws InvalidNumberException {
        return parseDouble(s, min, Double.MAX_VALUE);
    }

    public static double parseDouble(String s, double min, double max) throws InvalidNumberException {
        double d = parseDouble(s);
        if (d < min) {
            throw new InvalidNumberException("commands.generic.double.tooSmall", d, min);
        } else if (d > max) {
            throw new InvalidNumberException("commands.generic.double.tooBig", d, max);
        } else {
            return d;
        }
    }

    public static boolean parseBoolean(String s) throws CommandException {
        if (s.equals("true") || s.equals("1")) {
            return true;
        } else if (!s.equals("false") && !s.equals("0")) {
            throw new CommandException("commands.generic.boolean.invalid", s);
        } else {
            return false;
        }
    }

    public static ServerPlayerEntity asPlayer(CommandSource source) throws PlayerNotFoundException {
        if (source instanceof ServerPlayerEntity) {
            return (ServerPlayerEntity)source;
        } else {
            throw new PlayerNotFoundException("You must specify which player you wish to perform this action on.");
        }
    }

    public static ServerPlayerEntity parsePlayer(CommandSource source, String s) throws PlayerNotFoundException {
        ServerPlayerEntity serverPlayerEntity = TargetSelector.selectFirstPlayer(source, s);
        if (serverPlayerEntity == null) {
            try {
                serverPlayerEntity = MinecraftServer.getInstance().getPlayerManager().get(UUID.fromString(s));
            } catch (IllegalArgumentException var4) {
            }
        }

        if (serverPlayerEntity == null) {
            serverPlayerEntity = MinecraftServer.getInstance().getPlayerManager().get(s);
        }

        if (serverPlayerEntity == null) {
            throw new PlayerNotFoundException();
        } else {
            return serverPlayerEntity;
        }
    }

    public static Entity parseEntity(CommandSource source, String s) throws EntityNotFoundException {
        return parseEntity(source, s, Entity.class);
    }

    public static <T extends Entity> T parseEntity(CommandSource source, String s, Class<? extends T> type) throws EntityNotFoundException {
        Entity entity = TargetSelector.selectFirst(source, s, type);
        MinecraftServer minecraftServer = MinecraftServer.getInstance();
        if (entity == null) {
            entity = minecraftServer.getPlayerManager().get(s);
        }

        if (entity == null) {
            try {
                UUID uUID = UUID.fromString(s);
                entity = minecraftServer.getEntity(uUID);
                if (entity == null) {
                    entity = minecraftServer.getPlayerManager().get(uUID);
                }
            } catch (IllegalArgumentException illegalArgumentException) {
                throw new EntityNotFoundException("commands.generic.entity.invalidUuid");
            }
        }

        if (entity != null && type.isAssignableFrom(entity.getClass())) {
            return (T)entity;
        } else {
            throw new EntityNotFoundException();
        }
    }

    public static List<Entity> parseEntities(CommandSource source, String s) throws EntityNotFoundException {
        return TargetSelector.isValid(s) ? TargetSelector.select(source, s, Entity.class) : Lists.newArrayList(parseEntity(source, s));
    }

    public static String parsePlayerName(CommandSource source, String s) throws PlayerNotFoundException {
        try {
            return parsePlayer(source, s).getName();
        } catch (PlayerNotFoundException playerNotFoundException) {
            if (TargetSelector.isValid(s)) {
                throw playerNotFoundException;
            } else {
                return s;
            }
        }
    }

    public static String parseEntityName(CommandSource source, String s) throws EntityNotFoundException {
        try {
            return parsePlayer(source, s).getName();
        } catch (PlayerNotFoundException playerNotFoundException) {
            try {
                return parseEntity(source, s).getUuid().toString();
            } catch (EntityNotFoundException entityNotFoundException) {
                if (TargetSelector.isValid(s)) {
                    throw entityNotFoundException;
                } else {
                    return s;
                }
            }
        }
    }

    public static Text parseText(CommandSource source, String[] args, int startIndex) throws PlayerNotFoundException {
        return parseText(source, args, startIndex, false);
    }

    public static Text parseText(CommandSource source, String[] args, int startIndex, boolean parseEntityNames) throws PlayerNotFoundException {
        Text text = new LiteralText("");

        for (int i = startIndex; i < args.length; i++) {
            if (i > startIndex) {
                text.append(" ");
            }

            Text text2 = new LiteralText(args[i]);
            if (parseEntityNames) {
                Text text3 = TargetSelector.getSelectionAsText(source, args[i]);
                if (text3 == null) {
                    if (TargetSelector.isValid(args[i])) {
                        throw new PlayerNotFoundException();
                    }
                } else {
                    text2 = text3;
                }
            }

            text.append(text2);
        }

        return text;
    }

    public static String parseString(String[] args, int startIndex) {
        StringBuilder stringBuilder = new StringBuilder();

        for (int i = startIndex; i < args.length; i++) {
            if (i > startIndex) {
                stringBuilder.append(" ");
            }

            String string = args[i];
            stringBuilder.append(string);
        }

        return stringBuilder.toString();
    }

    public static AbstractCommand.Coordinate parseTeleportCoordinate(double c, String s, boolean center) throws InvalidNumberException {
        return parseTeleportCoordinate(c, s, -30000000, 30000000, center);
    }

    public static AbstractCommand.Coordinate parseTeleportCoordinate(double c, String s, int min, int max, boolean center) throws InvalidNumberException {
        boolean bl = s.startsWith("~");
        if (bl && Double.isNaN(c)) {
            throw new InvalidNumberException("commands.generic.num.invalid", c);
        }

        double d = 0.0;
        if (!bl || s.length() > 1) {
            boolean bl2 = s.contains(".");
            if (bl) {
                s = s.substring(1);
            }

            d += parseDouble(s);
            if (!bl2 && !bl && center) {
                d += 0.5;
            }
        }

        if (min != 0 || max != 0) {
            if (d < min) {
                throw new InvalidNumberException("commands.generic.double.tooSmall", d, min);
            }

            if (d > max) {
                throw new InvalidNumberException("commands.generic.double.tooBig", d, max);
            }
        }

        return new AbstractCommand.Coordinate(d + (bl ? c : 0.0), d, bl);
    }

    public static double parseCoordinate(double c, String s, boolean center) throws InvalidNumberException {
        return parseCoordinate(c, s, -30000000, 30000000, center);
    }

    public static double parseCoordinate(double c, String s, int min, int max, boolean center) throws InvalidNumberException {
        boolean bl = s.startsWith("~");
        if (bl && Double.isNaN(c)) {
            throw new InvalidNumberException("commands.generic.num.invalid", c);
        }

        double d = bl ? c : 0.0;
        if (!bl || s.length() > 1) {
            boolean bl2 = s.contains(".");
            if (bl) {
                s = s.substring(1);
            }

            d += parseDouble(s);
            if (!bl2 && !bl && center) {
                d += 0.5;
            }
        }

        if (min != 0 || max != 0) {
            if (d < min) {
                throw new InvalidNumberException("commands.generic.double.tooSmall", d, min);
            }

            if (d > max) {
                throw new InvalidNumberException("commands.generic.double.tooBig", d, max);
            }
        }

        return d;
    }

    public static Item parseItem(CommandSource source, String s) throws InvalidNumberException {
        Identifier identifier = new Identifier(s);
        Item item = Item.REGISTRY.get(identifier);
        if (item == null) {
            throw new InvalidNumberException("commands.give.item.notFound", identifier);
        } else {
            return item;
        }
    }

    public static Block parseBlock(CommandSource source, String s) throws InvalidNumberException {
        Identifier identifier = new Identifier(s);
        if (!Block.REGISTRY.containsKey(identifier)) {
            throw new InvalidNumberException("commands.give.block.notFound", identifier);
        } else {
            Block block = Block.REGISTRY.get(identifier);
            if (block == null) {
                throw new InvalidNumberException("commands.give.block.notFound", identifier);
            } else {
                return block;
            }
        }
    }

    public static String listArgs(Object[] args) {
        StringBuilder stringBuilder = new StringBuilder();

        for (int i = 0; i < args.length; i++) {
            String string = args[i].toString();
            if (i > 0) {
                if (i == args.length - 1) {
                    stringBuilder.append(" and ");
                } else {
                    stringBuilder.append(", ");
                }
            }

            stringBuilder.append(string);
        }

        return stringBuilder.toString();
    }

    public static Text listText(List<Text> text) {
        Text text2 = new LiteralText("");

        for (int i = 0; i < text.size(); i++) {
            if (i > 0) {
                if (i == text.size() - 1) {
                    text2.append(" and ");
                } else if (i > 0) {
                    text2.append(", ");
                }
            }

            text2.append(text.get(i));
        }

        return text2;
    }

    public static String listArgs(Collection<String> args) {
        return listArgs(args.toArray(new String[args.size()]));
    }

    public static List<String> suggestCoordinate(String[] args, int index, BlockPos pos) {
        if (pos == null) {
            return null;
        }

        int i = args.length - 1;
        String string;
        if (i == index) {
            string = Integer.toString(pos.getX());
        } else if (i == index + 1) {
            string = Integer.toString(pos.getY());
        } else {
            if (i != index + 2) {
                return null;
            }

            string = Integer.toString(pos.getZ());
        }

        return Lists.newArrayList(string);
    }

    public static List<String> suggestHorizontalCoordinate(String[] args, int index, BlockPos pos) {
        if (pos == null) {
            return null;
        }

        int i = args.length - 1;
        String string;
        if (i == index) {
            string = Integer.toString(pos.getX());
        } else {
            if (i != index + 1) {
                return null;
            }

            string = Integer.toString(pos.getZ());
        }

        return Lists.newArrayList(string);
    }

    public static boolean doesStringStartWith(String region, String s) {
        return s.regionMatches(true, 0, region, 0, region.length());
    }

    public static List<String> suggestMatching(String[] args, String... suggestions) {
        return suggestMatching(args, Arrays.asList(suggestions));
    }

    public static List<String> suggestMatching(String[] args, Collection<?> suggestions) {
        String string = args[args.length - 1];
        List<String> list = Lists.newArrayList();
        if (!suggestions.isEmpty()) {
            for (String string2 : Iterables.transform((Iterable<Object>)suggestions, Functions.toStringFunction())) {
                if (doesStringStartWith(string, string2)) {
                    list.add(string2);
                }
            }

            if (list.isEmpty()) {
                for (Object object : suggestions) {
                    if (object instanceof Identifier && doesStringStartWith(string, ((Identifier)object).getPath())) {
                        list.add(String.valueOf(object));
                    }
                }
            }
        }

        return list;
    }

    @Override
    public boolean hasTargetSelectorAt(String[] args, int index) {
        return false;
    }

    public static void sendSuccess(CommandSource source, Command command, String message, Object... args) {
        sendSuccess(source, command, 0, message, args);
    }

    public static void sendSuccess(CommandSource source, Command command, int flags, String message, Object... args) {
        if (listener != null) {
            listener.sendSuccess(source, command, flags, message, args);
        }
    }

    public static void setListener(CommandListener listener) {
        AbstractCommand.listener = listener;
    }

    public int compareTo(Command o) {
        return this.getName().compareTo(o.getName());
    }

    public static class Coordinate {
        private final double coordinate;
        private final double input;
        private final boolean relative;

        protected Coordinate(double coordinate, double input, boolean relative) {
            this.coordinate = coordinate;
            this.input = input;
            this.relative = relative;
        }

        public double getCoordinate() {
            return this.coordinate;
        }

        public double getInput() {
            return this.input;
        }

        public boolean isRelative() {
            return this.relative;
        }
    }
}
