package com.mystipixel.econguard.service;

import com.mystipixel.econguard.api.EconGuardAPI;
import com.mystipixel.econguard.api.Flag;
import com.mystipixel.econguard.api.ItemTransfer;
import com.mystipixel.econguard.api.MoneyEvent;
import com.mystipixel.econguard.data.Ledger;
import org.bukkit.Bukkit;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.UUID;

public final class EconGuardService implements EconGuardAPI {
    static final String ITEM_ACTION = "items";

    private final JavaPlugin plugin;
    private final Ledger ledger;
    private final AbuseMonitor monitor;

    public EconGuardService(JavaPlugin plugin, Ledger ledger, AbuseMonitor monitor) {
        this.plugin = plugin;
        this.ledger = ledger;
        this.monitor = monitor;
    }

    @Override
    public void record(MoneyEvent event) {
        if (event == null || event.player() == null) {
            return;
        }
        // Auditing must never throw back into a caller's committed money transaction.
        try {
            // the ledger queue is thread-safe, so the row is kept even if the bounce below cannot run
            // (an async caller during shutdown)
            ledger.record(event);
        } catch (Throwable throwable) {
            plugin.getLogger().warning("EconGuard could not record a money event for "
                    + event.player() + ": " + throwable.getMessage());
            return;
        }
        // analysis reads Bukkit player state, so it is main-thread only
        if (!Bukkit.isPrimaryThread()) {
            try {
                Bukkit.getScheduler().runTask(plugin, () -> analyze(event));
            } catch (IllegalPluginAccessException | IllegalStateException disabled) {
                // shutting down: the row is saved, only the analysis is skipped
            }
            return;
        }
        analyze(event);
    }

    @Override
    public void record(ItemTransfer transfer) {
        if (transfer == null) {
            return;
        }
        // Same promise as money: reporting never throws back into the caller's finished trade.
        try {
            for (MoneyEvent row : itemRows(transfer)) {
                ledger.record(row, Ledger.ITEMS);
            }
        } catch (Throwable throwable) {
            plugin.getLogger().warning("EconGuard could not record an item transfer from "
                    + transfer.from() + ": " + throwable.getMessage());
        }
    }

    /**
     * The two ledger rows of one item transfer: the items leaving the giver, then reaching the receiver.
     * The amount is the items' value, which nothing estimates yet, so it is 0.
     */
    static List<MoneyEvent> itemRows(ItemTransfer transfer) {
        if (!transfer.valid()) {
            return List.of();
        }
        String items = transfer.describe();
        MoneyEvent.Builder gave = MoneyEvent.builder(transfer.from(), transfer.fromName())
                .source(transfer.source()).action(ITEM_ACTION).amount(0).incoming(false)
                .counterparty(transfer.to(), transfer.toName()).item(items);
        MoneyEvent.Builder got = MoneyEvent.builder(transfer.to(), transfer.toName())
                .source(transfer.source()).action(ITEM_ACTION).amount(0).incoming(true)
                .counterparty(transfer.from(), transfer.fromName()).item(items);
        if (transfer.note() != null) {
            gave.note(transfer.note());
            got.note(transfer.note());
        }
        return List.of(gave.build(), got.build());
    }

    private void analyze(MoneyEvent event) {
        try {
            monitor.analyze(event);
        } catch (Throwable throwable) {
            plugin.getLogger().warning("EconGuard failed to analyse a money event for "
                    + event.player() + ": " + throwable.getMessage());
        }
    }

    @Override
    public List<Flag> getFlags() {
        return ledger.getFlags();
    }

    @Override
    public boolean clearFlag(UUID player) {
        return ledger.clearFlag(player);
    }

    @Override
    public void clearFlags() {
        ledger.clearFlags();
    }

    @Override
    public List<MoneyEvent> getHistory(UUID player, int limit) {
        return ledger.recent(player, limit);
    }

    @Override
    public boolean isFlagged(UUID player) {
        return player != null && ledger.isFlaggedFast(player);
    }

    @Override
    public boolean allowTrade(UUID player) {
        if (!plugin.getConfig().getBoolean("enforcement.block-flagged-trades", false)) {
            return true;
        }
        return !isFlagged(player);
    }

    /** {@link #getHistory} with the time of each row. */
    public List<Ledger.Row> historyRows(UUID player, int limit) {
        return ledger.recentRows(player, limit);
    }

    /** Recent ledger rows between two specific players, either direction, newest first, with times. */
    public List<Ledger.Row> pairRecentRows(UUID a, UUID b, int limit) {
        return ledger.pairRecentRows(a, b, limit);
    }

    /** Recent ledger rows between two specific players, either direction, newest first. */
    public List<MoneyEvent> pairRecent(UUID a, UUID b, int limit) {
        return ledger.pairRecent(a, b, limit);
    }

    /** Totals received by each side of a pair from the other: {@code player -> {count, sum}}. */
    public java.util.Map<UUID, double[]> pairTotals(UUID a, UUID b) {
        return ledger.pairTotals(a, b);
    }

    public AbuseMonitor monitor() {
        return monitor;
    }

    public long ledgerCount() {
        return ledger.countLedger();
    }
}
