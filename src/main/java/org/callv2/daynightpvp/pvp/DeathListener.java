package org.callv2.daynightpvp.pvp;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.api.PvpPhase;
import org.callv2.daynightpvp.config.WorldSettings;
import org.callv2.daynightpvp.integration.Bank;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Keep-inventory and money lost to the killer when a player dies to another player. */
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

        if (s.bool("pvp.keep-inventory-on-death")) {
            e.setKeepInventory(true);
            e.getDrops().clear();
        }
        if (s.bool("death-penalty.enabled")) loseMoney(victim, killer, s);
    }

    private void loseMoney(Player victim, Player killer, WorldSettings s) {
        if (s.bool("death-penalty.only-at-night")
                && plugin.phases().phase(victim.getWorld()) != PvpPhase.NIGHT) return;
        Bank bank = plugin.integrations().bank();
        if (bank == null) return;
        List<String> granted = new ArrayList<>();
        for (PermissionAttachmentInfo p : victim.getEffectivePermissions()) {
            if (p.getValue()) granted.add(p.getPermission().toLowerCase(Locale.ROOT));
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
