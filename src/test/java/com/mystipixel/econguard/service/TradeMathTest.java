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

    @Test
    void sellingAnItemForWhatItIsWorthIsNoCoinGain() {
        assertEquals(0, TradeMath.coinGain(1_000_000, worth(1_000_000), NOTHING));
        assertEquals(0, TradeMath.coinGain(900_000, worth(1_000_000), NOTHING), "sold below its worth");
    }

    @Test
    void sellingACheapItemForAFortuneIsNearlyAllGain() {
        assertEquals(999_999_999, TradeMath.coinGain(1_000_000_000, worth(1), NOTHING));
        assertEquals(1_000_000, TradeMath.coinGain(2_000_000, worth(1_000_000), NOTHING));
    }

    @Test
    void coinsForNothingAreAllGain() {
        assertEquals(500, TradeMath.coinGain(500, NOTHING, NOTHING));
    }

    @Test
    void unpricedItemsNeverExcuseAPayment() {
        assertEquals(1_000_000, TradeMath.coinGain(1_000_000, new ItemWorth(0, 5), NOTHING));
    }

    @Test
    void aNonsensePriceExcusesNothing() {
        assertEquals(1_000_000, TradeMath.coinGain(1_000_000, worth(Double.POSITIVE_INFINITY), NOTHING));
    }

    @Test
    void coinAndItemGainsAddUpToHowFarAheadThePlayerCameOut() {
        // gave a 0.5M item, got 1M coins and a 1M item: 1.5M ahead
        ItemWorth gave = worth(500_000);
        ItemWorth got = worth(1_000_000);
        double total = TradeMath.coinGain(1_000_000, gave, got) + TradeMath.itemGain(0, 1_000_000, gave, got);
        assertEquals(1_500_000, total);
        // gave a 2M item, got 1M coins and a 0.5M item: behind, so nothing
        assertEquals(0, TradeMath.coinGain(1_000_000, worth(2_000_000), worth(500_000))
                + TradeMath.itemGain(0, 1_000_000, worth(2_000_000), worth(500_000)));
    }

    @Test
    void aBuyerGainsWhatTheyPaidBelowTheWorth() {
        assertEquals(999_000, TradeMath.bargain(1_000, worth(1_000_000)));
        assertEquals(0, TradeMath.bargain(1_000_000, worth(1_000_000)), "a fair price");
        assertEquals(0, TradeMath.bargain(2_000_000, worth(1_000_000)), "overpaying is the seller's gain");
        assertEquals(0, TradeMath.bargain(10, new ItemWorth(0, 1)), "nobody knows what it is worth");
    }
}
