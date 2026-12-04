package acceptance;

import java.util.Optional;
import edu.cse454.pharma.Scenarios.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InventoryCasesTest {
    private static final String SKU = "SKU-042", BATCH = "B-210";

    public interface OpeningCounts {
        void seedRecordedQuantity(String sku, int quantity);
        void enterPhysicalCount(String sku, int quantity);
        int savedPhysicalCount(String sku);
        Optional<Integer> flaggedShortage(String sku);
    }

    public interface Movements {
        void seedBatch(String sku, String batch, int balance);
        boolean submit(String id, String sku, String batch, int delta, String reason);
        Optional<String> storedReason(String id);
        int movementCount();
    }

    private OpeningCounts counts() {
        return TestBinding.require(OpeningCounts.class, "No opening-count/reconciliation operation in the inventory module.");
    }

    private Movements movements() {
        return TestBinding.require(Movements.class, "Inventory exposes recordDamage only; a movement entry point accepting a reason is required.");
    }

    @Test void TC05_savePhysicalOpeningCount() {
        OpeningCounts app = counts();
        app.seedRecordedQuantity(SKU, 25);
        app.enterPhysicalCount(SKU, 20);
        assertEquals(20, app.savedPhysicalCount(SKU));
    }

    @Test void TC06_flagShortageOfFive() {
        OpeningCounts app = counts();
        app.seedRecordedQuantity(SKU, 25);
        app.enterPhysicalCount(SKU, 20);
        assertEquals(Optional.of(5), app.flaggedShortage(SKU));
    }

    @Test void TC07_noDiscrepancyForMatchingCount() {
        OpeningCounts app = counts();
        app.seedRecordedQuantity(SKU, 20);
        app.enterPhysicalCount(SKU, 20);
        assertEquals(20, app.savedPhysicalCount(SKU));
        assertTrue(app.flaggedShortage(SKU).isEmpty());
    }

    @Test void TC08_storeEachAllowedReason() {
        Movements app = movements();
        app.seedBatch(SKU, BATCH, 10);
        for (String reason : new String[]{"split blister", "sample", "return", "damage"}) {
            String id = "movement-" + reason;
            assertTrue(app.submit(id, SKU, BATCH, reason.equals("return") ? 1 : -1, reason));
            assertEquals(Optional.of(reason), app.storedReason(id));
        }
        assertEquals(4, app.movementCount());
    }

    @Test void TC09_rejectBlankAndUnsupportedReasons() {
        Movements app = movements();
        app.seedBatch(SKU, BATCH, 10);
        for (String reason : new String[]{"", "Other"}) {
            assertFalse(app.submit("invalid-" + reason, SKU, BATCH, -1, reason));
        }
        assertEquals(0, app.movementCount());
    }

    @Test void TC10_postDamageToAffectedBatch() {
        Access access = mock(Access.class);
        Catalogue catalogue = mock(Catalogue.class);
        InventoryStore store = mock(InventoryStore.class);
        InventoryService service = new InventoryService(access, catalogue, store);
        Snapshot initial = new Snapshot(SKU, BATCH, 10, 7);
        when(access.authorize("CLERK-04", "record-movement")).thenReturn(true);
        when(catalogue.skuExists(SKU)).thenReturn(true);
        when(store.getBatchSnapshot(BATCH)).thenReturn(Optional.of(initial));
        when(store.postMovementOnce(any(), eq(7))).thenAnswer(call -> {
            Movement m = call.getArgument(0);
            return new Snapshot(m.sku(), m.batch(), initial.quantity() + m.delta(), 8);
        });
        Snapshot result = service.recordDamage("CLERK-04", "MV-712", SKU, BATCH, 4);
        verify(store).postMovementOnce(new Movement("MV-712", SKU, BATCH, -4, Reason.DAMAGE), 7);
        assertEquals(new Snapshot(SKU, BATCH, 6, 8), result);
    }
}
