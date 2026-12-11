package org.callv2.daynightpvp.integration;

import org.bukkit.OfflinePlayer;

/** The little the plugin needs from an economy; keeps Vault classes out of everything else. */
public interface Bank {
    double balance(OfflinePlayer player);

    /** True only when the economy confirmed the withdrawal. */
    boolean withdraw(OfflinePlayer player, double amount);

    void deposit(OfflinePlayer player, double amount);
}
