package net.momirealms.craftengine.bukkit.item;

import net.momirealms.craftengine.core.util.Key;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Stands for the class of CraftEngine, which is not there in the tests. */
public record BukkitItemDefinition(Key id, Material material) {

    public ItemStack buildBukkitItem() {
        return new ItemStack(material);
    }

    public ItemStack buildBukkitItem(Player player) {
        return new ItemStack(material);
    }
}
