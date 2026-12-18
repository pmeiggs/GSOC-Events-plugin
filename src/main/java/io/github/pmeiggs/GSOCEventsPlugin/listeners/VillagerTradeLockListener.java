package io.github.pmeiggs.GSOCEventsPlugin.listeners;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import org.bukkit.entity.ZombieVillager;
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
    private final NamespacedKey infectedVillagerKey;

    public VillagerTradeLockListener(JavaPlugin plugin) {
        this.lockedTradesKey = new NamespacedKey(plugin, "villager_trades_locked");
        this.infectedVillagerKey = new NamespacedKey(plugin, "infected_villager");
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

        // let the villager get its first job, then keep it from changing later
        if (hasLockedTrades(villager)
                || (villager.getProfession() != Villager.Profession.NONE
                && villager.getProfession() != event.getProfession())
                || !villager.getRecipes().isEmpty()) {
            lockTrades(villager);
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onProfessionObtained(VillagerCareerChangeEvent event) {
        Villager villager = event.getEntity();
        if (villager.isAdult() && event.getProfession() != Villager.Profession.NONE) {
            // lock after the first job change goes through
            lockTrades(villager);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onVillagerTransformed(EntityTransformEvent event) {
        if (event.getTransformReason() == EntityTransformEvent.TransformReason.INFECTION
                && event.getEntity() instanceof Villager villager
                && event.getTransformedEntity() instanceof ZombieVillager zombieVillager) {
            // remember converted villagers so curing keeps their trades
            zombieVillager.getPersistentDataContainer().set(
                    infectedVillagerKey, PersistentDataType.BYTE, (byte) 1
            );
            if (hasLockedTrades(villager)) {
                lockTrades(zombieVillager);
            }
            return;
        }

        if (event.getTransformReason() != EntityTransformEvent.TransformReason.CURED
                || !(event.getEntity() instanceof ZombieVillager zombieVillager)
                || !(event.getTransformedEntity() instanceof Villager villager)) {
            return;
        }

        boolean infected = zombieVillager.getPersistentDataContainer()
                .getOrDefault(infectedVillagerKey, PersistentDataType.BYTE, (byte) 0) == 1;
        if (infected) {
            if (hasLockedTrades(zombieVillager)) {
                lockTrades(villager);
            }
            return;
        }

        // reset natural zombie villagers so players can choose a new profession
        villager.getPersistentDataContainer().remove(lockedTradesKey);
        villager.setRecipes(java.util.List.of());
        villager.setProfession(Villager.Profession.NONE);
    }

    private boolean hasLockedTrades(Entity entity) {
        return entity.getPersistentDataContainer()
                .getOrDefault(lockedTradesKey, PersistentDataType.BYTE, (byte) 0) == 1;
    }

    private void lockTrades(Entity entity) {
        entity.getPersistentDataContainer().set(lockedTradesKey, PersistentDataType.BYTE, (byte) 1);
    }
}
