package net.minecraft.server.command;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.scoreboard.team.AbstractTeam;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.EntityNotFoundException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.exception.PlayerNotFoundException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class SpreadPlayersCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "spreadplayers";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.spreadplayers.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 6) {
            throw new IncorrectUsageException("commands.spreadplayers.usage");
        }

        int i = 0;
        BlockPos blockPos = source.getCommandSourceBlockPos();
        double d = parseCoordinate(blockPos.getX(), args[i++], true);
        double e = parseCoordinate(blockPos.getZ(), args[i++], true);
        double f = parseDouble(args[i++], 0.0);
        double g = parseDouble(args[i++], f + 1.0);
        boolean bl = parseBoolean(args[i++]);
        List<Entity> list = Lists.newArrayList();

        while (i < args.length) {
            String string = args[i++];
            if (TargetSelector.isValid(string)) {
                List<Entity> list2 = TargetSelector.select(source, string, Entity.class);
                if (list2.size() == 0) {
                    throw new EntityNotFoundException();
                }

                list.addAll(list2);
            } else {
                PlayerEntity playerEntity = MinecraftServer.getInstance().getPlayerManager().get(string);
                if (playerEntity == null) {
                    throw new PlayerNotFoundException();
                }

                list.add(playerEntity);
            }
        }

        source.addResult(CommandResults.Type.AFFECTED_ENTITIES, list.size());
        if (list.isEmpty()) {
            throw new EntityNotFoundException();
        }

        source.sendMessage(new TranslatableText("commands.spreadplayers.spreading." + (bl ? "teams" : "players"), list.size(), g, d, e, f));
        this.spreadPlayers(source, list, new SpreadPlayersCommand.Pile(d, e), f, g, list.get(0).world, bl);
    }

    private void spreadPlayers(
        CommandSource source, List<Entity> players, SpreadPlayersCommand.Pile pile, double spreadDistance, double maxRange, World world, boolean teams
    ) throws CommandException {
        Random random = new Random();
        double d = pile.x - maxRange;
        double e = pile.z - maxRange;
        double f = pile.x + maxRange;
        double g = pile.z + maxRange;
        SpreadPlayersCommand.Pile[] piles = this.makePiles(random, teams ? this.getTeamCount(players) : players.size(), d, e, f, g);
        int i = this.spreadPlayers(pile, spreadDistance, world, random, d, e, f, g, piles, teams);
        double h = this.teleportPlayers(players, world, piles, teams);
        sendSuccess(source, this, "commands.spreadplayers.success." + (teams ? "teams" : "players"), piles.length, pile.x, pile.z);
        if (piles.length > 1) {
            source.sendMessage(new TranslatableText("commands.spreadplayers.info." + (teams ? "teams" : "players"), String.format("%.2f", h), i));
        }
    }

    private int getTeamCount(List<Entity> entities) {
        Set<AbstractTeam> set = Sets.newHashSet();

        for (Entity entity : entities) {
            if (entity instanceof PlayerEntity) {
                set.add(((PlayerEntity)entity).getScoreboardTeam());
            } else {
                set.add(null);
            }
        }

        return set.size();
    }

    private int spreadPlayers(
        SpreadPlayersCommand.Pile pile,
        double spreadDistance,
        World world,
        Random rand,
        double minX,
        double minZ,
        double maxX,
        double maxZ,
        SpreadPlayersCommand.Pile[] piles,
        boolean teams
    ) throws CommandException {
        boolean bl = true;
        double d = Float.MAX_VALUE;

        int i;
        for (i = 0; i < 10000 && bl; i++) {
            bl = false;
            d = Float.MAX_VALUE;

            for (int j = 0; j < piles.length; j++) {
                SpreadPlayersCommand.Pile pile2 = piles[j];
                int k = 0;
                SpreadPlayersCommand.Pile pile3 = new SpreadPlayersCommand.Pile();

                for (int l = 0; l < piles.length; l++) {
                    if (j != l) {
                        SpreadPlayersCommand.Pile pile4 = piles[l];
                        double e = pile2.distanceTo(pile4);
                        d = Math.min(e, d);
                        if (e < spreadDistance) {
                            k++;
                            pile3.x = pile3.x + (pile4.x - pile2.x);
                            pile3.z = pile3.z + (pile4.z - pile2.z);
                        }
                    }
                }

                if (k > 0) {
                    pile3.x /= k;
                    pile3.z /= k;
                    double f = pile3.absolute();
                    if (f > 0.0) {
                        pile3.normalize();
                        pile2.subtract(pile3);
                    } else {
                        pile2.setPileLocation(rand, minX, minZ, maxX, maxZ);
                    }

                    bl = true;
                }

                if (pile2.clamp(minX, minZ, maxX, maxZ)) {
                    bl = true;
                }
            }

            if (!bl) {
                for (SpreadPlayersCommand.Pile pile5 : piles) {
                    if (!pile5.isNotFireOrLiquidAtTopOfWorld(world)) {
                        pile5.setPileLocation(rand, minX, minZ, maxX, maxZ);
                        bl = true;
                    }
                }
            }
        }

        if (i >= 10000) {
            throw new CommandException(
                "commands.spreadplayers.failure." + (teams ? "teams" : "players"), piles.length, pile.x, pile.z, String.format("%.2f", d)
            );
        } else {
            return i;
        }
    }

    private double teleportPlayers(List<Entity> players, World world, SpreadPlayersCommand.Pile[] piles, boolean teams) {
        double d = 0.0;
        int i = 0;
        Map<AbstractTeam, SpreadPlayersCommand.Pile> map = Maps.newHashMap();

        for (int j = 0; j < players.size(); j++) {
            Entity entity = players.get(j);
            SpreadPlayersCommand.Pile pile;
            if (teams) {
                AbstractTeam abstractTeam = entity instanceof PlayerEntity ? ((PlayerEntity)entity).getScoreboardTeam() : null;
                if (!map.containsKey(abstractTeam)) {
                    map.put(abstractTeam, piles[i++]);
                }

                pile = map.get(abstractTeam);
            } else {
                pile = piles[i++];
            }

            entity.teleport(MathHelper.floor(pile.x) + 0.5F, pile.getAboveHighestNonAir(world), MathHelper.floor(pile.z) + 0.5);
            double e = Double.MAX_VALUE;

            for (int k = 0; k < piles.length; k++) {
                if (pile != piles[k]) {
                    double f = pile.distanceTo(piles[k]);
                    e = Math.min(f, e);
                }
            }

            d += e;
        }

        return d / players.size();
    }

    private SpreadPlayersCommand.Pile[] makePiles(Random random, int count, double minX, double minZ, double maxX, double maxZ) {
        SpreadPlayersCommand.Pile[] piles = new SpreadPlayersCommand.Pile[count];

        for (int i = 0; i < piles.length; i++) {
            SpreadPlayersCommand.Pile pile = new SpreadPlayersCommand.Pile();
            pile.setPileLocation(random, minX, minZ, maxX, maxZ);
            piles[i] = pile;
        }

        return piles;
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        return args.length >= 1 && args.length <= 2 ? suggestHorizontalCoordinate(args, 0, pos) : null;
    }

    static class Pile {
        double x;
        double z;

        Pile() {
        }

        Pile(double x, double z) {
            this.x = x;
            this.z = z;
        }

        double distanceTo(SpreadPlayersCommand.Pile other) {
            double d = this.x - other.x;
            double e = this.z - other.z;
            return Math.sqrt(d * d + e * e);
        }

        void normalize() {
            double d = this.absolute();
            this.x /= d;
            this.z /= d;
        }

        float absolute() {
            return MathHelper.sqrt(this.x * this.x + this.z * this.z);
        }

        public void subtract(SpreadPlayersCommand.Pile other) {
            this.x = this.x - other.x;
            this.z = this.z - other.z;
        }

        public boolean clamp(double minX, double minZ, double maxX, double maxZ) {
            boolean bl = false;
            if (this.x < minX) {
                this.x = minX;
                bl = true;
            } else if (this.x > maxX) {
                this.x = maxX;
                bl = true;
            }

            if (this.z < minZ) {
                this.z = minZ;
                bl = true;
            } else if (this.z > maxZ) {
                this.z = maxZ;
                bl = true;
            }

            return bl;
        }

        public int getAboveHighestNonAir(World world) {
            BlockPos blockPos = new BlockPos(this.x, 256.0, this.z);

            while (blockPos.getY() > 0) {
                blockPos = blockPos.down();
                if (world.getBlockState(blockPos).getBlock().getMaterial() != Material.AIR) {
                    return blockPos.getY() + 1;
                }
            }

            return 257;
        }

        public boolean isNotFireOrLiquidAtTopOfWorld(World world) {
            BlockPos blockPos = new BlockPos(this.x, 256.0, this.z);

            while (blockPos.getY() > 0) {
                blockPos = blockPos.down();
                Material material = world.getBlockState(blockPos).getBlock().getMaterial();
                if (material != Material.AIR) {
                    return !material.isLiquid() && material != Material.FIRE;
                }
            }

            return false;
        }

        public void setPileLocation(Random random, double minX, double minZ, double maxX, double maxZ) {
            this.x = MathHelper.nextDouble(random, minX, maxX);
            this.z = MathHelper.nextDouble(random, minZ, maxZ);
        }
    }
}
