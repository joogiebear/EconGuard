package com.mystipixel.econguard.service;

import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Puts a price on items that changed hands. */
public interface ItemValuer {

    /** What one of this item is worth, or {@link Double#NaN} when nobody can say. */
    double unitValue(ItemStack stack);

    /** The worth of a pile of stacks: priced stacks added up, the rest counted. */
    default ItemWorth worth(List<ItemStack> stacks) {
        double value = 0;
        int unvalued = 0;
        for (ItemStack stack : stacks) {
            double unit;
            try {
                unit = unitValue(stack);
            } catch (RuntimeException | LinkageError failed) {
                unit = Double.NaN;
            }
            if (Double.isFinite(unit) && unit >= 0) {
                value += unit * stack.getAmount();
            } else {
                unvalued++;
            }
        }
        return new ItemWorth(value, unvalued);
    }
}
