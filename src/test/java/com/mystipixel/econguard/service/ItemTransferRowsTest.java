package com.mystipixel.econguard.service;

import com.mystipixel.econguard.api.ItemTransfer;
import com.mystipixel.econguard.api.MoneyEvent;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Stacks need a running server (Material loads the registry), so these describe the items in words.
class ItemTransferRowsTest {

    private final UUID giver = UUID.randomUUID();
    private final UUID taker = UUID.randomUUID();

    @Test
    void oneTransferIsARowForEachPlayerWithNoMoneyAmount() {
        List<MoneyEvent> rows = EconGuardService.itemRows(transfer("3x DIAMOND").note("trade 7"));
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
    void amountsOfOneItemAreListedInTheOrderGiven() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.merge("DIAMOND", 64, Integer::sum);
        counts.merge("ELYTRA", 1, Integer::sum);
        counts.merge("DIAMOND", 6, Integer::sum);
        assertEquals("70x DIAMOND, 1x ELYTRA", ItemTransfer.summary(counts));
    }

    @Test
    void nothingIsRecordedWithoutItemsOrASecondPlayer() {
        assertTrue(EconGuardService.itemRows(transfer(null)).isEmpty());
        assertTrue(EconGuardService.itemRows(transfer(" ")).isEmpty());
        assertTrue(EconGuardService.itemRows(
                ItemTransfer.of(giver, "giver", giver, "giver", "trade", null).description("1x DIAMOND")).isEmpty());
        assertTrue(EconGuardService.itemRows(
                ItemTransfer.of(giver, "giver", null, null, "trade", null).description("1x DIAMOND")).isEmpty());
    }

    @Test
    void aMissingSourceIsFiledUnderOther() {
        ItemTransfer transfer = ItemTransfer.of(giver, "giver", taker, "taker", null, null).description("1x DIAMOND");
        assertEquals("other", EconGuardService.itemRows(transfer).get(0).source());
    }

    private ItemTransfer transfer(String description) {
        return ItemTransfer.of(giver, "giver", taker, "taker", "trade", null).description(description);
    }
}
