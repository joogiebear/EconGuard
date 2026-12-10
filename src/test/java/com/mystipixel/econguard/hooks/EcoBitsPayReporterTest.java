package com.mystipixel.econguard.hooks;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EcoBitsPayReporterTest {

    @Test
    void readsEveryFormOfThePayCommand() {
        assertEquals(List.of("sbcoins", "pay", "alex", "5"), EcoBitsPayReporter.words("/SBCoins Pay  Alex 5"));
        assertEquals(List.of("pay", "alex", "5"), EcoBitsPayReporter.words("/ecobits:pay Alex 5"));
        assertTrue(EcoBitsPayReporter.isPay(EcoBitsPayReporter.words("/pay Alex 5")));
        assertTrue(EcoBitsPayReporter.isPay(EcoBitsPayReporter.words("/sbcoins pay Alex 5")));
        assertTrue(EcoBitsPayReporter.isPay(EcoBitsPayReporter.words("/ecobits pay Alex sbcoins 5")));
        assertFalse(EcoBitsPayReporter.isPay(EcoBitsPayReporter.words("/sbcoins give Alex 5")));
        assertFalse(EcoBitsPayReporter.isPay(EcoBitsPayReporter.words("/pay")));
        assertFalse(EcoBitsPayReporter.isPay(EcoBitsPayReporter.words("")));
        assertEquals("ecobits:pay", EcoBitsPayReporter.label("/EcoBits:pay Alex 5"));
        assertEquals("pay", EcoBitsPayReporter.label("/pay"));
    }

    @Test
    void aGainOnlyCountsWhenTheCommandNamesItsReceiverAndAmount() {
        List<String> words = EcoBitsPayReporter.words("/ecobits pay Alex sbcoins 80000");
        assertTrue(EcoBitsPayReporter.names(words, "alex", new BigDecimal("80000.00")));
        assertFalse(EcoBitsPayReporter.names(words, "Steve", new BigDecimal("80000")));
        assertFalse(EcoBitsPayReporter.names(words, "Alex", new BigDecimal("79999")));
        assertFalse(EcoBitsPayReporter.names(words, null, new BigDecimal("80000")));
        // a player called "pay" paying 5: the name is not taken for the subcommand's amount
        assertTrue(EcoBitsPayReporter.names(EcoBitsPayReporter.words("/pay pay 5"), "pay", new BigDecimal("5")));
    }
}
