package io.github.pmeiggs.GSOCEventsPlugin.listeners;

import io.github.pmeiggs.GSOCEventsPlugin.GSOCEvents;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CommandListenerTest {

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
    void blocksClaimAndClaimsCommandsWhilePvpIsEnabled() {
        assertBlocked("/claim");
        assertBlocked("/claims");
        assertBlocked("/CLAIM args");
        assertBlocked("/plugin:claims args");
    }

    @Test
    void allowsUnrelatedAndSimilarlyNamedCommands() {
        assertAllowed("/claiminfo");
        assertAllowed("/claims-info");
        assertAllowed("/home");
    }

    @Test
    void allowsRestrictedCommandsWhenPvpIsDisabled() {
        setPvpDisabled(player, true);

        assertAllowed("/claim");
        assertAllowed("/claims");
    }

    private void assertBlocked(String message) {
        PlayerCommandPreprocessEvent event = commandEvent(player, message);
        plugin.getServer().getPluginManager().callEvent(event);
        assertTrue(event.isCancelled(), message + " should be blocked");
    }

    private void assertAllowed(String message) {
        PlayerCommandPreprocessEvent event = commandEvent(player, message);
        plugin.getServer().getPluginManager().callEvent(event);
        assertFalse(event.isCancelled(), message + " should be allowed");
    }

    private PlayerCommandPreprocessEvent commandEvent(Player player, String message) {
        return new PlayerCommandPreprocessEvent(player, message);
    }

    private void setPvpDisabled(Player player, boolean disabled) {
        if (disabled) {
            player.getPersistentDataContainer().set(pvpDisabledKey, PersistentDataType.BYTE, (byte) 1);
        } else {
            player.getPersistentDataContainer().remove(pvpDisabledKey);
        }
    }
}
