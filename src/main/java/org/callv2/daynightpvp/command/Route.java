package org.callv2.daynightpvp.command;

import java.util.Locale;

/** Decides what /dnp does for a sender; kept free of Bukkit so every row of the table is tested. */
public final class Route {

    public enum Action { HELP, STATUS_ALL, STATUS_OWN, RELOAD, OPEN_MENU, CANCEL, WHY, PVP, TOP, STATS, RANKING, DENIED, NOT_FOUND }

    private Route() {
    }

    /** {@code statusPermission} is true for the console and for administrators, who may always read the status. */
    public static Action of(boolean isPlayer, boolean admin, boolean statusPermission, String[] args) {
        return of(isPlayer, admin, statusPermission, admin, args);
    }

    /** {@code topPermission} is true for administrators and for whoever holds dnp.top. */
    public static Action of(boolean isPlayer, boolean admin, boolean statusPermission, boolean topPermission, String[] args) {
        // players without dnp.admin only see their own world; the console and administrators see every world
        Action status = !statusPermission ? Action.DENIED : isPlayer && !admin ? Action.STATUS_OWN : Action.STATUS_ALL;
        if (args.length == 0) return admin ? (isPlayer ? Action.OPEN_MENU : Action.HELP) : status;
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help" -> admin ? Action.HELP : Action.DENIED;
            case "status" -> status;
            case "reload" -> admin ? Action.RELOAD : Action.DENIED;
            case "why" -> admin ? Action.WHY : Action.DENIED;
            case "pvp" -> admin ? Action.PVP : Action.DENIED;
            case "stats" -> admin ? Action.STATS : Action.DENIED;
            case "ranking" -> admin ? Action.RANKING : Action.DENIED;
            case "top" -> topPermission ? Action.TOP : Action.DENIED;
            // internal target of the clickable cancel text: everyone else sees it as an unknown command
            case "cancel" -> isPlayer && admin ? Action.CANCEL : Action.NOT_FOUND;
            default -> Action.NOT_FOUND;
        };
    }
}
