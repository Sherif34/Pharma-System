package acceptance;

import edu.cse454.pharma.Scenarios.CatalogueService;
import edu.cse454.pharma.Scenarios.CatalogueStore;
import edu.cse454.pharma.Scenarios.Product;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class CatalogueImportUnitTest {
    private final CatalogueStore store = mock(CatalogueStore.class);
    private final CatalogueService catalogue = new CatalogueService(store);

    @Test void TC03_unit_importsBothVerifiedRowsAfterParsing() {
        Product first = new Product("SKU-042", "6221234567890");
        Product second = new Product("SKU-117", "6221234567891");

        catalogue.importProduct(first);
        catalogue.importProduct(second);

        verify(store).save(first);
        verify(store).save(second);
        verify(store, times(2)).save(any());
    }

    @Test void TC04_unit_rejectsExistingIdBeforeWritingDifferentBarcode() {
        when(store.skuExists("SKU-042")).thenReturn(true);
        Product duplicate = new Product("SKU-042", "6221234567899");

        assertThrows(IllegalArgumentException.class, () -> catalogue.importProduct(duplicate));
        verify(store).skuExists("SKU-042");
        verify(store, never()).save(any());
    }
}
