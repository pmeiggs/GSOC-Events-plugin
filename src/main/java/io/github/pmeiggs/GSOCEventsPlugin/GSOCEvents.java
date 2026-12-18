package io.github.pmeiggs.GSOCEventsPlugin;

import io.github.pmeiggs.config.PluginConfig;
import io.github.pmeiggs.GSOCEventsPlugin.commands.HealCommand;
import io.github.pmeiggs.GSOCEventsPlugin.commands.PvpToggle;
import io.github.pmeiggs.GSOCEventsPlugin.combat.CombatTagTracker;
import io.github.pmeiggs.GSOCEventsPlugin.commands.shortcuts.GamemodeCommands;
import io.github.pmeiggs.GSOCEventsPlugin.listeners.*;

import io.github.pmeiggs.GSOCEventsPlugin.listeners.combat.*;
import io.github.pmeiggs.GSOCEventsPlugin.recipes.CustomMaceRecipe;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.plugin.java.JavaPlugin;

public class GSOCEvents extends JavaPlugin {

    private PluginConfig pluginConfig;
    private CombatTagTracker combatTagTracker;
    private PvpToggle pvpToggle;

    @Override
    public void onEnable() {
        //Pass plugin config to loisteners
        pluginConfig = new PluginConfig(this);
        pluginConfig.load(); //load pluginconfig
        combatTagTracker = new CombatTagTracker(pluginConfig);
        pvpToggle = new PvpToggle(this, combatTagTracker);

        // Plugin startup logic
        IO.println("[pm] Plugin Started properly");
        //listeners
        loadListeners();
        //enchants
        loadCustomEnchants();

        //recipes
        loadRecipes();
        //commands
        loadCommands();

    }


    public void loadCustomEnchants(){

        Enchantment tunneling = Registry.ENCHANTMENT.get(TunnelingListener.getEnchantmentKey());
        if (tunneling == null) {
            getLogger().warning("Datapack enchantment fockysdatapack:tunneling was not loaded; tunneling will be inactive.");
        }
        getServer().getPluginManager().registerEvents(new TunnelingListener(this, pluginConfig, tunneling), this);

    }

    public void loadRecipes(){
        //mace recipe
        CustomMaceRecipe customMaceRecipe = new CustomMaceRecipe(this);

        customMaceRecipe.removeRecipe();
        customMaceRecipe.addRecipe();

    }

    public void loadListeners() {//load listeners
        getServer().getOnlinePlayers().forEach(pvpToggle::refreshClaimPermissions);
        getServer().getPluginManager().registerEvents(new CombatListener(this, pvpToggle, combatTagTracker), this);
        getServer().getPluginManager().registerEvents(new WorldNerfListener(pvpToggle), this);
        getServer().getPluginManager().registerEvents(new ConnectionListener(pluginConfig, pvpToggle), this);
        getServer().getPluginManager().registerEvents(new DroppedItemsListener(this, pvpToggle), this);
        getServer().getPluginManager().registerEvents(new CrystalListener(pluginConfig), this);
        getServer().getPluginManager().registerEvents(new NetheriteListener(pluginConfig), this);
        getServer().getPluginManager().registerEvents(new VillagerTradeLockListener(this), this);
        getServer().getPluginManager().registerEvents(new VillagerBreedingListener(this), this);
        getServer().getPluginManager().registerEvents(new LibrarianBookPriceListener(pluginConfig), this);
        getServer().getPluginManager().registerEvents(new EnchantmentCapListener(pluginConfig), this);
        getServer().getPluginManager().registerEvents(new VillagerRerollListener(this), this);
        //hide invisible player kills

        getServer().getPluginManager().registerEvents(new InvisibleKillListener(pluginConfig), this);

        //register maceblocker listener#
        getServer().getPluginManager().registerEvents(new MaceEnchantListener(), this);
        //register cartpvp listener
        getServer().getPluginManager().registerEvents(new CartPvpListener(), this);

    }

    public void loadCommands() {
        //register pvp toggle command
        registerCommand("togglepvp", pvpToggle);
        getServer().getPluginManager().registerEvents(new PvpDamageListener(pvpToggle), this);

        //register heal command
        registerCommand("heal", new HealCommand());

        //register gamemode command shortcuts
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS,event -> {
            event.registrar().register(GamemodeCommands.create());
        });
    }
    @Override
    public void onDisable() {
        pvpToggle.clearClaimPermissionAttachments();
        // Plugin shutdown logic
        IO.println("[pm] Plugin Stopped properly");
    }
}
