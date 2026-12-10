package com.mystipixel.econguard.service;

/** The arithmetic of an exchange, apart from Bukkit so it can be tested without a server. */
final class TradeMath {

    private TradeMath() {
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
