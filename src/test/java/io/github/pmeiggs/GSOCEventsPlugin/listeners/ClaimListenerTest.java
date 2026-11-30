package io.github.pmeiggs.GSOCEventsPlugin.listeners;

import io.github.pmeiggs.GSOCEventsPlugin.GSOCEvents;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ClaimListenerTest {

    private GSOCEvents plugin;
    private PlayerMock player;
    private NamespacedKey pvpDisabledKey;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        plugin = MockBukkit.load(GSOCEvents.class);
        player = MockBukkit.getMock().addPlayer();
        pvpDisabledKey = new NamespacedKey(plugin, "pvp_disabled");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void blocksRightClickingBlockWithGoldenHoeWhilePvpIsEnabled() {
        PlayerInteractEvent event = interact(Action.RIGHT_CLICK_BLOCK, Material.GOLDEN_HOE);

        plugin.getServer().getPluginManager().callEvent(event);

        assertTrue(event.isCancelled());
    }

    @Test
    void allowsOtherItemsAndActionsWhilePvpIsEnabled() {
        PlayerInteractEvent otherItem = interact(Action.RIGHT_CLICK_BLOCK, Material.STICK);
        PlayerInteractEvent leftClick = interact(Action.LEFT_CLICK_BLOCK, Material.GOLDEN_HOE);

        plugin.getServer().getPluginManager().callEvent(otherItem);
        plugin.getServer().getPluginManager().callEvent(leftClick);

        assertFalse(otherItem.isCancelled());
        assertFalse(leftClick.isCancelled());
    }

    @Test
    void allowsGoldenHoeClaimInteractionWhenPvpIsDisabled() {
        player.getPersistentDataContainer().set(pvpDisabledKey, PersistentDataType.BYTE, (byte) 1);
        PlayerInteractEvent event = interact(Action.RIGHT_CLICK_BLOCK, Material.GOLDEN_HOE);

        plugin.getServer().getPluginManager().callEvent(event);

        assertFalse(event.isCancelled());
    }

    private PlayerInteractEvent interact(Action action, Material itemType) {
        ItemStack item = new ItemStack(itemType);
        player.getInventory().setItemInMainHand(item);
        Block block = player.getWorld().getBlockAt(0, 64, 0);
        return new PlayerInteractEvent(player, action, item, block, BlockFace.UP, EquipmentSlot.HAND);
    }
}
