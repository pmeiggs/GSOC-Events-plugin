package io.github.pmeiggs.GSOCEventsPlugin.listeners;

import io.papermc.paper.event.player.PlayerTradeEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class VillagerRerollListener implements Listener {
    private static final int MAX_REROLLS = 5;
    private static final int BASE_PRICE = 10;
    private static final int PRICE_STEP = 5;

    private final JavaPlugin plugin;
    private final NamespacedKey rerollOfferKey;
    private final NamespacedKey rerollTokenIdKey;
    private final NamespacedKey rerollsUsedKey;

    public VillagerRerollListener(JavaPlugin plugin) {
        this.plugin = plugin;
        this.rerollOfferKey = new NamespacedKey(plugin, "reroll_offer");
        this.rerollTokenIdKey = new NamespacedKey(plugin, "reroll_token_id");
        this.rerollsUsedKey = new NamespacedKey(plugin, "rerolls_used");
    }

    // This only puts the offer in the trade menu; the trade itself triggers the reroll.
    @EventHandler(ignoreCancelled = true)
    public void onVillagerInteract(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Villager villager)) {
            return;
        }

        // refresh the offer so the villager's current level and reroll count are used
        int used = villager.getPersistentDataContainer()
                .getOrDefault(rerollsUsedKey, PersistentDataType.INTEGER, 0);

        updateRerollOffer(villager, used);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerTrade(PlayerTradeEvent event) {
        if (!(event.getMerchant() instanceof Villager villager)) {
            return;
        }

        Player player = event.getPlayer();
        if (!isRerollOffer(event.getTrade())) {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                // check after the trade in case it caused the villager to level up
                if (!canReroll(villager)) {
                    player.closeInventory();
                    int used = villager.getPersistentDataContainer()
                            .getOrDefault(rerollsUsedKey, PersistentDataType.INTEGER, 0);
                    updateRerollOffer(villager, used);
                }
            });
            return;
        }

        if (!canReroll(villager)) {
            event.setCancelled(true);
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                player.closeInventory();
                int used = villager.getPersistentDataContainer()
                        .getOrDefault(rerollsUsedKey, PersistentDataType.INTEGER, 0);
                updateRerollOffer(villager, used);
            });
            return;
        }

        ItemStack rerollStar = event.getTrade().getResult().clone();
        ItemStack payment = event.getTrade().getIngredients().get(0).clone();

        var data = villager.getPersistentDataContainer();
        int used = data.getOrDefault(rerollsUsedKey, PersistentDataType.INTEGER, 0);
        if (used >= MAX_REROLLS) {
            event.setCancelled(true);
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                player.closeInventory();
                updateRerollOffer(villager, used);
            });
            return;
        }

        int newUsed = used + 1;
        data.set(rerollsUsedKey, PersistentDataType.INTEGER, newUsed);

        plugin.getServer().getScheduler().runTask(plugin, () -> {
            player.closeInventory();
            boolean rerolled = rerollTrades(villager);
            removeRerollStar(player, rerollStar);

            if (!rerolled) {
                // restore the count and refund the diamonds if new trades could not be made
                data.set(rerollsUsedKey, PersistentDataType.INTEGER, used);
                refundPayment(player, villager, payment);
                updateRerollOffer(villager, used);
                return;
            }

            updateRerollOffer(villager, newUsed);
        });
    }

    private void updateRerollOffer(Villager villager, int used) {
        List<MerchantRecipe> recipes = new ArrayList<>(villager.getRecipes());
        recipes.removeIf(this::isRerollOffer);

        Villager.Profession profession = villager.getProfession();
        if (profession == Villager.Profession.NONE || profession == Villager.Profession.NITWIT) {
            recipes.clear();
        } else if (canReroll(villager) && used < MAX_REROLLS) {
            int diamondPrice = BASE_PRICE + used * PRICE_STEP;
            recipes.add(createRerollOffer(diamondPrice, used));
        }

        villager.setRecipes(recipes);
    }

    private boolean canReroll(Villager villager) {
        Villager.Profession profession = villager.getProfession();
        // rerolls are only available before the villager levels up
        return villager.isAdult()
                && villager.getVillagerLevel() == 1
                && profession != Villager.Profession.NONE
                && profession != Villager.Profession.NITWIT;
    }

    private MerchantRecipe createRerollOffer(int diamondPrice, int used) {
        ItemStack reward = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = reward.getItemMeta();

        meta.displayName(Component.text("Reroll Trades"));
        meta.lore(List.of(
                Component.text("Reroll " + (used + 1) + " of " + MAX_REROLLS)
        ));
        meta.getPersistentDataContainer().set(
                rerollOfferKey, PersistentDataType.BYTE, (byte) 1
        );
        meta.getPersistentDataContainer().set(
                rerollTokenIdKey, PersistentDataType.STRING, UUID.randomUUID().toString()
        );
        reward.setItemMeta(meta);

        MerchantRecipe recipe = new MerchantRecipe(reward, 1);
        recipe.setIngredients(List.of(new ItemStack(Material.DIAMOND, diamondPrice)));
        recipe.setIgnoreDiscounts(true);
        return recipe;
    }

    private boolean isRerollOffer(MerchantRecipe recipe) {
        ItemStack result = recipe.getResult();
        return result.hasItemMeta()
                && result.getItemMeta().getPersistentDataContainer()
                .has(rerollOfferKey, PersistentDataType.BYTE);
    }

    private void removeRerollStar(Player player, ItemStack rerollStar) {
        ItemStack cursor = player.getItemOnCursor();

        if (cursor.isSimilar(rerollStar)) {
            if (cursor.getAmount() == 1) {
                player.setItemOnCursor(new ItemStack(Material.AIR));
            } else {
                cursor.setAmount(cursor.getAmount() - 1);
                player.setItemOnCursor(cursor);
            }
            return;
        }

        player.getInventory().removeItem(rerollStar);
    }

    private void refundPayment(Player player, Villager villager, ItemStack payment) {
        if (!player.isOnline()) {
            villager.getWorld().dropItemNaturally(villager.getLocation(), payment);
            return;
        }

        for (ItemStack leftover : player.getInventory().addItem(payment).values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), leftover);
        }
    }

    private boolean rerollTrades(Villager villager) {
        if (!canReroll(villager)) {
            return false;
        }

        List<MerchantRecipe> previousTrades = new ArrayList<>(villager.getRecipes());
        previousTrades.removeIf(this::isRerollOffer);

        // clear the old offers before asking the villager for replacement trades
        villager.setRecipes(List.of());

        if (!villager.addTrades(2)) {
            villager.setRecipes(previousTrades);
            plugin.getLogger().warning(
                    "Could not generate replacement trades for villager " + villager.getUniqueId()
            );
            return false;
        }

        return true;
    }
}