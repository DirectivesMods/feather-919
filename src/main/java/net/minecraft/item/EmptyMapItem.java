package net.minecraft.item;

import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.world.World;
import net.minecraft.world.map.SavedMapData;

public class EmptyMapItem extends NetworkSyncedItem {
    protected EmptyMapItem() {
        this.setCreativeModeTab(CreativeModeTab.MISC);
    }

    @Override
    public ItemStack startUsing(ItemStack stack, World world, PlayerEntity player) {
        ItemStack itemStack = new ItemStack(Items.FILLED_MAP, 1, world.getSavedDataCount("map"));
        String string = "map_" + itemStack.getMetadata();
        SavedMapData savedMapData = new SavedMapData(string);
        world.setSavedData(string, savedMapData);
        savedMapData.scale = 0;
        savedMapData.updateCenter(player.x, player.z, savedMapData.scale);
        savedMapData.dimension = (byte)world.dimension.getId();
        savedMapData.markDirty();
        stack.size--;
        if (stack.size <= 0) {
            return itemStack;
        }

        if (!player.inventory.addItem(itemStack.copy())) {
            player.dropItem(itemStack, false);
        }

        player.incrementStat(Stats.ITEMS_USED[Item.getId(this)]);
        return stack;
    }
}
