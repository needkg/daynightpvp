package org.callv2.daynightpvp.command;

import org.callv2.daynightpvp.command.Route.Action;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RouteTest {

    private static final String[] NONE = {};

    private static String[] args(String... a) {
        return a;
    }

    @Test
    void console() {
        assertEquals(Action.HELP, Route.of(false, true, true, NONE));
        assertEquals(Action.HELP, Route.of(false, true, true, args("help")));
        assertEquals(Action.STATUS_ALL, Route.of(false, true, true, args("status")));
        assertEquals(Action.STATUS_ALL, Route.of(false, true, true, args("status", "world")));
        assertEquals(Action.RELOAD, Route.of(false, true, true, args("reload")));
        assertEquals(Action.NOT_FOUND, Route.of(false, true, true, args("cancel")));
        assertEquals(Action.NOT_FOUND, Route.of(false, true, true, args("foo")));
    }

    @Test
    void extraArgumentsAfterHelpAndReloadAreIgnored() {
        assertEquals(Action.HELP, Route.of(false, true, true, args("help", "x")));
        assertEquals(Action.RELOAD, Route.of(false, true, true, args("reload", "x")));
        assertEquals(Action.HELP, Route.of(true, true, true, args("help", "x")));
        assertEquals(Action.RELOAD, Route.of(true, true, true, args("reload", "x")));
    }

    /** Bukkit never produces this sender (the console has every permission); the table still answers it. */
    @Test
    void nonPlayerWithoutAdminButWithStatusPermissionSeesEveryWorld() {
        assertEquals(Action.STATUS_ALL, Route.of(false, false, true, NONE));
        assertEquals(Action.STATUS_ALL, Route.of(false, false, true, args("status")));
        assertEquals(Action.DENIED, Route.of(false, false, true, args("help")));
        assertEquals(Action.DENIED, Route.of(false, false, true, args("reload")));
    }

    @Test
    void adminPlayer() {
        assertEquals(Action.OPEN_MENU, Route.of(true, true, true, NONE));
        assertEquals(Action.HELP, Route.of(true, true, true, args("help")));
        assertEquals(Action.STATUS_ALL, Route.of(true, true, true, args("status")));
        assertEquals(Action.STATUS_ALL, Route.of(true, true, true, args("status", "world")));
        assertEquals(Action.RELOAD, Route.of(true, true, true, args("reload")));
        assertEquals(Action.CANCEL, Route.of(true, true, true, args("cancel")));
        assertEquals(Action.NOT_FOUND, Route.of(true, true, true, args("foo")));
    }

    @Test
    void statusOnlyPlayer() {
        assertEquals(Action.STATUS_OWN, Route.of(true, false, true, NONE));
        assertEquals(Action.DENIED, Route.of(true, false, true, args("help")));
        assertEquals(Action.STATUS_OWN, Route.of(true, false, true, args("status")));
        assertEquals(Action.STATUS_OWN, Route.of(true, false, true, args("status", "world")));
        assertEquals(Action.DENIED, Route.of(true, false, true, args("reload")));
        assertEquals(Action.NOT_FOUND, Route.of(true, false, true, args("cancel")));
        assertEquals(Action.NOT_FOUND, Route.of(true, false, true, args("foo")));
    }

    @Test
    void playerWithoutAnyPermission() {
        assertEquals(Action.DENIED, Route.of(true, false, false, NONE));
        assertEquals(Action.DENIED, Route.of(true, false, false, args("help")));
        assertEquals(Action.DENIED, Route.of(true, false, false, args("status")));
        assertEquals(Action.DENIED, Route.of(true, false, false, args("status", "world")));
        assertEquals(Action.DENIED, Route.of(true, false, false, args("reload")));
        assertEquals(Action.NOT_FOUND, Route.of(true, false, false, args("cancel")));
        assertEquals(Action.NOT_FOUND, Route.of(true, false, false, args("foo")));
    }

    @Test
    void theFirstArgumentIsCaseInsensitive() {
        assertEquals(Action.HELP, Route.of(true, true, true, args("HELP")));
        assertEquals(Action.STATUS_ALL, Route.of(false, true, true, args("Status")));
        assertEquals(Action.RELOAD, Route.of(true, true, true, args("ReLoAd")));
        assertEquals(Action.CANCEL, Route.of(true, true, true, args("CANCEL")));
        assertEquals(Action.STATUS_OWN, Route.of(true, false, true, args("STATUS")));
    }

    @Test
    void adminToolsAreForAdministratorsIncludingTheConsole() {
        for (String cmd : new String[]{"why", "pvp", "ranking"}) {
            Action expected = Action.valueOf(cmd.toUpperCase());
            assertEquals(expected, Route.of(true, true, true, true, args(cmd)));
            assertEquals(expected, Route.of(false, true, true, true, args(cmd)));
            assertEquals(Action.DENIED, Route.of(true, false, true, true, args(cmd)));
            assertEquals(Action.DENIED, Route.of(true, false, false, false, args(cmd)));
        }
    }

    @Test
    void statsIsNotACommandAnymore() {
        assertEquals(Action.NOT_FOUND, Route.of(false, true, true, true, args("stats", "Ana")));
    }

    @Test
    void topFollowsItsOwnPermission() {
        assertEquals(Action.TOP, Route.of(true, false, false, true, args("top")));
        assertEquals(Action.TOP, Route.of(false, true, true, true, args("top", "all")));
        assertEquals(Action.DENIED, Route.of(true, false, true, false, args("top")));
    }

    @Test
    void theFourArgumentFormGivesAdministratorsTheTopPermission() {
        assertEquals(Action.TOP, Route.of(true, true, true, args("top")));
        assertEquals(Action.DENIED, Route.of(true, false, true, args("top")));
    }

    @Test
    void cancelIsStillHiddenFromTheConsole() {
        assertEquals(Action.NOT_FOUND, Route.of(false, true, true, true, args("cancel")));
    }
}
