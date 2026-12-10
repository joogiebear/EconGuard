package com.mystipixel.econguard.service;

/**
 * What a pile of items is worth as far as anyone can tell: the total of the stacks that have a price,
 * and how many stacks have none.
 */
public record ItemWorth(double value, int unvalued) {
    public static final ItemWorth NOTHING = new ItemWorth(0, 0);
}
