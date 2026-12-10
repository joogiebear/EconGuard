package com.mystipixel.econguard.service;

import com.mystipixel.econguard.api.ItemTransfer;
import com.mystipixel.econguard.api.MoneyEvent;
import com.mystipixel.econguard.api.Trade;
import com.mystipixel.econguard.data.ItemNote;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Stacks need a running server (Material loads the registry), so these describe the items in words.
class ItemTransferRowsTest {

    private final UUID giver = UUID.randomUUID();
    private final UUID taker = UUID.randomUUID();

    @Test
    void itemsGoingOneWayAreARowForEachPlayer() {
        List<MoneyEvent> rows = EconGuardService.itemRows(giver, "giver", taker, "taker", "trade",
                "3x DIAMOND", null, "trade 7", 0);
        assertEquals(2, rows.size());
        MoneyEvent gave = rows.get(0);
        MoneyEvent got = rows.get(1);
        assertEquals(giver, gave.player());
        assertFalse(gave.incoming());
        assertEquals(taker, gave.counterparty());
        assertEquals(taker, got.player());
        assertTrue(got.incoming());
        assertEquals("giver", got.counterpartyName());
        for (MoneyEvent row : rows) {
            assertEquals(0.0, row.amount());
            assertEquals("trade", row.source());
            assertEquals("items", row.action());
            assertEquals("3x DIAMOND", row.item());
            assertEquals("trade 7", row.note());
        }
    }

    @Test
    void theCountedGainIsOnTheReceiversRowAndTheWorthInBothNotes() {
        List<MoneyEvent> rows = EconGuardService.itemRows(giver, "giver", taker, "taker", "trade",
                "1x ELYTRA", new ItemWorth(900, 2), "trade 7", 400);
        assertEquals(0.0, rows.get(0).amount(), "nothing is counted for the giver");
        assertEquals(400.0, rows.get(1).amount());
        for (MoneyEvent row : rows) {
            ItemNote worth = ItemNote.parse(row.note());
            assertEquals(900.0, worth.value());
            assertEquals(2, worth.unvalued());
            assertTrue(row.note().endsWith(";trade 7"), row.note());
        }
    }

    @Test
    void aNoteThatIsNotAWorthIsLeftAlone() {
        assertNull(ItemNote.parse(null));
        assertNull(ItemNote.parse("gave=1;got=2"));
        assertNull(ItemNote.parse("value=abc;unvalued=1"));
        assertNull(ItemNote.parse("value=5"));
        assertEquals(new ItemNote(1234567.5, 0), ItemNote.parse(new ItemNote(1234567.5, 0).encode(null)));
    }

    @Test
    void aTradesCoinsAreOneNetRowPerPlayer() {
        Trade trade = Trade.between(giver, "giver", taker, "taker", "trade").coins(100, 350);
        List<MoneyEvent> rows = EconGuardService.coinRows(trade);
        assertEquals(2, rows.size());
        assertEquals(giver, rows.get(0).player());
        assertTrue(rows.get(0).incoming(), "the first player paid 100 and got 350");
        assertEquals(250.0, rows.get(0).amount());
        assertEquals(taker, rows.get(1).player());
        assertFalse(rows.get(1).incoming());
        assertEquals(250.0, rows.get(1).amount());
        assertEquals("trade", rows.get(0).action());

        assertTrue(EconGuardService.coinRows(trade.coins(40, 40)).isEmpty(), "equal coins cancel out");
        assertTrue(EconGuardService.coinRows(trade.coins(0, 0)).isEmpty());
    }

    @Test
    void aTradeNeedsTwoPlayersAndRealAmounts() {
        assertTrue(Trade.between(giver, "giver", taker, "taker", "trade").valid());
        assertFalse(Trade.between(giver, "giver", giver, "giver", "trade").valid());
        assertFalse(Trade.between(giver, "giver", null, null, "trade").valid());
        assertFalse(Trade.between(giver, "giver", taker, "taker", "trade").coins(Double.NaN, 0).valid());
        assertFalse(Trade.between(giver, "giver", taker, "taker", "trade").coins(-1, 0).valid());
        assertEquals("other", Trade.between(giver, "giver", taker, "taker", " ").source());
    }

    @Test
    void amountsOfOneItemAreListedInTheOrderGiven() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.merge("DIAMOND", 64, Integer::sum);
        counts.merge("ELYTRA", 1, Integer::sum);
        counts.merge("DIAMOND", 6, Integer::sum);
        assertEquals("70x DIAMOND, 1x ELYTRA", ItemTransfer.summary(counts));
    }

    @Test
    void aTransferNeedsItemsAndASecondPlayer() {
        assertFalse(transfer(null).valid());
        assertFalse(transfer(" ").valid());
        assertTrue(transfer("1x DIAMOND").valid());
        assertFalse(ItemTransfer.of(giver, "giver", giver, "giver", "trade", null).description("1x DIAMOND").valid());
        assertFalse(ItemTransfer.of(giver, "giver", null, null, "trade", null).description("1x DIAMOND").valid());
        assertEquals("other", ItemTransfer.of(giver, "giver", taker, "taker", null, null).source());
    }

    @Test
    void itemValueKeysIgnoreCaseAndTheMinecraftPrefix() {
        assertEquals("nether_star", ItemPrices.normal("NETHER_STAR"));
        assertEquals("nether_star", ItemPrices.normal("minecraft:nether_star"));
        assertEquals("ecoitems:brazen_sword", ItemPrices.normal(" EcoItems:Brazen_Sword "));
    }

    private ItemTransfer transfer(String description) {
        return ItemTransfer.of(giver, "giver", taker, "taker", "trade", null).description(description);
    }
}
