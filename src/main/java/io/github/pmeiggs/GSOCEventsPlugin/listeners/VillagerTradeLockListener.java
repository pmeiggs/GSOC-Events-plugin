package io.github.pmeiggs.GSOCEventsPlugin.listeners;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.event.entity.VillagerCareerChangeEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public class VillagerTradeLockListener implements Listener {
    private final NamespacedKey lockedTradesKey;

    public VillagerTradeLockListener(JavaPlugin plugin) {
        this.lockedTradesKey = new NamespacedKey(plugin, "villager_trades_locked");
    }

    @EventHandler
    public void onAcquireTrade(VillagerAcquireTradeEvent event) {
        if (event.getEntity() instanceof Villager villager) {
            if (!villager.isAdult()) {
                return;
            }

            lockTrades(villager);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCareerChange(VillagerCareerChangeEvent event) {
        Villager villager = event.getEntity();
        if (!villager.isAdult()) {
            return;
        }

        if (hasLockedTrades(villager) || !villager.getRecipes().isEmpty()) {
            lockTrades(villager);
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onZombieCured(EntityTransformEvent event) {
        if (event.getTransformReason() != EntityTransformEvent.TransformReason.CURED
                || !(event.getTransformedEntity() instanceof Villager villager)) {
            return;
        }
        villager.getPersistentDataContainer().remove(lockedTradesKey);
        villager.setRecipes(java.util.List.of());
        villager.setProfession(Villager.Profession.NONE);
    }

    private boolean hasLockedTrades(Villager villager) {
        return villager.getPersistentDataContainer()
                .getOrDefault(lockedTradesKey, PersistentDataType.BYTE, (byte) 0) == 1;
    }

    private void lockTrades(Villager villager) {
        villager.getPersistentDataContainer().set(lockedTradesKey, PersistentDataType.BYTE, (byte) 1);
    }
}
