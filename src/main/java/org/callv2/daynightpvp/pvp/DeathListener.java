package org.callv2.daynightpvp.pvp;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.api.PvpPhase;
import org.callv2.daynightpvp.config.Tier;
import org.callv2.daynightpvp.config.WorldSettings;
import org.callv2.daynightpvp.integration.Bank;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

/** Items and money kept or lost to the killer when a player dies to another player. */
public final class DeathListener implements Listener {

    private final DayNightPvP plugin;

    public DeathListener(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        Player killer = victim.getKiller();
        WorldSettings s = plugin.settings(victim.getWorld());
        if (killer == null || killer.equals(victim) || s == null) return;

        keepItems(e, victim, s, plugin.tier(victim, s));
        if (s.bool("death-penalty.enabled")) loseMoney(victim, killer, s);
    }

    private record Slice(String key, int from, int to) {
    }

    // hotbar, main inventory, armor, offhand
    private static final List<Slice> SLICES = List.of(new Slice("pvp.keep.hotbar", 0, 9), new Slice("pvp.keep.inventory", 9, 36),
            new Slice("pvp.keep.armor", 36, 40), new Slice("pvp.keep.offhand", 40, 41));

    /** Keeps part of the victim's items; with every slice at 0 percent the death is left to vanilla. */
    private void keepItems(PlayerDeathEvent e, Player victim, WorldSettings s, Tier tier) {
        // a world or plugin that already keeps the whole inventory is never made worse
        if (e.getKeepInventory()) return;
        int[] percent = SLICES.stream().mapToInt(slice -> s.integer(slice.key(), tier)).toArray();
        if (Arrays.stream(percent).allMatch(p -> p == 0)) return;
        boolean split = s.bool("pvp.keep.split-stacks", tier);
        PlayerInventory inv = victim.getInventory();
        // the inventory stays on the player and its own drops are replaced by the lost items; other plugins' drops stay
        for (ItemStack item : inv.getContents()) e.getDrops().remove(item);
        e.setKeepInventory(true);
        RandomGenerator rng = ThreadLocalRandom.current();
        for (int i = 0; i < SLICES.size(); i++) {
            Slice slice = SLICES.get(i);
            List<Integer> slots = new ArrayList<>();
            for (int slot = slice.from(); slot < slice.to(); slot++) {
                ItemStack item = inv.getItem(slot);
                if (item != null && !item.getType().isAir()) slots.add(slot);
            }
            int[] amounts = slots.stream().mapToInt(slot -> inv.getItem(slot).getAmount()).toArray();
            int[] kept = KeepMath.keptAmounts(amounts, percent[i], split, rng);
            for (int n = 0; n < slots.size(); n++) {
                if (kept[n] >= amounts[n]) continue;
                ItemStack stack = inv.getItem(slots.get(n));
                ItemStack lost = withAmount(stack, amounts[n] - kept[n]);
                inv.setItem(slots.get(n), kept[n] == 0 ? null : withAmount(stack, kept[n]));
                // vanilla destroys these on death instead of dropping them
                if (!lost.containsEnchantment(Enchantment.VANISHING_CURSE)) e.getDrops().add(lost);
            }
        }
    }

    // ItemStack#asQuantity is Paper-only
    private static ItemStack withAmount(ItemStack stack, int amount) {
        ItemStack copy = stack.clone();
        copy.setAmount(amount);
        return copy;
    }

    private void loseMoney(Player victim, Player killer, WorldSettings s) {
        if (s.bool("death-penalty.only-at-night")
                && plugin.phases().phase(victim.getWorld()) != PvpPhase.NIGHT) return;
        Bank bank = plugin.integrations().bank();
        if (bank == null) return;
        List<String> granted = new ArrayList<>();
        for (PermissionAttachmentInfo p : victim.getEffectivePermissions()) {
            if (p.getValue() && LossMath.isLossNode(p.getPermission())) granted.add(p.getPermission().toLowerCase(Locale.ROOT));
        }
        double amount = LossMath.amount(bank.balance(victim), LossMath.percent(granted),
                s.dbl("death-penalty.max-amount"));
        if (amount <= 0 || !bank.withdraw(victim, amount)) return;
        String shown = String.format(Locale.ROOT, "%.2f", amount);
        victim.sendMessage(plugin.lang().get("death.lose-money", killer.getName(), shown));
        if (s.bool("death-penalty.killer-gets-money")) {
            bank.deposit(killer, amount);
            killer.sendMessage(plugin.lang().get("death.win-money", victim.getName(), shown));
        }
    }
}
