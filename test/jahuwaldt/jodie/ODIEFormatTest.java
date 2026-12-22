package jahuwaldt.jodie;

import jahuwaldt.js.tables.FTableList;
import jahuwaldt.js.tables.Float64Table;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests of how numbers are sent to and read from ODIE.
 */
class ODIEFormatTest {

    private ODIERunner runner;

    @BeforeEach
    void create(@TempDir File dir) throws IOException {
        runner = new ODIERunner(new File("odie"), dir, FTableList.valueOf(TestTables.oneD("CD", 1, 2)));
    }

    private void check(double value, double relTol) throws IOException {
        String text = runner.formatG10(value);
        assertEquals(10, text.length(), "width of \"" + text + "\" for " + value);
        assertTrue(text.contains("."), "no decimal point in \"" + text + "\" for " + value);
        assertFalse(text.contains(","), text);
        assertEquals(value, ODIERunner.parseFortran(text), relTol * Math.abs(value), text);
    }

    @Test
    void everyMagnitudeFitsInTenCharacters() throws IOException {
        Random random = new Random(1);
        for (int exp = -120; exp <= 120; ++exp) {
            for (int i = 0; i < 20; ++i) {
                double value = (1 + 9 * random.nextDouble()) * Math.pow(10, exp);
                check(value, 6e-4);
                check(-value, 6e-3);
            }
        }
    }

    /** The cases that were sent wrongly before. */
    @Test
    void problemValues() throws IOException {
        check(1e-5, 0);
        check(-1.5e-5, 0);
        check(1234567, 0);      //  Needs a decimal point.
        check(-1234567, 0);
        check(2.5e7, 0);
        check(1.0 / 3, 1e-8);
        check(0.001234567, 0);
        assertEquals("        0.", runner.formatG10(0));
        assertEquals("      0.5", runner.formatG10(0.5).substring(1));
    }

    @Test
    void localeDoesNotMatter() throws IOException {
        Locale old = Locale.getDefault();
        Locale.setDefault(Locale.GERMANY);
        try {
            check(1.5, 0);
        } finally {
            Locale.setDefault(old);
        }
    }

    @Test
    void notANumberIsRefused() {
        assertThrows(IOException.class, () -> runner.formatG10(Double.NaN));
        assertThrows(IOException.class, () -> runner.formatG10(Double.POSITIVE_INFINITY));
    }

    @Test
    void fortranExponentsWithoutAnEAreRead() {
        assertEquals(1.5e-100, ODIERunner.parseFortran("0.15-99"), 1e-110);
        assertEquals(-2.5e7, ODIERunner.parseFortran("-0.25E+08"), 0);
        assertEquals(12, ODIERunner.parseFortran(" 12. "), 0);
    }

    @Test
    void breakpointsAreEnrichedAndNeverRepeated() throws IOException {
        List<String> list = runner.breakpointStrings(TestTables.oneD("CD", 0, 1, 2), 0, 10);
        assertEquals(21, list.size());

        //  These two breakpoints are too close to be told apart, or divided.
        list = runner.breakpointStrings(TestTables.oneD("CD", 1000000, 1000000.001), 0, 10);
        assertEquals(1, list.size());
    }

    @Test
    void enrichmentStaysWithinWhatOdieAccepts() throws IOException {
        double[] x = new double[1000];
        for (int i = 0; i < x.length; ++i)
            x[i] = i;
        List<String> list = runner.breakpointStrings(TestTables.oneD("CD", x), 0, 10);
        assertTrue(list.size() <= ODIERunner.MAX_PER_DIMENSION);
        assertTrue(list.size() >= x.length);

        double[] y = new double[ODIERunner.MAX_PER_DIMENSION + 1];
        for (int i = 0; i < y.length; ++i)
            y[i] = i;
        Float64Table big = TestTables.oneD("CD", y);
        assertThrows(IOException.class, () -> runner.breakpointStrings(big, 0, 10));
    }
}
