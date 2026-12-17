package io.github.pmeiggs.GSOCEventsPlugin.listeners.combat;

import io.github.pmeiggs.GSOCEventsPlugin.commands.PvpToggle;
import io.github.pmeiggs.GSOCEventsPlugin.combat.CombatTagTracker;
import io.papermc.paper.event.entity.EntityLungeEvent;
import org.bukkit.Material;
import org.bukkit.Bukkit;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CombatListener implements Listener {

    private final long combatCooldownMs; // Default 15 seconds; configurable in config.yml.
    private final HashMap<UUID, TextColor> previousUsernameColour = new HashMap<>();
    private final HashMap<UUID, Component> previousPlayerListName = new HashMap<>();
    private final JavaPlugin plugin;
    private final PvpToggle pvpToggle;
    private final CombatTagTracker combatTagTracker;
    private final Map<UUID, Long> lungeCooldownUntil = new HashMap<>();

    public CombatListener(JavaPlugin plugin, PvpToggle pvpToggle) {
        this(plugin, pvpToggle, new CombatTagTracker());
    }

    public CombatListener(JavaPlugin plugin, PvpToggle pvpToggle, CombatTagTracker combatTagTracker) {
        this.plugin = plugin;
        this.pvpToggle = pvpToggle;
        this.combatTagTracker = combatTagTracker;
        this.combatCooldownMs = combatTagTracker.getCombatCooldownMs();
    }

    private void tagPlayer(Player player, long now) {
        UUID playerId = player.getUniqueId();
        if (!previousUsernameColour.containsKey(playerId)) {
            previousUsernameColour.put(playerId, player.displayName().color());
            previousPlayerListName.put(playerId, player.playerListName());
        }

        player.displayName(player.displayName().color(NamedTextColor.RED));
        Component tabName = player.playerListName();
        player.playerListName((tabName == null
                ? Component.text(player.getName())
                : tabName).color(NamedTextColor.RED));
        combatTagTracker.tag(player, now);

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!combatTagTracker.isCurrentTag(playerId, now)) {
                return;
            }

            combatTagTracker.remove(playerId);
            restoreUsernameColour(playerId);
        }, (combatCooldownMs + 49) / 50);
    }

    private void restoreUsernameColour(UUID playerId) {
        if (!previousUsernameColour.containsKey(playerId)) {
            return;
        }

        TextColor previousColour = previousUsernameColour.remove(playerId);
        Component originalTabName = previousPlayerListName.remove(playerId);
        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            player.displayName(player.displayName().color(previousColour));
            player.playerListName(originalTabName);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        Player player = event.getPlayer();
        if (isCombatTagged(player)) { //added functionality for combat logging
            player.setHealth(0);
        }
        combatTagTracker.remove(playerId);
        restoreUsernameColour(playerId);
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        // Combat tagging for players
        long now = System.currentTimeMillis();
        if (event.getEntity() instanceof Player victim
                && event.getDamager() instanceof Player attacker) {
            tagPlayer(victim, now);
            tagPlayer(attacker, now);
        } else if (event.getEntity() instanceof Player victim
                && event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player attacker) {
            tagPlayer(victim, now);
            tagPlayer(attacker, now);
        }
    }
    @EventHandler
    private void disablePunch(EntityShootBowEvent bowShoot) {
        ItemStack bow = bowShoot.getBow();

        if(!(bowShoot.getEntity() instanceof Player player)) {//if entity isnt a player
            return;
        }

        if(pvpToggle.isPvpDisabled(player)){ //if player has pvp disabled
            return;
        }

        if(!(bow.containsEnchantment(Enchantment.PUNCH))) {//if bow doesnt have punch
            return;
        }

        bowShoot.setCancelled(true);
        player.sendMessage("§cYour bow has §lPunch! §r§cYou won't be able to use this one as your combat is toggled on.");
    }


    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item == null) return;
        if (!(event.getAction().name().contains("RIGHT"))) {
            return;
        }
        // Disable Enchanted GApples while having combat on
        if (!(pvpToggle.isPvpDisabled(player)) && (item.getType() == Material.ENCHANTED_GOLDEN_APPLE)) { //now only enchanted gapples disabled
            //disabled if combat is on, since players can eat before being tagged
            event.setCancelled(true);
            player.sendMessage("§cYou cannot consume §lEnchanted Golden Apples §r§cwhile having combat on!");
        }

        // Disable Ender Pearls in combat
        if (isCombatTagged(player) && item.getType() == Material.ENDER_PEARL) {
            event.setCancelled(true);
            player.sendMessage("§cYou cannot use §lEnder Pearls §r§cwhile in combat!");
        }

        // Disable Riptide Tridents while having combat on
        if (item.getType() == Material.TRIDENT) {
            if (!(pvpToggle.isPvpDisabled(player)) && item.containsEnchantment(Enchantment.RIPTIDE)) {
                event.setCancelled(true);//made it the same as gapples since people can just trident away
                player.sendMessage("§c§lRiptide Tridents §r§care disabled while combat is disabled!");
            }
        }
    }

    // Disable Elytra in combat
    @EventHandler
    public void onToggleFlight(EntityToggleGlideEvent event) {

        if(!(event.getEntity() instanceof Player player)) {
            return;
        }
        //fidxed, playertoggleflight doesnt consider elytra
        if (isCombatTagged(player)) {
            event.setCancelled(true);
            player.sendMessage("§c§lElytra flight §r§cis disabled during combat!");
        }
    }

    // Block restricted potion effects during combat/gameplay
    @EventHandler
    public void onPotionDrink(EntityPotionEffectEvent event) {
        if (event.getEntity() instanceof Player player) {
            PotionEffectType type = event.getModifiedType();
            if(pvpToggle.isPvpDisabled(player)) {
                return;
            }
            if (type != null && (type.equals(PotionEffectType.POISON)
                    || type.equals(PotionEffectType.WEAKNESS)
                    || type.equals(PotionEffectType.SLOWNESS)
                    || type.equals(PotionEffectType.SLOW_FALLING)
                    || type.equals(PotionEffectType.RESISTANCE))) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void maceDamageChange(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) {
            return;
        }

        if (!(event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK)) {
            return;
        }
        //get item in main hand of player
        if (player.getInventory().getItemInMainHand().getType() != Material.MACE) {
            return;
        }
        //set damage cap of mace at 8 hearts
        double cap = 16.0;
        double originalDamage = event.getDamage();

        if (event.getFinalDamage() > cap) {//this implementation of binary search is needed bc setDamage() reapplies the damage reducitonm from armror
            double low = 0.0;
            double high = originalDamage;

            for (int i = 0; i < 16; i++) {
                double candidate = (low + high) / 2.0;
                event.setDamage(candidate);

                if (event.getFinalDamage() > cap) {
                    high = candidate;
                } else {
                    low = candidate;
                }
            }

            event.setDamage(low); // low was checked to be at or under the cap
        }
    }

    @EventHandler//make the mage durability infinite
    public void maceDurabilityChange(PlayerItemDamageEvent durability) {
        if (durability.getItem().getType() == Material.MACE) {
            durability.setCancelled(true);
        }
    }

    @EventHandler//make the mace invulnerable to damage while dropped
    public void maceInvulnerableChange(PlayerDropItemEvent event) {
        Item dropped = event.getItemDrop();
        if (dropped.getItemStack().getType() == Material.MACE) {
            dropped.setInvulnerable(true);
        }
    }

    @EventHandler
    public void maceDespawnChange(ItemDespawnEvent event) {
        if (event.getEntity().getItemStack().getType() == Material.MACE) {
            event.setCancelled(true);
        }
    }
    @EventHandler
    public void onLunge(EntityLungeEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (pvpToggle.isPvpDisabled(player)) {
            return;
        }

        long now = System.currentTimeMillis();
        long cooldownMs = plugin.getConfig().getLong("lungeCooldownMs", 30000);
        UUID playerId = player.getUniqueId();

        Long cooldownUntil = lungeCooldownUntil.get(playerId); //get from map, if null then no cooldown

        if (cooldownUntil != null && now < cooldownUntil) {
            event.setCancelled(true);
            return; //return early if still in cooldown
        }

        lungeCooldownUntil.put(playerId, now + cooldownMs); //put in hashmap for cooldown tracking

        ItemStack spear = player.getInventory().getItemInMainHand(); //itemstack spear
        int cooldownTicks = (int) (cooldownMs / 1000 * 20);//conver ms to ticks from cooldown

        player.setCooldown(spear, cooldownTicks); //set visual cooldown for the player
    }

    //new method to verify if combat tagged
    public boolean isCombatTagged(Player player) {
        return combatTagTracker.isCombatTagged(player);
    }
}