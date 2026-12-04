package acceptance;

import edu.cse454.pharma.Scenarios.CatalogueService;
import edu.cse454.pharma.Scenarios.CatalogueStore;
import edu.cse454.pharma.Scenarios.Product;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ImplementedCatalogueTest {
    private final CatalogueStore store = mock(CatalogueStore.class);
    private final CatalogueService service = new CatalogueService(store);
    private final Product pilot = new Product("SKU-042", "6221234567890");

    @Test void RTC01_savesNewPilotRecord() {
        when(store.skuExists(pilot.sku())).thenReturn(false);

        service.importProduct(pilot);

        verify(store).skuExists(pilot.sku());
        verify(store).save(pilot);
    }

    @Test void RTC02_returnsMatchingRecordForBarcode() {
        when(store.findByBarcode(pilot.barcode())).thenReturn(Optional.of(pilot));

        assertEquals(Optional.of(pilot), service.findByBarcode(pilot.barcode()));
    }

    @Test void RTC03_savesBothNewParsedRecords() {
        Product second = new Product("SKU-117", "6221234567891");
        when(store.skuExists(pilot.sku())).thenReturn(false);
        when(store.skuExists(second.sku())).thenReturn(false);

        service.importProduct(pilot);
        service.importProduct(second);

        verify(store).save(pilot);
        verify(store).save(second);
        verify(store, times(2)).save(any());
    }

    @Test void RTC04_rejectsDuplicateParsedRecordWithoutSaving() {
        when(store.skuExists(pilot.sku())).thenReturn(true);
        Product duplicate = new Product(pilot.sku(), "6221234567899");

        assertThrows(IllegalArgumentException.class, () -> service.importProduct(duplicate));
        verify(store).skuExists(pilot.sku());
        verify(store, never()).save(any());
    }
}
