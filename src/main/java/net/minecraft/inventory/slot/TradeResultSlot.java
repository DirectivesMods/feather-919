package net.minecraft.inventory.slot;

import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.stat.Stats;
import net.minecraft.world.village.trade.TradeOffer;
import net.minecraft.world.village.trade.Trader;
import net.minecraft.world.village.trade.TraderInventory;

public class TradeResultSlot extends InventorySlot {
    private final TraderInventory traderInventory;
    private PlayerEntity player;
    private int removeAmount;
    private final Trader trader;

    public TradeResultSlot(PlayerEntity player, Trader trader, TraderInventory traderInventory, int slot, int x, int y) {
        super(traderInventory, slot, x, y);
        this.player = player;
        this.trader = trader;
        this.traderInventory = traderInventory;
    }

    @Override
    public boolean isItemAllowed(ItemStack item) {
        return false;
    }

    @Override
    public ItemStack removeItem(int amount) {
        if (this.hasItem()) {
            this.removeAmount = this.removeAmount + Math.min(amount, this.getItem().size);
        }

        return super.removeItem(amount);
    }

    @Override
    protected void onQuickMoved(ItemStack item, int amount) {
        this.removeAmount += amount;
        this.checkAchievements(item);
    }

    @Override
    protected void checkAchievements(ItemStack item) {
        item.onResult(this.player.world, this.player, this.removeAmount);
        this.removeAmount = 0;
    }

    @Override
    public void onItemRemoved(PlayerEntity player, ItemStack item) {
        this.checkAchievements(item);
        TradeOffer tradeOffer = this.traderInventory.getOffer();
        if (tradeOffer != null) {
            ItemStack itemStack = this.traderInventory.getItem(0);
            ItemStack itemStack2 = this.traderInventory.getItem(1);
            if (this.acceptPayment(tradeOffer, itemStack, itemStack2) || this.acceptPayment(tradeOffer, itemStack2, itemStack)) {
                this.trader.trade(tradeOffer);
                player.incrementStat(Stats.TRADED_WITH_VILLAGER);
                if (itemStack != null && itemStack.size <= 0) {
                    itemStack = null;
                }

                if (itemStack2 != null && itemStack2.size <= 0) {
                    itemStack2 = null;
                }

                this.traderInventory.setItem(0, itemStack);
                this.traderInventory.setItem(1, itemStack2);
            }
        }
    }

    private boolean acceptPayment(TradeOffer offer, ItemStack primaryPayment, ItemStack secondaryPayment) {
        ItemStack itemStack = offer.getPrimaryPayment();
        ItemStack itemStack2 = offer.getSecondaryPayment();
        if (primaryPayment != null && primaryPayment.getItem() == itemStack.getItem()) {
            if (itemStack2 != null && secondaryPayment != null && itemStack2.getItem() == secondaryPayment.getItem()) {
                primaryPayment.size = primaryPayment.size - itemStack.size;
                secondaryPayment.size = secondaryPayment.size - itemStack2.size;
                return true;
            }

            if (itemStack2 == null && secondaryPayment == null) {
                primaryPayment.size = primaryPayment.size - itemStack.size;
                return true;
            }
        }

        return false;
    }
}
