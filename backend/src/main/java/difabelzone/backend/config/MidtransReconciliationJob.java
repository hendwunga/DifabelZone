package difabelzone.backend.config;

import difabelzone.backend.service.MidtransService;
import difabelzone.backend.service.impl.MidtransApiClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MidtransReconciliationJob {

    private static final Logger log = LoggerFactory.getLogger(MidtransReconciliationJob.class);

    private final MidtransService midtransService;
    private final MidtransApiClient midtransApiClient;
    private final boolean enabled;

    public MidtransReconciliationJob(MidtransService midtransService,
                                     MidtransApiClient midtransApiClient,
                                     @Value("${app.midtrans.reconcile.enabled:true}") boolean enabled) {
        this.midtransService = midtransService;
        this.midtransApiClient = midtransApiClient;
        this.enabled = enabled;
    }

    @Scheduled(initialDelayString = "${app.midtrans.reconcile.initial-delay-ms:600000}",
               fixedDelayString = "${app.midtrans.reconcile.interval-ms:600000}")
    public void run() {
        if (!enabled) {
            return;
        }
        if (!midtransApiClient.isEnabled()) {
            log.debug("Midtrans not configured; skipping scheduled reconciliation");
            return;
        }
        log.info("Running Midtrans payment reconciliation...");
        midtransService.reconcilePendingPayments();
    }
}
