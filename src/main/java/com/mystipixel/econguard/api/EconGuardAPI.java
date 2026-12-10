package com.mystipixel.econguard.api;

import java.util.List;
import java.util.UUID;

/**
 * Public service other plugins use to report money movements and review anti-abuse flags.
 *
 * Obtain it via {@link EconGuard#get()}. All methods are safe to call from the main server thread.
 */
public interface EconGuardAPI {
    /** Record a money movement: persists it to the unified ledger and runs anti-abuse analysis. */
    void record(MoneyEvent event);

    /**
     * Record items changing hands between two players. Kept in the ledger beside money rows and shown in
     * {@code /econguard history} and {@code /econguard pair}; it is shown with its estimated
     * value but, being one direction only, is never counted by the checks: report a {@link Trade} for that. Does nothing when the transfer is not {@link ItemTransfer#valid() valid}.
     */
    default void record(ItemTransfer transfer) {
    }

    /**
     * Record a finished exchange between two players: the net coins as money rows, each side's items as
     * item rows with their estimated value, and the side that came out ahead checked like an incoming
     * payment of that size. Call it from the main thread, where prices can be read. Does nothing when the
     * trade is not {@link Trade#valid() valid}.
     */
    default void record(Trade trade) {
    }

    /** Current anti-abuse flags awaiting review. */
    List<Flag> getFlags();

    /** Remove the flag(s) for a player. Returns true if anything was cleared. */
    boolean clearFlag(UUID player);

    /** Clear all flags. */
    void clearFlags();

    /** Recent money movements for a player, newest first. Item transfers are not included. */
    List<MoneyEvent> getHistory(UUID player, int limit);

    /** Whether this player currently carries an anti-abuse flag. O(1); safe on the main thread. */
    boolean isFlagged(UUID player);

    /**
     * The pre-trade policy check: false means this player's trades should be refused right now.
     * Returns false only when the player is flagged AND {@code enforcement.block-flagged-trades} is
     * on. With enforcement off (the default) flags stay alert-only and this always permits.
     */
    boolean allowTrade(UUID player);
}
