package acceptance;

import java.util.Optional;
import edu.cse454.pharma.Scenarios.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogueCasesTest {
    private final CatalogueStore store = mock(CatalogueStore.class);
    private final CatalogueService catalogue = new CatalogueService(store);
    private final Product pilot = new Product("SKU-042", "6221234567890");

    @Test void TC01_savePilotSku() {
        catalogue.importProduct(pilot);
        verify(store).save(new Product("SKU-042", "6221234567890"));
    }

    @Test void TC02_findByRecordedBarcode() {
        when(store.findByBarcode(pilot.barcode())).thenReturn(Optional.of(pilot));
        assertEquals(pilot, catalogue.findByBarcode("6221234567890").orElseThrow());
        verify(store).findByBarcode("6221234567890");
    }

    public interface CsvFixture {
        void seed(Product product);
        // Serialize the verified rows in the agreed CSV format and submit the file.
        int importFile(Product... rows); // returns the number of rejected rows
        Optional<Product> stored(String sku);
        int recordCount();
    }

    private CsvFixture csv() {
        return TestBinding.require(CsvFixture.class, "No verified CSV file-import entry point in the catalogue module.");
    }

    @Test void TC03_importTwoVerifiedRowsFromCsv() {
        CsvFixture fixture = csv();
        Product second = new Product("SKU-117", "6221234567891");
        assertEquals(0, fixture.importFile(pilot, second));
        assertEquals(pilot, fixture.stored(pilot.sku()).orElseThrow());
        assertEquals(second, fixture.stored(second.sku()).orElseThrow());
        assertEquals(2, fixture.recordCount());
    }

    @Test void TC04_rejectDuplicateFromCsvAndPreserveOriginal() {
        CsvFixture fixture = csv();
        fixture.seed(pilot);
        assertEquals(1, fixture.importFile(new Product(pilot.sku(), "6221234567899")));
        assertEquals(1, fixture.recordCount());
        assertEquals(pilot, fixture.stored(pilot.sku()).orElseThrow());
    }
}
