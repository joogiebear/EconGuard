package com.mystipixel.econguard.hooks;

import com.mystipixel.econguard.api.MoneyEvent;
import com.mystipixel.econguard.api.Sources;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EssentialsPayReporterTest {
    private final UUID payer = UUID.randomUUID();
    private final UUID receiver = UUID.randomUUID();

    @Test
    void aPaymentIsOneRowForEachSide() {
        List<MoneyEvent> rows = EssentialsPayReporter.transfer(payer, "Seller", receiver, "Buyer", 80_000);
        assertEquals(2, rows.size());
        MoneyEvent out = rows.get(0);
        assertEquals(payer, out.player());
        assertFalse(out.incoming());
        assertEquals(receiver, out.counterparty());
        assertEquals("Buyer", out.counterpartyName());
        MoneyEvent in = rows.get(1);
        assertEquals(receiver, in.player());
        assertTrue(in.incoming());
        assertEquals(payer, in.counterparty());
        for (MoneyEvent row : rows) {
            assertEquals(Sources.PAY, row.source());
            assertEquals(80_000, row.amount(), 1e-9);
        }
    }

    @Test
    void nothingIsRecordedWithoutTwoAccountsAndARealAmount() {
        assertTrue(EssentialsPayReporter.transfer(payer, "Seller", payer, "Seller", 10).isEmpty());
        assertTrue(EssentialsPayReporter.transfer(payer, "Seller", null, "Buyer", 10).isEmpty());
        assertTrue(EssentialsPayReporter.transfer(payer, "Seller", receiver, "Buyer", 0).isEmpty());
        assertTrue(EssentialsPayReporter.transfer(payer, "Seller", receiver, "Buyer", Double.NaN).isEmpty());
        assertTrue(EssentialsPayReporter.transfer(payer, "Seller", receiver, "Buyer", Double.POSITIVE_INFINITY).isEmpty());
    }
}
