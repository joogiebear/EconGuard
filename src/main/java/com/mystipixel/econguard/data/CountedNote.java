package com.mystipixel.econguard.data;

import java.util.Locale;

/**
 * What a money row's note says about how much of its amount the checks count. A sale is paid in full but
 * only the part above the item's worth is a gain, and every server reading a shared ledger must total
 * that same part.
 */
public final class CountedNote {

    private static final String COUNTED = "counted=";

    private CountedNote() {
    }

    /** The note text, with the reporter's own note after it. */
    public static String encode(double counted, String extra) {
        String note = COUNTED + String.format(Locale.ROOT, "%.2f", Math.max(0, counted));
        return extra == null || extra.isBlank() ? note : note + ";" + extra;
    }

    /** How much of {@code amount} counts: what the note says, never more than the amount itself. */
    public static double counted(double amount, String note) {
        if (note == null || !note.startsWith(COUNTED)) {
            return amount;
        }
        int end = note.indexOf(';');
        try {
            double counted = Double.parseDouble(note.substring(COUNTED.length(), end < 0 ? note.length() : end));
            return counted >= 0 && counted <= amount ? counted : amount;
        } catch (NumberFormatException notOurs) {
            return amount;
        }
    }
}
