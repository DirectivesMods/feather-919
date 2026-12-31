package net.minecraft.item;

import java.util.List;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.inventory.slot.InventorySlot;
import net.minecraft.locale.I18n;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.network.packet.s2c.play.InventoryMenuSlotContentS2CPacket;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.text.Formatting;
import net.minecraft.text.LiteralText;
import net.minecraft.text.StringUtils;
import net.minecraft.text.Text;
import net.minecraft.text.TextUtils;
import net.minecraft.world.World;
import net.ornithemc.feather.constants.NbtTypes;

public class WrittenBookItem extends Item {
    public WrittenBookItem() {
        this.setMaxStackSize(1);
    }

    public static boolean isValid(NbtCompound tag) {
        if (!BookAndQuillItem.isValid(tag)) {
            return false;
        }

        if (!tag.contains("title", NbtTypes.STRING)) {
            return false;
        }

        String string = tag.getString("title");
        return string == null || string.length() > 32 ? false : tag.contains("author", NbtTypes.STRING);
    }

    public static int getGeneration(ItemStack stack) {
        return stack.getNbt().getInt("generation");
    }

    @Override
    public String getName(ItemStack stack) {
        if (stack.hasNbt()) {
            NbtCompound nbtCompound = stack.getNbt();
            String string = nbtCompound.getString("title");
            if (!StringUtils.isStringEmpty(string)) {
                return string;
            }
        }

        return super.getName(stack);
    }

    @Override
    public void addHoverText(ItemStack stack, PlayerEntity player, List<String> tooltip, boolean advanced) {
        if (stack.hasNbt()) {
            NbtCompound nbtCompound = stack.getNbt();
            String string = nbtCompound.getString("author");
            if (!StringUtils.isStringEmpty(string)) {
                tooltip.add(Formatting.GRAY + I18n.translate("book.byAuthor", string));
            }

            tooltip.add(Formatting.GRAY + I18n.translate("book.generation." + nbtCompound.getInt("generation")));
        }
    }

    @Override
    public ItemStack startUsing(ItemStack stack, World world, PlayerEntity player) {
        if (!world.isClient) {
            this.resolvePages(stack, player);
        }

        player.openEditBookScreen(stack);
        player.incrementStat(Stats.ITEMS_USED[Item.getId(this)]);
        return stack;
    }

    private void resolvePages(ItemStack item, PlayerEntity player) {
        if (item != null && item.getNbt() != null) {
            NbtCompound nbtCompound = item.getNbt();
            if (!nbtCompound.getBoolean("resolved")) {
                nbtCompound.putBoolean("resolved", true);
                if (isValid(nbtCompound)) {
                    NbtList nbtList = nbtCompound.getList("pages", NbtTypes.STRING);

                    for (int i = 0; i < nbtList.size(); i++) {
                        String string = nbtList.getString(i);

                        Text text2;
                        try {
                            text2 = Text.Serializer.fromJson(string);
                            text2 = TextUtils.updateForEntity(player, text2, player);
                        } catch (Exception exception) {
                            text2 = new LiteralText(string);
                        }

                        nbtList.setElement(i, new NbtString(Text.Serializer.toJson(text2)));
                    }

                    nbtCompound.put("pages", nbtList);
                    if (player instanceof ServerPlayerEntity && player.getItemInHand() == item) {
                        InventorySlot inventorySlot = player.menu.getSlot(player.inventory, player.inventory.selectedSlot);
                        ((ServerPlayerEntity)player).networkHandler.sendPacket(new InventoryMenuSlotContentS2CPacket(0, inventorySlot.index, item));
                    }
                }
            }
        }
    }

    @Override
    public boolean hasEnchantmentGlint(ItemStack stack) {
        return true;
    }
}
