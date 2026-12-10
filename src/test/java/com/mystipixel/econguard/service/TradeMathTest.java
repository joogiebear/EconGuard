package com.mystipixel.econguard.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TradeMathTest {

    private static final ItemWorth NOTHING = ItemWorth.NOTHING;

    private static ItemWorth worth(double value) {
        return new ItemWorth(value, 0);
    }

    @Test
    void itemsForNothingCountInFull() {
        assertEquals(1_000_000, TradeMath.itemGain(0, 0, NOTHING, worth(1_000_000)));
        assertEquals(0, TradeMath.itemGain(0, 0, worth(1_000_000), NOTHING), "the giver gained nothing");
    }

    @Test
    void itemsPaidForInCoinsCountForNothing() {
        assertEquals(0, TradeMath.itemGain(1_000_000, 0, NOTHING, worth(1_000_000)));
        assertEquals(0, TradeMath.itemGain(0, 1_000_000, worth(1_000_000), NOTHING));
    }

    @Test
    void aFairSwapCountsForNothingOnEitherSide() {
        assertEquals(0, TradeMath.itemGain(0, 0, worth(500), worth(500)));
    }

    @Test
    void anUnderpaidItemCountsForTheDifference() {
        assertEquals(1_000_000, TradeMath.itemGain(1_000_000, 0, NOTHING, worth(2_000_000)));
        assertEquals(300, TradeMath.itemGain(0, 0, worth(700), worth(1_000)));
    }

    @Test
    void coinsReceivedAreNotCountedAgainAsItemValue() {
        // items and coins for nothing: the coins are a money row, only the items are counted here
        assertEquals(1_000_000, TradeMath.itemGain(0, 1_000_000, NOTHING, worth(1_000_000)));
        // sold items below their worth: the seller's coins are money, there is no item gain
        assertEquals(0, TradeMath.itemGain(0, 1_000_000, worth(2_000_000), NOTHING));
    }

    @Test
    void aPlayerWhoGaveUnpricedItemsMayHavePaidInFull() {
        assertEquals(0, TradeMath.itemGain(0, 0, new ItemWorth(0, 1), worth(1_000_000)));
        // unpriced items received add nothing, but do not hide a priced gain
        assertEquals(500, TradeMath.itemGain(0, 0, NOTHING, new ItemWorth(500, 3)));
    }
}
