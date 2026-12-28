package com.nexomc.nexo.items;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Stands for the class of Nexo, which is not there in the tests. */
public record ItemBuilder(Material material) {

    public ItemStack build() {
        return new ItemStack(material);
    }
}
