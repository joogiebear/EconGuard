package com.mystipixel.econguard.service;

/** The arithmetic of an exchange, apart from Bukkit so it can be tested without a server. */
final class TradeMath {

    private TradeMath() {
    }

    /**
     * How much of the coins a player netted in a trade is a gain, for the checks: the coins less what the
     * items they handed over were worth. Selling a 1M item for 1M is no gain; selling a 1 coin item for a
     * billion is nearly all gain. Items nobody can price count for nothing, so they never excuse a payment.
     *
     * @param netCoins the coins this player came out with
     * @param gave     this player's items
     * @param got      the items this player received
     */
    static double coinGain(double netCoins, ItemWorth gave, ItemWorth got) {
        // items taken in return already offset what was given, and count on their own through itemGain
        double sold = Math.max(0, gave.value() - got.value());
        if (!Double.isFinite(sold)) {
            return netCoins > 0 ? netCoins : 0; // a nonsense price excuses nothing
        }
        double gain = netCoins - sold;
        return gain > 0 && Double.isFinite(gain) ? gain : 0;
    }

    /**
     * How much a buyer gained by paying less than the items were worth. Unpriced items add nothing, so
     * this is never more than the priced part shows.
     */
    static double bargain(double paid, ItemWorth got) {
        double gain = got.value() - paid;
        return gain > 0 && Double.isFinite(gain) ? gain : 0;
    }

    /**
     * How much item value a player gained in a trade, for the checks. It is what their items were worth
     * more than the ones they gave, capped by how far ahead they came out overall, so items paid for in
     * coins count for nothing. Coins a player nets are already a money row and are not counted again.
     *
     * <p>A player who handed over items nobody can price may have paid in full with them, so nothing is
     * counted for that player.
     *
     * @param paid     coins this player handed over
     * @param received coins this player got
     * @param gave     this player's items
     * @param got      the items this player received
     */
    static double itemGain(double paid, double received, ItemWorth gave, ItemWorth got) {
        if (gave.unvalued() > 0) {
            return 0;
        }
        double items = got.value() - gave.value();
        double overall = (received + got.value()) - (paid + gave.value());
        double gain = Math.min(items, overall);
        return gain > 0 && Double.isFinite(gain) ? gain : 0;
    }
}
