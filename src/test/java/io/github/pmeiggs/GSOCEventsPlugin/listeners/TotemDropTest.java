package io.github.pmeiggs.GSOCEventsPlugin.listeners;

import io.github.pmeiggs.GSOCEventsPlugin.GSOCEvents;
import io.github.pmeiggs.GSOCEventsPlugin.commands.PvpToggle;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TotemDropTest {
    private GSOCEvents plugin;
    private PvpToggle pvpToggle;

    @BeforeEach void setup() {
        MockBukkit.mock();
        plugin = MockBukkit.load(GSOCEvents.class);
        pvpToggle = new PvpToggle(plugin);
    }

    @AfterEach void cleanup() {
        MockBukkit.unmock();
    }


    @Test void playerDeathStillDropsTotems() {
        var player = MockBukkit.getMock().addPlayer();
        var totem = new ItemStack(Material.TOTEM_OF_UNDYING);
        var drops = new ArrayList<>(List.of(totem));
        var event = new org.bukkit.event.entity.PlayerDeathEvent(player,
                DamageSource.builder(DamageType.GENERIC).build(), drops, 0, 0, null, true);
        // Isolate loot handling from the existing uninitialized death-message listener.
        new io.github.pmeiggs.GSOCEventsPlugin.listeners.WorldNerfListener(pvpToggle).onEntityDeath(event);
        assertEquals(List.of(totem), event.getDrops());
    }

    @Test void otherMobsKeepTotemsAndExistingBreezeRodRuleStillWorks() {
        var player = MockBukkit.getMock().addPlayer();
        LivingEntity breeze = (LivingEntity) player.getWorld().spawnEntity(player.getLocation(), EntityType.BREEZE);
        var totem = new ItemStack(Material.TOTEM_OF_UNDYING);
        var rods = new ItemStack(Material.BREEZE_ROD, 2);
        var drops = new ArrayList<>(List.of(totem, rods));
        var event = new EntityDeathEvent(breeze, DamageSource.builder(DamageType.GENERIC).build(), drops);
        plugin.getServer().getPluginManager().callEvent(event);
        assertEquals(List.of(totem, rods), event.getDrops());
        assertEquals(4, rods.getAmount());
    }

    @Test void playerCannotPickUpAnotherTotemWhenAlreadyCarryingOne() {
        var player = MockBukkit.getMock().addPlayer();
        player.getInventory().addItem(new ItemStack(Material.TOTEM_OF_UNDYING));
        var droppedTotem = player.getWorld().dropItem(player.getLocation(),
                new ItemStack(Material.TOTEM_OF_UNDYING));
        var event = new PlayerAttemptPickupItemEvent(player, droppedTotem, 0);

        new WorldNerfListener(pvpToggle).preventPickTotem(event);

        assertTrue(event.isCancelled());
    }

    @Test void totemCapDoesNotBlockOtherItemPickups() {
        var player = MockBukkit.getMock().addPlayer();
        player.getInventory().addItem(new ItemStack(Material.TOTEM_OF_UNDYING));
        var droppedItem = player.getWorld().dropItem(player.getLocation(), new ItemStack(Material.EMERALD));
        var event = new PlayerAttemptPickupItemEvent(player, droppedItem, 0);

        new WorldNerfListener(pvpToggle).preventPickTotem(event);

        assertFalse(event.isCancelled());
    }

    @Test void cannotShiftClickAnotherTotemFromAChest() {
        var player = MockBukkit.getMock().addPlayer();
        player.getInventory().addItem(new ItemStack(Material.TOTEM_OF_UNDYING));
        var chest = Bukkit.createInventory(player, InventoryType.CHEST);
        chest.setItem(0, new ItemStack(Material.TOTEM_OF_UNDYING));
        var view = player.openInventory(chest);
        var event = new InventoryClickEvent(view, InventoryType.SlotType.CONTAINER, 0,
                ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);

        new WorldNerfListener(pvpToggle).totemInventory(event);

        assertTrue(event.isCancelled());
    }

    @Test void canMoveTheOnlyTotemWithinThePlayerInventory() {
        var player = MockBukkit.getMock().addPlayer();
        var chest = Bukkit.createInventory(player, InventoryType.CHEST);
        var view = player.openInventory(chest);
        var totem = new ItemStack(Material.TOTEM_OF_UNDYING);
        player.setItemOnCursor(totem);
        var event = new InventoryClickEvent(view, InventoryType.SlotType.CONTAINER,
                chest.getSize(), ClickType.LEFT, InventoryAction.PLACE_ALL);
        event.setCursor(totem);

        new WorldNerfListener(pvpToggle).totemInventory(event);

        assertFalse(event.isCancelled());
    }

    @Test void cannotDragAnotherTotemIntoPlayerInventory() {
        var player = MockBukkit.getMock().addPlayer();
        player.getInventory().addItem(new ItemStack(Material.TOTEM_OF_UNDYING));
        var chest = Bukkit.createInventory(player, InventoryType.CHEST);
        var view = player.openInventory(chest);
        var event = new InventoryDragEvent(view, new ItemStack(Material.AIR),
                new ItemStack(Material.TOTEM_OF_UNDYING), false,
                Map.of(chest.getSize(), new ItemStack(Material.TOTEM_OF_UNDYING)));

        new WorldNerfListener(pvpToggle).totemInventory(event);

        assertTrue(event.isCancelled());
    }

    @Test void canDragTheOnlyTotemIntoPlayerInventory() {
        var player = MockBukkit.getMock().addPlayer();
        var chest = Bukkit.createInventory(player, InventoryType.CHEST);
        var view = player.openInventory(chest);
        var totem = new ItemStack(Material.TOTEM_OF_UNDYING);
        var event = new InventoryDragEvent(view, totem, new ItemStack(Material.AIR),
                false, Map.of(chest.getSize(), totem));

        new WorldNerfListener(pvpToggle).totemInventory(event);

        assertFalse(event.isCancelled());
    }
}
