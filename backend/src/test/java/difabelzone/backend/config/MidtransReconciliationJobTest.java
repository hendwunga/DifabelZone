package difabelzone.backend.config;

import difabelzone.backend.service.MidtransService;
import difabelzone.backend.service.impl.MidtransApiClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MidtransReconciliationJobTest {

    @Mock
    private MidtransService midtransService;
    @Mock
    private MidtransApiClient midtransApiClient;

    @Test
    void run_disabled_doesNothing() {
        MidtransReconciliationJob job = new MidtransReconciliationJob(midtransService, midtransApiClient, false);

        job.run();

        verify(midtransService, never()).reconcilePendingPayments();
    }

    @Test
    void run_midtransNotConfigured_skips() {
        MidtransReconciliationJob job = new MidtransReconciliationJob(midtransService, midtransApiClient, true);
        when(midtransApiClient.isEnabled()).thenReturn(false);

        job.run();

        verify(midtransService, never()).reconcilePendingPayments();
    }

    @Test
    void run_triggersReconciliation() {
        MidtransReconciliationJob job = new MidtransReconciliationJob(midtransService, midtransApiClient, true);
        when(midtransApiClient.isEnabled()).thenReturn(true);

        job.run();

        verify(midtransService, times(1)).reconcilePendingPayments();
    }
}
