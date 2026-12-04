package acceptance;

import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReportingCasesTest {
    private static final YearMonth MONTH = YearMonth.of(2026, 11);

    public record Summary(int matching, int sampled) {}
    public interface Reporting {
        void seedCount(YearMonth period, String sku, int recorded, int physical);
        Summary summarize(YearMonth period);
        double accuracyPercent(YearMonth period);
        void saveExpiryLoss(YearMonth month, int egp);
        int recordedLoss(YearMonth month);
        void setBaseline(int egp);
        double reductionPercent(YearMonth month);
    }

    private Reporting reports() {
        return TestBinding.require(Reporting.class, "Operations reporting exposes only its health route.");
    }

    private void seedCounts(Reporting app, YearMonth period, int matches, int total) {
        for (int i = 0; i < total; i++) {
            app.seedCount(period, "SKU-" + i, 10, i < matches ? 10 : 9);
        }
    }

    @Test void TC11_summarizeOnlySelectedPeriod() {
        Reporting app = reports();
        seedCounts(app, MONTH, 95, 100);
        seedCounts(app, MONTH.minusMonths(1), 10, 10);
        assertEquals(new Summary(95, 100), app.summarize(MONTH));
    }

    @Test void TC12_calculateAccuracy() {
        Reporting app = reports();
        seedCounts(app, MONTH, 95, 100);
        assertEquals(95.0, app.accuracyPercent(MONTH), 0.00001);
    }

    @Test void TC13_saveMonthlyExpiryLoss() {
        Reporting app = reports();
        app.saveExpiryLoss(MONTH.minusMonths(1), 9000);
        app.saveExpiryLoss(MONTH, 6000);
        assertEquals(6000, app.recordedLoss(MONTH));
        assertEquals(9000, app.recordedLoss(MONTH.minusMonths(1)));
    }

    @Test void TC14_calculateReductionFromBaseline() {
        Reporting app = reports();
        app.setBaseline(12000);
        app.saveExpiryLoss(MONTH, 6000);
        assertEquals(50.0, app.reductionPercent(MONTH), 0.00001);
    }
}
