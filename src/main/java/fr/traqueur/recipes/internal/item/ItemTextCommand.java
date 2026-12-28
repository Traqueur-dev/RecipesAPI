package fr.traqueur.recipes.internal.item;

import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Gives the text of the item in hand.
 */
public final class ItemTextCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only a player holds an item.");
            return true;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR) {
            sender.sendMessage("Hold an item first.");
            return true;
        }
        String text = quoted(ItemParser.text(item));
        TextComponent message = new TextComponent(text + " (click to copy)");
        message.setClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, text));
        player.spigot().sendMessage(message);
        return true;
    }

    /** Quotes the text for YAML when it needs it. */
    static String quoted(String text) {
        return text.matches("[a-z0-9_]+") ? text : "'" + text.replace("'", "''") + "'";
    }
}
