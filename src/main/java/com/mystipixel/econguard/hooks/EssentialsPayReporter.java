package com.mystipixel.econguard.hooks;

import com.mystipixel.econguard.api.EconGuardAPI;
import com.mystipixel.econguard.api.MoneyEvent;
import com.mystipixel.econguard.api.Sources;
import net.ess3.api.IUser;
import net.essentialsx.api.v2.events.TransactionEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Reports EssentialsX {@code /pay} to the ledger: Essentials moves the money itself and tells nobody.
 * Only loaded when Essentials is installed.
 */
public final class EssentialsPayReporter implements Listener {

    private final EconGuardAPI ledger;
    private final BooleanSupplier enabled;

    public EssentialsPayReporter(EconGuardAPI ledger, BooleanSupplier enabled) {
        this.ledger = ledger;
        this.enabled = enabled;
    }

    // Essentials fires this once the money has moved, on whichever thread ran the payment.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onTransaction(TransactionEvent event) {
        if (!enabled.getAsBoolean()) {
            return;
        }
        // a console or /eco payment has no paying account
        Player payer = event.getRequester() == null ? null : event.getRequester().getPlayer();
        IUser target = event.getTarget();
        BigDecimal amount = event.getAmount();
        if (payer == null || target == null || amount == null) {
            return;
        }
        for (MoneyEvent row : transfer(payer.getUniqueId(), payer.getName(), target.getUUID(), target.getName(),
                amount.doubleValue())) {
            ledger.record(row);
        }
    }

    /** The two ledger rows of one payment: money leaving the payer, then reaching the receiver. */
    static List<MoneyEvent> transfer(UUID payer, String payerName, UUID receiver, String receiverName, double amount) {
        if (payer == null || receiver == null || payer.equals(receiver) || !(amount > 0) || Double.isInfinite(amount)) {
            return List.of();
        }
        return List.of(
                MoneyEvent.builder(payer, payerName).source(Sources.PAY).action("pay").amount(amount)
                        .incoming(false).counterparty(receiver, receiverName).build(),
                MoneyEvent.builder(receiver, receiverName).source(Sources.PAY).action("pay").amount(amount)
                        .incoming(true).counterparty(payer, payerName).build());
    }
}
