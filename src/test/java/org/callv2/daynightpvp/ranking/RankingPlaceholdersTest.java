package org.callv2.daynightpvp.ranking;

import org.callv2.daynightpvp.ranking.RankingPlaceholders.Kind;
import org.callv2.daynightpvp.ranking.RankingPlaceholders.Request;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RankingPlaceholdersTest {

    @Test
    void theGlobalFormats() {
        assertEquals(Optional.of(new Request(Kind.TOP_NAME, Period.WEEK,1, null)), RankingPlaceholders.parse("top_week_1_name"));
        assertEquals(Optional.of(new Request(Kind.TOP_KILLS, Period.ALL,10, null)), RankingPlaceholders.parse("top_all_10_kills"));
        assertEquals(Optional.of(new Request(Kind.STATS_KILLS, Period.ALL,0, null)), RankingPlaceholders.parse("stats_kills"));
        assertEquals(Optional.of(new Request(Kind.STATS_DEATHS, Period.ALL,0, null)), RankingPlaceholders.parse("stats_deaths"));
        assertEquals(Optional.of(new Request(Kind.STATS_KILLS, Period.WEEK,0, null)), RankingPlaceholders.parse("stats_kills_week"));
    }

    @Test
    void theWorldGoesAtTheEnd() {
        assertEquals(Optional.of(new Request(Kind.TOP_NAME, Period.WEEK,1, "world_nether")),
                RankingPlaceholders.parse("top_week_1_name_world:world_nether"));
        assertEquals(Optional.of(new Request(Kind.STATS_KILLS, Period.ALL,0, "w")), RankingPlaceholders.parse("stats_kills_world:w"));
        assertEquals(Optional.of(new Request(Kind.STATS_DEATHS, Period.ALL,0, "w")), RankingPlaceholders.parse("stats_deaths_world:w"));
        assertEquals(Optional.of(new Request(Kind.STATS_KILLS, Period.WEEK,0, "w")), RankingPlaceholders.parse("stats_kills_week_world:w"));
    }

    @Test
    void aWorldNameMayHoldUnderscoresAndColons() {
        assertEquals("my_world:x", RankingPlaceholders.parse("stats_kills_world:my_world:x").orElseThrow().worldOrNull());
        assertEquals("world_world", RankingPlaceholders.parse("top_all_3_kills_world:world_world").orElseThrow().worldOrNull());
    }

    @Test
    void positionsOutsideOneToTenAreNotRankingPlaceholders() {
        assertEquals(Optional.empty(), RankingPlaceholders.parse("top_week_0_name"));
        assertEquals(Optional.empty(), RankingPlaceholders.parse("top_week_11_name"));
        assertEquals(Optional.empty(), RankingPlaceholders.parse("top_week_x_name"));
    }

    @Test
    void unknownPeriodsAndOtherPlaceholdersAreLeftAlone() {
        assertEquals(Optional.empty(), RankingPlaceholders.parse("top_month_1_name"));
        assertEquals(Optional.empty(), RankingPlaceholders.parse("pvp_status_current_world"));
        assertEquals(Optional.empty(), RankingPlaceholders.parse("pvp_status_world:world"));
        assertEquals(Optional.empty(), RankingPlaceholders.parse("stats_kills_world:"));
        assertEquals(Optional.empty(), RankingPlaceholders.parse(""));
    }
}
