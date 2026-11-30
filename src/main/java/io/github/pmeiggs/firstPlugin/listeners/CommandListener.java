package io.github.pmeiggs.firstPlugin.listeners;

import io.github.pmeiggs.firstPlugin.commands.PvpToggle;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.Set;

public class CommandListener implements Listener {

    private static final Set<String> RESTRICTED_COMMANDS = Set.of("claim", "claims");//set holding all restricted commands, just add the command ui want

    private final PvpToggle pvpToggle;

    public CommandListener(PvpToggle pvpToggle) {
        this.pvpToggle = pvpToggle;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (pvpToggle.isPvpDisabled(player)) {
            return;
        }

        if (isRestrictedCommand(event.getMessage())) {
            event.setCancelled(true);
            player.sendMessage(Component.text("You cannot use this command while PvP is enabled.")
                    .color(NamedTextColor.GRAY));//message for restricted commands
        }
    }

    private static boolean isRestrictedCommand(String message) {
        String command = message.trim(); //trim the command
        int commandEnd = 0;
        while (commandEnd < command.length()
                && !Character.isWhitespace(command.charAt(commandEnd))) {
            commandEnd++;
        }
        command = command.substring(0, commandEnd);

        if (command.startsWith("/")) {
            command = command.substring(1);
        }
        int namespaceSeparator = command.lastIndexOf(':');
        if (namespaceSeparator >= 0) {
            command = command.substring(namespaceSeparator + 1);
        }

        return RESTRICTED_COMMANDS.contains(command.toLowerCase(Locale.ROOT));
    }

}
