package io.github.pmeiggs.GSOCEventsPlugin.listeners;

import io.github.pmeiggs.GSOCEventsPlugin.GSOCEvents;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Villager;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.event.entity.VillagerCareerChangeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VillagerTradeLockListenerTest {

    private GSOCEvents plugin;
    private World world;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        plugin = MockBukkit.load(GSOCEvents.class);
        world = MockBukkit.getMock().addSimpleWorld("world");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void careerChangeIsAllowedBeforeVillagerAcquiresTrades() {
        Villager villager = createVillager();

        assertFalse(careerChange(villager).isCancelled());
    }

    @Test
    void careerChangeIsBlockedAfterVillagerAcquiresFirstTrade() {
        Villager villager = createVillager();
        VillagerAcquireTradeEvent acquireTradeEvent = new VillagerAcquireTradeEvent(
                villager,
                new MerchantRecipe(new ItemStack(Material.EMERALD), 10)
        );
        Bukkit.getPluginManager().callEvent(acquireTradeEvent);

        assertFalse(acquireTradeEvent.isCancelled());
        assertTrue(careerChange(villager).isCancelled());
    }

    @Test
    void careerChangeIsBlockedForExistingVillagerWithTrades() {
        Villager villager = createVillager();
        villager.setRecipes(List.of(new MerchantRecipe(new ItemStack(Material.EMERALD), 10)));

        assertTrue(careerChange(villager).isCancelled());
    }

    @Test
    void careerChangeIsBlockedAfterVillagerObtainsProfession() {
        Villager villager = createVillager();
        villager.setProfession(Villager.Profession.LIBRARIAN);

        assertFalse(careerChange(villager).isCancelled());
        assertTrue(careerChange(villager).isCancelled());
    }

    @Test
    void curingNaturalZombieVillagerClearsProfessionAndTrades() {
        Villager villager = createVillager();
        MerchantRecipe recipe = new MerchantRecipe(new ItemStack(Material.EMERALD), 10);
        villager.setProfession(Villager.Profession.LIBRARIAN);
        villager.setRecipes(List.of(recipe));
        ZombieVillager zombieVillager = world.spawn(
                new Location(world, 1, 64, 0), ZombieVillager.class
        );

        EntityTransformEvent event = new EntityTransformEvent(
                zombieVillager,
                List.of(villager),
                EntityTransformEvent.TransformReason.CURED
        );
        Bukkit.getPluginManager().callEvent(event);

        assertEquals(Villager.Profession.NONE, villager.getProfession());
        assertTrue(villager.getRecipes().isEmpty());
        assertFalse(careerChange(villager).isCancelled());
        assertTrue(careerChange(villager).isCancelled());
    }

    @Test
    void curingZombieVillagerConvertedFromVillagerPreservesProfessionAndTrades() {
        Villager originalVillager = createVillager();
        originalVillager.setProfession(Villager.Profession.LIBRARIAN);
        originalVillager.setRecipes(List.of(
                new MerchantRecipe(new ItemStack(Material.EMERALD), 10)
        ));
        ZombieVillager zombieVillager = world.spawn(
                new Location(world, 1, 64, 0), ZombieVillager.class
        );

        Bukkit.getPluginManager().callEvent(new EntityTransformEvent(
                originalVillager,
                List.of(zombieVillager),
                EntityTransformEvent.TransformReason.INFECTION
        ));

        Villager curedVillager = createVillager();
        curedVillager.setProfession(Villager.Profession.LIBRARIAN);
        curedVillager.setRecipes(originalVillager.getRecipes());
        Bukkit.getPluginManager().callEvent(new EntityTransformEvent(
                zombieVillager,
                List.of(curedVillager),
                EntityTransformEvent.TransformReason.CURED
        ));

        assertEquals(Villager.Profession.LIBRARIAN, curedVillager.getProfession());
        assertEquals(1, curedVillager.getRecipes().size());
        assertEquals(Material.EMERALD, curedVillager.getRecipes().get(0).getResult().getType());
        assertTrue(careerChange(curedVillager).isCancelled());
    }

    private Villager createVillager() {
        return world.spawn(new Location(world, 0, 64, 0), Villager.class);
    }

    private VillagerCareerChangeEvent careerChange(Villager villager) {
        VillagerCareerChangeEvent event = new VillagerCareerChangeEvent(
                villager,
                Villager.Profession.LIBRARIAN,
                VillagerCareerChangeEvent.ChangeReason.LOSING_JOB
        );
        Bukkit.getPluginManager().callEvent(event);
        return event;
    }
}
