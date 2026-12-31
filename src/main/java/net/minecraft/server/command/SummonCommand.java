package net.minecraft.server.command;

import java.util.List;
import net.minecraft.entity.Entities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.global.LightningBoltEntity;
import net.minecraft.entity.living.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtException;
import net.minecraft.nbt.SnbtParser;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;

public class SummonCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "summon";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.summon.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 1) {
            throw new IncorrectUsageException("commands.summon.usage");
        }

        String string = args[0];
        BlockPos blockPos = source.getCommandSourceBlockPos();
        Vec3d vec3d = source.getCommandSourcePos();
        double d = vec3d.x;
        double e = vec3d.y;
        double f = vec3d.z;
        if (args.length >= 4) {
            d = parseCoordinate(d, args[1], true);
            e = parseCoordinate(e, args[2], false);
            f = parseCoordinate(f, args[3], true);
            blockPos = new BlockPos(d, e, f);
        }

        World world = source.getCommandSourceWorld();
        if (!world.isChunkLoaded(blockPos)) {
            throw new CommandException("commands.summon.outOfWorld");
        }

        if ("LightningBolt".equals(string)) {
            world.addGlobalEntity(new LightningBoltEntity(world, d, e, f));
            sendSuccess(source, this, "commands.summon.success");
        } else {
            NbtCompound nbtCompound = new NbtCompound();
            boolean bl = false;
            if (args.length >= 5) {
                Text text = parseText(source, args, 4);

                try {
                    nbtCompound = SnbtParser.parse(text.buildString());
                    bl = true;
                } catch (NbtException nbtException) {
                    throw new CommandException("commands.summon.tagError", nbtException.getMessage());
                }
            }

            nbtCompound.putString("id", string);

            Entity entity;
            try {
                entity = Entities.create(nbtCompound, world);
            } catch (RuntimeException runtimeException) {
                throw new CommandException("commands.summon.failed");
            }

            if (entity == null) {
                throw new CommandException("commands.summon.failed");
            }

            entity.setPositionAndAngles(d, e, f, entity.yaw, entity.pitch);
            if (!bl && entity instanceof MobEntity) {
                ((MobEntity)entity).initialize(world.getLocalDifficulty(new BlockPos(entity)), null);
            }

            world.addEntity(entity);
            Entity entity3 = entity;

            for (NbtCompound nbtCompound2 = nbtCompound;
                entity3 != null && nbtCompound2.contains("Riding", NbtTypes.COMPOUND);
                nbtCompound2 = nbtCompound2.getCompound("Riding")
            ) {
                Entity entity4 = Entities.create(nbtCompound2.getCompound("Riding"), world);
                if (entity4 != null) {
                    entity4.setPositionAndAngles(d, e, f, entity4.yaw, entity4.pitch);
                    world.addEntity(entity4);
                    entity3.startRiding(entity4);
                }

                entity3 = entity4;
            }

            sendSuccess(source, this, "commands.summon.success");
        }
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return suggestMatching(args, Entities.getKeys());
        } else {
            return args.length > 1 && args.length <= 4 ? suggestCoordinate(args, 1, pos) : null;
        }
    }
}
