package net.minecraft.server.command;

import java.util.List;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.exception.InvalidNumberException;
import net.minecraft.server.command.source.CommandResults;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.util.math.BlockPos;

public class EnchantCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "enchant";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.enchant.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 2) {
            throw new IncorrectUsageException("commands.enchant.usage");
        }

        PlayerEntity playerEntity = parsePlayer(source, args[0]);
        source.addResult(CommandResults.Type.AFFECTED_ITEMS, 0);

        int i;
        try {
            i = parseInt(args[1], 0);
        } catch (InvalidNumberException invalidNumberException) {
            Enchantment enchantment = Enchantment.byKey(args[1]);
            if (enchantment == null) {
                throw invalidNumberException;
            }

            i = enchantment.id;
        }

        int k = 1;
        ItemStack itemStack = playerEntity.getItemInHand();
        if (itemStack == null) {
            throw new CommandException("commands.enchant.noItem");
        }

        Enchantment enchantment2 = Enchantment.byId(i);
        if (enchantment2 == null) {
            throw new InvalidNumberException("commands.enchant.notFound", i);
        }

        if (!enchantment2.canEnchant(itemStack)) {
            throw new CommandException("commands.enchant.cantEnchant");
        }

        if (args.length >= 3) {
            k = parseInt(args[2], enchantment2.getMinLevel(), enchantment2.getMaxLevel());
        }

        if (itemStack.hasNbt()) {
            NbtList nbtList = itemStack.getEnchantments();
            if (nbtList != null) {
                for (int l = 0; l < nbtList.size(); l++) {
                    int m = nbtList.getCompound(l).getShort("id");
                    if (Enchantment.byId(m) != null) {
                        Enchantment enchantment3 = Enchantment.byId(m);
                        if (!enchantment3.isCompatible(enchantment2)) {
                            throw new CommandException(
                                "commands.enchant.cantCombine", enchantment2.getName(k), enchantment3.getName(nbtList.getCompound(l).getShort("lvl"))
                            );
                        }
                    }
                }
            }
        }

        itemStack.addEnchantment(enchantment2, k);
        sendSuccess(source, this, "commands.enchant.success");
        source.addResult(CommandResults.Type.AFFECTED_ITEMS, 1);
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return suggestMatching(args, this.getPlayerNames());
        } else {
            return args.length == 2 ? suggestMatching(args, Enchantment.getKeys()) : null;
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
