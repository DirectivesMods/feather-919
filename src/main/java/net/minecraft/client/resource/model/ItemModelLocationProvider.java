package net.minecraft.client.resource.model;

import net.minecraft.item.ItemStack;

public interface ItemModelLocationProvider {
    ModelIdentifier getModelLocation(ItemStack item);
}
