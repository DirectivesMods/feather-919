package net.minecraft.server.command;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtException;
import net.minecraft.nbt.SnbtParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.util.math.BlockPos;

public class GiveCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "give";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.give.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 2) {
            throw new IncorrectUsageException("commands.give.usage");
        }

        PlayerEntity playerEntity = parsePlayer(source, args[0]);
        Item item = parseItem(source, args[1]);
        int i = args.length >= 3 ? parseInt(args[2], 1, 64) : 1;
        int j = args.length >= 4 ? parseInt(args[3]) : 0;
        ItemStack itemStack = new ItemStack(item, i, j);
        if (args.length >= 5) {
            String string = parseText(source, args, 4).buildString();

            try {
                itemStack.setNbt(SnbtParser.parse(string));
            } catch (NbtException nbtException) {
                throw new CommandException("commands.give.tagError", nbtException.getMessage());
            }
        }

        boolean bl = playerEntity.inventory.addItem(itemStack);
        if (bl) {
            playerEntity.world
                .playSound(
                    (Entity)playerEntity,
                    "random.pop",
                    0.2F,
                    ((playerEntity.getRandom().nextFloat() - playerEntity.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F
                );
            playerEntity.playerMenu.updateListeners();
        }

        if (bl && itemStack.size <= 0) {
            itemStack.size = 1;
            source.addResult(CommandResults.Type.AFFECTED_ITEMS, i);
            ItemEntity itemEntity2 = playerEntity.dropItem(itemStack, false);
            if (itemEntity2 != null) {
                itemEntity2.makeFakeItem();
            }
        } else {
            source.addResult(CommandResults.Type.AFFECTED_ITEMS, i - itemStack.size);
            ItemEntity itemEntity = playerEntity.dropItem(itemStack, false);
            if (itemEntity != null) {
                itemEntity.setNoPickUpDelay();
                itemEntity.setOwner(playerEntity.getName());
            }
        }

        sendSuccess(source, this, "commands.give.success", itemStack.getDisplayName(), i, playerEntity.getName());
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return suggestMatching(args, this.getPlayerNames());
        } else {
            return args.length == 2 ? suggestMatching(args, Item.REGISTRY.keySet()) : null;
        }
    }

    protected String[] getPlayerNames() {
        return MinecraftServer.getInstance().getPlayerNames();
    }

    @Override
    public boolean hasTargetSelectorAt(String[] args, int index) {
        return index == 0;
    }
}
