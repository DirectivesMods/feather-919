package net.minecraft.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.attribute.AttributeModifier;
import net.minecraft.entity.living.attribute.EntityAttribute;
import net.minecraft.entity.living.effect.PotionHelper;
import net.minecraft.entity.living.effect.StatusEffect;
import net.minecraft.entity.living.effect.StatusEffectInstance;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.projectile.PotionEntity;
import net.minecraft.locale.I18n;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.stat.Stats;
import net.minecraft.text.Formatting;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;

public class PotionItem extends Item {
    private Map<Integer, List<StatusEffectInstance>> potionEffectsByMetadataCache = Maps.newHashMap();
    private static final Map<List<StatusEffectInstance>, Integer> ITEM_STACKS = Maps.newLinkedHashMap();

    public PotionItem() {
        this.setMaxStackSize(1);
        this.setHasCustomData(true);
        this.setMaxDamage(0);
        this.setCreativeModeTab(CreativeModeTab.BREWING);
    }

    public List<StatusEffectInstance> getPotionEffects(ItemStack stack) {
        if (stack.hasNbt() && stack.getNbt().contains("CustomPotionEffects", NbtTypes.LIST)) {
            List<StatusEffectInstance> list2 = Lists.newArrayList();
            NbtList nbtList = stack.getNbt().getList("CustomPotionEffects", NbtTypes.COMPOUND);

            for (int i = 0; i < nbtList.size(); i++) {
                NbtCompound nbtCompound = nbtList.getCompound(i);
                StatusEffectInstance statusEffectInstance = StatusEffectInstance.fromNbt(nbtCompound);
                if (statusEffectInstance != null) {
                    list2.add(statusEffectInstance);
                }
            }

            return list2;
        } else {
            List<StatusEffectInstance> list = this.potionEffectsByMetadataCache.get(stack.getMetadata());
            if (list == null) {
                list = PotionHelper.getStatusEffects(stack.getMetadata(), false);
                this.potionEffectsByMetadataCache.put(stack.getMetadata(), list);
            }

            return list;
        }
    }

    public List<StatusEffectInstance> getPotionEffects(int metadata) {
        List<StatusEffectInstance> list = this.potionEffectsByMetadataCache.get(metadata);
        if (list == null) {
            list = PotionHelper.getStatusEffects(metadata, false);
            this.potionEffectsByMetadataCache.put(metadata, list);
        }

        return list;
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, PlayerEntity player) {
        if (!player.abilities.creativeMode) {
            stack.size--;
        }

        if (!world.isClient) {
            List<StatusEffectInstance> list = this.getPotionEffects(stack);
            if (list != null) {
                for (StatusEffectInstance statusEffectInstance : list) {
                    player.addStatusEffect(new StatusEffectInstance(statusEffectInstance));
                }
            }
        }

        player.incrementStat(Stats.ITEMS_USED[Item.getId(this)]);
        if (!player.abilities.creativeMode) {
            if (stack.size <= 0) {
                return new ItemStack(Items.GLASS_BOTTLE);
            }

            player.inventory.addItem(new ItemStack(Items.GLASS_BOTTLE));
        }

        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.DRINK;
    }

    @Override
    public ItemStack startUsing(ItemStack stack, World world, PlayerEntity player) {
        if (isSplashPotion(stack.getMetadata())) {
            if (!player.abilities.creativeMode) {
                stack.size--;
            }

            world.playSound((Entity)player, "random.bow", 0.5F, 0.4F / (random.nextFloat() * 0.4F + 0.8F));
            if (!world.isClient) {
                world.addEntity(new PotionEntity(world, player, stack));
            }

            player.incrementStat(Stats.ITEMS_USED[Item.getId(this)]);
            return stack;
        } else {
            player.setItemInUse(stack, this.getUseDuration(stack));
            return stack;
        }
    }

    public static boolean isSplashPotion(int metadata) {
        return (metadata & 16384) != 0;
    }

    public int getPotionColor(int metadata) {
        return PotionHelper.getColor(metadata, false);
    }

    @Override
    public int getColorTint(ItemStack stack, int tint) {
        return tint > 0 ? 16777215 : this.getPotionColor(stack.getMetadata());
    }

    public boolean hasInstantPotionEffect(int metadata) {
        List<StatusEffectInstance> list = this.getPotionEffects(metadata);
        if (list != null && !list.isEmpty()) {
            for (StatusEffectInstance statusEffectInstance : list) {
                if (StatusEffect.BY_ID[statusEffectInstance.getId()].isInstant()) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    @Override
    public String getName(ItemStack stack) {
        if (stack.getMetadata() == 0) {
            return I18n.translate("item.emptyPotion.name").trim();
        }

        String string = "";
        if (isSplashPotion(stack.getMetadata())) {
            string = I18n.translate("potion.prefix.grenade").trim() + " ";
        }

        List<StatusEffectInstance> list = Items.POTION.getPotionEffects(stack);
        if (list != null && !list.isEmpty()) {
            String string2 = list.get(0).getName();
            string2 = string2 + ".postfix";
            return string + I18n.translate(string2).trim();
        } else {
            String string3 = PotionHelper.getPrefix(stack.getMetadata());
            return I18n.translate(string3).trim() + " " + super.getName(stack);
        }
    }

    @Override
    public void addHoverText(ItemStack stack, PlayerEntity player, List<String> tooltip, boolean advanced) {
        if (stack.getMetadata() != 0) {
            List<StatusEffectInstance> list = Items.POTION.getPotionEffects(stack);
            Multimap<String, AttributeModifier> multimap = HashMultimap.create();
            if (list != null && !list.isEmpty()) {
                for (StatusEffectInstance statusEffectInstance : list) {
                    String string = I18n.translate(statusEffectInstance.getName()).trim();
                    StatusEffect statusEffect = StatusEffect.BY_ID[statusEffectInstance.getId()];
                    Map<EntityAttribute, AttributeModifier> map = statusEffect.getModifiers();
                    if (map != null && map.size() > 0) {
                        for (Entry<EntityAttribute, AttributeModifier> entry : map.entrySet()) {
                            AttributeModifier attributeModifier = entry.getValue();
                            AttributeModifier attributeModifier2 = new AttributeModifier(
                                attributeModifier.getName(),
                                statusEffect.getModifier(statusEffectInstance.getAmplifier(), attributeModifier),
                                attributeModifier.getOperation()
                            );
                            multimap.put(entry.getKey().getName(), attributeModifier2);
                        }
                    }

                    if (statusEffectInstance.getAmplifier() > 0) {
                        string = string + " " + I18n.translate("potion.potency." + statusEffectInstance.getAmplifier()).trim();
                    }

                    if (statusEffectInstance.getDuration() > 20) {
                        string = string + " (" + StatusEffect.getDurationString(statusEffectInstance) + ")";
                    }

                    if (statusEffect.isHarmful()) {
                        tooltip.add(Formatting.RED + string);
                    } else {
                        tooltip.add(Formatting.GRAY + string);
                    }
                }
            } else {
                String string2 = I18n.translate("potion.empty").trim();
                tooltip.add(Formatting.GRAY + string2);
            }

            if (!multimap.isEmpty()) {
                tooltip.add("");
                tooltip.add(Formatting.DARK_PURPLE + I18n.translate("potion.effects.whenDrank"));

                for (Entry<String, AttributeModifier> entry2 : multimap.entries()) {
                    AttributeModifier attributeModifier3 = entry2.getValue();
                    double d = attributeModifier3.get();
                    double f;
                    if (attributeModifier3.getOperation() != 1 && attributeModifier3.getOperation() != 2) {
                        f = attributeModifier3.get();
                    } else {
                        f = attributeModifier3.get() * 100.0;
                    }

                    if (d > 0.0) {
                        tooltip.add(
                            Formatting.BLUE
                                + I18n.translate(
                                    "attribute.modifier.plus." + attributeModifier3.getOperation(),
                                    ItemStack.MODIFIER_FORMAT.format(f),
                                    I18n.translate("attribute.name." + entry2.getKey())
                                )
                        );
                    } else if (d < 0.0) {
                        f *= -1.0;
                        tooltip.add(
                            Formatting.RED
                                + I18n.translate(
                                    "attribute.modifier.take." + attributeModifier3.getOperation(),
                                    ItemStack.MODIFIER_FORMAT.format(f),
                                    I18n.translate("attribute.name." + entry2.getKey())
                                )
                        );
                    }
                }
            }
        }
    }

    @Override
    public boolean hasEnchantmentGlint(ItemStack stack) {
        List<StatusEffectInstance> list = this.getPotionEffects(stack);
        return list != null && !list.isEmpty();
    }

    @Override
    public void addToCreativeMenu(Item item, CreativeModeTab tab, List<ItemStack> inventory) {
        super.addToCreativeMenu(item, tab, inventory);
        if (ITEM_STACKS.isEmpty()) {
            for (int i = 0; i <= 15; i++) {
                for (int j = 0; j <= 1; j++) {
                    int k = i;
                    if (j == 0) {
                        k |= 8192;
                    } else {
                        k |= 16384;
                    }

                    for (int l = 0; l <= 2; l++) {
                        int m = k;
                        if (l != 0) {
                            if (l == 1) {
                                m |= 32;
                            } else if (l == 2) {
                                m |= 64;
                            }
                        }

                        List<StatusEffectInstance> list = PotionHelper.getStatusEffects(m, false);
                        if (list != null && !list.isEmpty()) {
                            ITEM_STACKS.put(list, m);
                        }
                    }
                }
            }
        }

        for (int n : ITEM_STACKS.values()) {
            inventory.add(new ItemStack(item, 1, n));
        }
    }
}
