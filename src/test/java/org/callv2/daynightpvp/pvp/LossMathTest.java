package org.callv2.daynightpvp.pvp;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LossMathTest {

    @Test
    void highestValidNodeWins() {
        assertEquals(30, LossMath.percent(List.of("dnp.losemoney.10", "dnp.losemoney.30", "dnp.losemoney.20")));
    }

    @Test
    void junkAndOutOfRangeNodesAreIgnored() {
        assertEquals(0, LossMath.percent(List.of("dnp.losemoney.*", "dnp.losemoney.0", "dnp.losemoney.101",
                "dnp.losemoney.-5", "dnp.losemoney.", "dnp.admin", "other.losemoney.50")));
        assertEquals(100, LossMath.percent(List.of("dnp.losemoney.*", "dnp.losemoney.100")));
    }

    @Test
    void lossNodesAreRecognizedIgnoringCase() {
        assertEquals(true, LossMath.isLossNode("dnp.losemoney.10"));
        assertEquals(true, LossMath.isLossNode("DNP.LoseMoney.10"));
        assertEquals(false, LossMath.isLossNode("dnp.admin"));
        assertEquals(false, LossMath.isLossNode("dnp.lose"));
    }

    @Test
    void amountIsRoundedToCentsAndCapped() {
        assertEquals(33.0, LossMath.amount(100.0, 33, 0), 1e-9);
        assertEquals(0.33, LossMath.amount(1.0, 33, 0), 1e-9);
        assertEquals(12.35, LossMath.amount(24.7, 50, 0), 1e-9);
        assertEquals(10.0, LossMath.amount(1000.0, 50, 10.0), 1e-9);
    }

    @Test
    void nothingIsLostWithoutMoneyOrPercent() {
        assertEquals(0.0, LossMath.amount(0, 50, 0));
        assertEquals(0.0, LossMath.amount(-5, 50, 0));
        assertEquals(0.0, LossMath.amount(100, 0, 0));
    }
}
