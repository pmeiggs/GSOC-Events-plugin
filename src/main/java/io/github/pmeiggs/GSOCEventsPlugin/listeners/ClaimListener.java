package io.github.pmeiggs.GSOCEventsPlugin.listeners;

import io.github.pmeiggs.GSOCEventsPlugin.commands.PvpToggle;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

public class ClaimListener implements Listener {

    private final PvpToggle pvpToggle;

    public ClaimListener(PvpToggle pvpToggle) {
        this.pvpToggle = pvpToggle;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void stopClaim(PlayerInteractEvent event) {

        var player = event.getPlayer();

        if (pvpToggle.isPvpDisabled(player)) {
            return;// if  pvp disabled return early
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getItem() == null
                || event.getItem().getType() != Material.GOLDEN_HOE) {
            return; // if player doesnt right click with golden hoe return early
        }

        event.setCancelled(true); // cancel right click with golden hoe while pvp on
        player.sendMessage(Component.text("You cannot claim land while PvP is enabled!")
                .color(NamedTextColor.GRAY));
    }
}
