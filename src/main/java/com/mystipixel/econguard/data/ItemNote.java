package com.mystipixel.econguard.data;

import java.util.Locale;

/**
 * What an item row's note says about the items' worth when the row was written: the total of the priced
 * stacks and how many stacks had no price. A price is a snapshot, so it is kept with the row.
 */
public record ItemNote(double value, int unvalued) {

    private static final String VALUE = "value=";
    private static final String UNVALUED = "unvalued=";

    /** The note text, with the reporter's own note after it. */
    public String encode(String extra) {
        String note = VALUE + String.format(Locale.ROOT, "%.2f", value) + ";" + UNVALUED + unvalued;
        return extra == null || extra.isBlank() ? note : note + ";" + extra;
    }

    /** The worth written in a note, or null for a row from before items were valued. */
    public static ItemNote parse(String note) {
        if (note == null || !note.startsWith(VALUE)) {
            return null;
        }
        String[] parts = note.split(";", 3);
        if (parts.length < 2 || !parts[1].startsWith(UNVALUED)) {
            return null;
        }
        try {
            double value = Double.parseDouble(parts[0].substring(VALUE.length()));
            int unvalued = Integer.parseInt(parts[1].substring(UNVALUED.length()));
            return Double.isFinite(value) && value >= 0 && unvalued >= 0 ? new ItemNote(value, unvalued) : null;
        } catch (NumberFormatException notOurs) {
            return null;
        }
    }
}
