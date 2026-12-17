package io.github.pmeiggs.GSOCEventsPlugin.listeners;

import io.github.pmeiggs.GSOCEventsPlugin.commands.PvpToggle;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.inventory.ItemStack;

public class WorldNerfListener implements Listener {

    private final PvpToggle pvpToggle;

    public WorldNerfListener(PvpToggle pvpToggle) {
        this.pvpToggle = pvpToggle;
    }

    // Adjust mob loot.
    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
//        if (event.getEntityType() == EntityType.EVOKER) { totems can now be dropped
//            event.getDrops().removeIf(drop -> drop.getType() == Material.TOTEM_OF_UNDYING);
//        }
        if (event.getEntityType().name().equals("BREEZE")) {
            for (ItemStack drop : event.getDrops()) {
                if (drop.getType() == Material.BREEZE_ROD) {
                    drop.setAmount(drop.getAmount() * 2);
                }
            }
        }
    }

    @EventHandler
    public void preventPickTotem(PlayerAttemptPickupItemEvent event){
        var player = event.getPlayer();
        var totem = event.getItem().getItemStack();
        if (pvpToggle.isPvpDisabled(player)) {
            return;
        }
        if (totem.getType() != Material.TOTEM_OF_UNDYING) {
            return;
        }
        if (hasTotem(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void totemInventory(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || pvpToggle.isPvpDisabled(player)
                || !hasTotem(player)) {
            return;
        }

        var clickedInventory = event.getClickedInventory();
        if (clickedInventory == null) {
            return;
        }
        boolean clickedTotem = isTotem(event.getCurrentItem());
        boolean cursorTotem = isTotem(event.getCursor());
        boolean hasInventoryTotem = hasTotemInInventory(player);
        if ((clickedInventory != player.getInventory() && clickedTotem)
                || (clickedInventory == player.getInventory() && cursorTotem && hasInventoryTotem)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void totemInventory(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || pvpToggle.isPvpDisabled(player)
                || !hasTotemInInventory(player)) {
            return;
        }

        int topInventorySize = event.getView().getTopInventory().getSize();
        boolean addsTotemToPlayerInventory = event.getNewItems().entrySet().stream()
                .anyMatch(entry -> entry.getKey() >= topInventorySize && isTotem(entry.getValue()));
        if (addsTotemToPlayerInventory) {
            event.setCancelled(true);
        }
    }

    private boolean hasTotem(Player player) {
        return hasTotemInInventory(player) || isTotem(player.getItemOnCursor());
    }

    private boolean hasTotemInInventory(Player player) {
        return player.getInventory().contains(Material.TOTEM_OF_UNDYING)
                || isTotem(player.getInventory().getItemInOffHand());
    }

    private boolean isTotem(ItemStack item) {
        return item != null && item.getType() == Material.TOTEM_OF_UNDYING;
    }
}
