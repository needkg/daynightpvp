package org.callv2.daynightpvp.integration;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicesManager;

/** Vault / VaultUnlocked legacy economy API. Only loaded when Vault is present. */
final class VaultHook implements Bank {

    private final Economy economy;

    private VaultHook(Economy economy) {
        this.economy = economy;
    }

    /** The current provider, or null when no economy plugin has registered one. */
    static VaultHook find(ServicesManager services) {
        RegisteredServiceProvider<Economy> rsp = services.getRegistration(Economy.class);
        return rsp == null ? null : new VaultHook(rsp.getProvider());
    }

    @Override
    public double balance(OfflinePlayer player) {
        return economy.getBalance(player);
    }

    @Override
    public boolean withdraw(OfflinePlayer player, double amount) {
        return economy.withdrawPlayer(player, amount).transactionSuccess();
    }

    @Override
    public void deposit(OfflinePlayer player, double amount) {
        economy.depositPlayer(player, amount);
    }
}
