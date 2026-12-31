package net.minecraft.world.village.trade;

import java.io.IOException;
import java.util.ArrayList;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.PacketByteBuf;
import net.ornithemc.feather.constants.NbtTypes;

public class TradeOffers extends ArrayList<TradeOffer> {
    public TradeOffers() {
    }

    public TradeOffers(NbtCompound nbt) {
        this.readNbt(nbt);
    }

    public TradeOffer get(ItemStack primaryPayment, ItemStack secondaryPayment, int index) {
        if (index > 0 && index < this.size()) {
            TradeOffer tradeOffer = this.get(index);
            return !this.acceptsPayment(primaryPayment, tradeOffer.getPrimaryPayment())
                    || (secondaryPayment != null || tradeOffer.hasSecondaryPayment())
                        && (!tradeOffer.hasSecondaryPayment() || !this.acceptsPayment(secondaryPayment, tradeOffer.getSecondaryPayment()))
                    || primaryPayment.size < tradeOffer.getPrimaryPayment().size
                    || tradeOffer.hasSecondaryPayment() && secondaryPayment.size < tradeOffer.getSecondaryPayment().size
                ? null
                : tradeOffer;
        }

        for (int i = 0; i < this.size(); i++) {
            TradeOffer tradeOffer2 = this.get(i);
            if (this.acceptsPayment(primaryPayment, tradeOffer2.getPrimaryPayment())
                && primaryPayment.size >= tradeOffer2.getPrimaryPayment().size
                && (
                    !tradeOffer2.hasSecondaryPayment() && secondaryPayment == null
                        || tradeOffer2.hasSecondaryPayment()
                            && this.acceptsPayment(secondaryPayment, tradeOffer2.getSecondaryPayment())
                            && secondaryPayment.size >= tradeOffer2.getSecondaryPayment().size
                )) {
                return tradeOffer2;
            }
        }

        return null;
    }

    private boolean acceptsPayment(ItemStack payment, ItemStack requestedPayment) {
        return ItemStack.matchesItem(payment, requestedPayment)
            && (!requestedPayment.hasNbt() || payment.hasNbt() && NbtUtils.matches(requestedPayment.getNbt(), payment.getNbt(), false));
    }

    public void serialize(PacketByteBuf buffer) {
        buffer.writeByte((byte)(this.size() & 0xFF));

        for (int i = 0; i < this.size(); i++) {
            TradeOffer tradeOffer = this.get(i);
            buffer.writeItem(tradeOffer.getPrimaryPayment());
            buffer.writeItem(tradeOffer.getResult());
            ItemStack itemStack = tradeOffer.getSecondaryPayment();
            buffer.writeBoolean(itemStack != null);
            if (itemStack != null) {
                buffer.writeItem(itemStack);
            }

            buffer.writeBoolean(tradeOffer.isDisabled());
            buffer.writeInt(tradeOffer.getUses());
            buffer.writeInt(tradeOffer.getMaxUses());
        }
    }

    public static TradeOffers deserialize(PacketByteBuf buffer) throws IOException {
        TradeOffers tradeOffers = new TradeOffers();
        int i = buffer.readByte() & 255;

        for (int j = 0; j < i; j++) {
            ItemStack itemStack = buffer.readItem();
            ItemStack itemStack2 = buffer.readItem();
            ItemStack itemStack3 = null;
            if (buffer.readBoolean()) {
                itemStack3 = buffer.readItem();
            }

            boolean bl = buffer.readBoolean();
            int k = buffer.readInt();
            int l = buffer.readInt();
            TradeOffer tradeOffer = new TradeOffer(itemStack, itemStack3, itemStack2, k, l);
            if (bl) {
                tradeOffer.clearUses();
            }

            tradeOffers.add(tradeOffer);
        }

        return tradeOffers;
    }

    public void readNbt(NbtCompound nbt) {
        NbtList nbtList = nbt.getList("Recipes", NbtTypes.COMPOUND);

        for (int i = 0; i < nbtList.size(); i++) {
            NbtCompound nbtCompound = nbtList.getCompound(i);
            this.add(new TradeOffer(nbtCompound));
        }
    }

    public NbtCompound toNbt() {
        NbtCompound nbtCompound = new NbtCompound();
        NbtList nbtList = new NbtList();

        for (int i = 0; i < this.size(); i++) {
            TradeOffer tradeOffer = this.get(i);
            nbtList.addElement(tradeOffer.toNbt());
        }

        nbtCompound.put("Recipes", nbtList);
        return nbtCompound;
    }
}
