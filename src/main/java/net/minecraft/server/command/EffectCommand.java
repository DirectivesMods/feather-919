package net.minecraft.server.command;

import java.util.List;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.effect.StatusEffect;
import net.minecraft.entity.living.effect.StatusEffectInstance;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.exception.CommandException;
import net.minecraft.server.command.exception.IncorrectUsageException;
import net.minecraft.server.command.exception.InvalidNumberException;
import net.minecraft.server.command.source.CommandSource;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.math.BlockPos;

public class EffectCommand extends AbstractCommand {
    @Override
    public String getName() {
        return "effect";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(CommandSource source) {
        return "commands.effect.usage";
    }

    @Override
    public void run(CommandSource source, String[] args) throws CommandException {
        if (args.length < 2) {
            throw new IncorrectUsageException("commands.effect.usage");
        }

        LivingEntity livingEntity = parseEntity(source, args[0], LivingEntity.class);
        if (args[1].equals("clear")) {
            if (livingEntity.getStatusEffects().isEmpty()) {
                throw new CommandException("commands.effect.failure.notActive.all", livingEntity.getName());
            }

            livingEntity.clearStatusEffects();
            sendSuccess(source, this, "commands.effect.success.removed.all", livingEntity.getName());
        } else {
            int i;
            try {
                i = parseInt(args[1], 1);
            } catch (InvalidNumberException invalidNumberException) {
                StatusEffect statusEffect = StatusEffect.get(args[1]);
                if (statusEffect == null) {
                    throw invalidNumberException;
                }

                i = statusEffect.id;
            }

            int k = 600;
            int l = 30;
            int m = 0;
            if (i >= 0 && i < StatusEffect.BY_ID.length && StatusEffect.BY_ID[i] != null) {
                StatusEffect statusEffect2 = StatusEffect.BY_ID[i];
                if (args.length >= 3) {
                    l = parseInt(args[2], 0, 1000000);
                    if (statusEffect2.isInstant()) {
                        k = l;
                    } else {
                        k = l * 20;
                    }
                } else if (statusEffect2.isInstant()) {
                    k = 1;
                }

                if (args.length >= 4) {
                    m = parseInt(args[3], 0, 255);
                }

                boolean bl = true;
                if (args.length >= 5 && "true".equalsIgnoreCase(args[4])) {
                    bl = false;
                }

                if (l > 0) {
                    StatusEffectInstance statusEffectInstance = new StatusEffectInstance(i, k, m, false, bl);
                    livingEntity.addStatusEffect(statusEffectInstance);
                    sendSuccess(source, this, "commands.effect.success", new TranslatableText(statusEffectInstance.getName()), i, m, livingEntity.getName(), l);
                } else if (livingEntity.hasStatusEffect(i)) {
                    livingEntity.removeStatusEffect(i);
                    sendSuccess(
                        source, this, "commands.effect.success.removed", new TranslatableText(statusEffect2.getTranslationKey()), livingEntity.getName()
                    );
                } else {
                    throw new CommandException(
                        "commands.effect.failure.notActive", new TranslatableText(statusEffect2.getTranslationKey()), livingEntity.getName()
                    );
                }
            } else {
                throw new InvalidNumberException("commands.effect.notFound", i);
            }
        }
    }

    @Override
    public List<String> getSuggestions(CommandSource source, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return suggestMatching(args, this.getPlayerNames());
        } else if (args.length == 2) {
            return suggestMatching(args, StatusEffect.getKeys());
        } else {
            return args.length == 5 ? suggestMatching(args, "true", "false") : null;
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
