package acceptance;

import edu.cse454.pharma.Scenarios.*;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ImplementedInventoryTest {
    private static final String ACTOR = "CLERK-04";
    private static final String SKU = "SKU-042";
    private static final String BATCH = "B-210";
    private static final String MOVEMENT = "MV-712";
    private final Access access = mock(Access.class);
    private final Catalogue catalogue = mock(Catalogue.class);
    private final InventoryStore store = mock(InventoryStore.class);
    private final InventoryService service = new InventoryService(access, catalogue, store);

    private void allowStockMovement() {
        when(access.authorize(ACTOR, "record-movement")).thenReturn(true);
    }

    private void seedBatchWithTenUnits() {
        when(catalogue.skuExists(SKU)).thenReturn(true);
        when(store.getBatchSnapshot(BATCH)).thenReturn(Optional.of(new Snapshot(SKU, BATCH, 10, 7)));
    }

    @Test void RTC05_rejectsNonpositiveDamageQuantity() {
        allowStockMovement();

        assertThrows(IllegalArgumentException.class, () -> service.recordDamage(ACTOR, MOVEMENT, SKU, BATCH, 0));
        assertThrows(IllegalArgumentException.class, () -> service.recordDamage(ACTOR, MOVEMENT, SKU, BATCH, -1));
        verifyNoInteractions(catalogue, store);
    }

    @Test void RTC06_rejectsDamageForUnknownSku() {
        allowStockMovement();
        when(catalogue.skuExists(SKU)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> service.recordDamage(ACTOR, MOVEMENT, SKU, BATCH, 4));
        verifyNoInteractions(store);
    }

    @Test void RTC07_rejectsDamageForUnknownBatch() {
        allowStockMovement();
        when(catalogue.skuExists(SKU)).thenReturn(true);
        when(store.getBatchSnapshot(BATCH)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> service.recordDamage(ACTOR, MOVEMENT, SKU, BATCH, 4));
        verify(store, never()).postMovementOnce(any(), anyInt());
    }

    @Test void RTC08_rejectsBatchBelongingToDifferentSku() {
        allowStockMovement();
        when(catalogue.skuExists(SKU)).thenReturn(true);
        when(store.getBatchSnapshot(BATCH)).thenReturn(Optional.of(new Snapshot("SKU-117", BATCH, 10, 7)));

        assertThrows(IllegalArgumentException.class, () -> service.recordDamage(ACTOR, MOVEMENT, SKU, BATCH, 4));
        verify(store, never()).postMovementOnce(any(), anyInt());
    }

    @Test void RTC09_rejectsDamageExceedingAvailableBatchStock() {
        allowStockMovement();
        seedBatchWithTenUnits();

        assertThrows(IllegalArgumentException.class, () -> service.recordDamage(ACTOR, MOVEMENT, SKU, BATCH, 11));
        verify(store, never()).postMovementOnce(any(), anyInt());
    }

    @Test void RTC10_postsDamageAndReturnsUpdatedBatch() {
        allowStockMovement();
        seedBatchWithTenUnits();
        Movement expectedMovement = new Movement(MOVEMENT, SKU, BATCH, -4, Reason.DAMAGE);
        Snapshot posted = new Snapshot(SKU, BATCH, 6, 8);
        when(store.postMovementOnce(expectedMovement, 7)).thenReturn(posted);

        assertEquals(posted, service.recordDamage(ACTOR, MOVEMENT, SKU, BATCH, 4));
        verify(store).postMovementOnce(expectedMovement, 7);
    }
}
