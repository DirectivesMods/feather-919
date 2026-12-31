package net.minecraft.item;

import com.google.common.base.Function;
import net.minecraft.block.Block;
import net.minecraft.block.DoublePlantBlock;
import net.minecraft.client.world.color.GrassColors;

public class BushItem extends VariantBlockItem {
    public BushItem(Block block, Block block2, Function<ItemStack, String> function) {
        super(block, block2, function);
    }

    @Override
    public int getColorTint(ItemStack stack, int tint) {
        DoublePlantBlock.Variant variant = DoublePlantBlock.Variant.byId(stack.getMetadata());
        return variant != DoublePlantBlock.Variant.GRASS && variant != DoublePlantBlock.Variant.FERN
            ? super.getColorTint(stack, tint)
            : GrassColors.getColor(0.5, 1.0);
    }
}
