package jahuwaldt.jodie;

import jahuwaldt.js.tables.FTReaderFactory;
import jahuwaldt.js.tables.FTableList;
import jahuwaldt.js.tables.FTableReader;
import jahuwaldt.js.tables.Float64Table;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests against the real ODIE, which is part of OTIS and so isn't in this repository. They
 * are skipped unless an executable is at FORTRAN/odie (or where -Dtest.odie says).
 */
class RealODIETest {

    private static final File ODIE = new File(System.getProperty("test.odie", "FORTRAN/odie"));

    @BeforeAll
    static void needsOdie() {
        assumeTrue(ODIE.canExecute(), "no ODIE executable at " + ODIE);
    }

    @TempDir
    File dir;

    private Float64Table[] interpolate(Float64Table... tables) throws IOException {
        Float64Table[] results = new Float64Table[tables.length];
        try (ODIERunner odie = new ODIERunner(ODIE, dir, FTableList.valueOf(tables))) {
            odie.start();
            for (int i = 0; i < tables.length; ++i)
                results[i] = odie.interpolate(i);
        }
        return results;
    }

    @Test
    void linearTablesOfOneAndThreeDimensions() throws IOException {
        Float64Table[] tables = {TestTables.oneD("CD", 0, 1, 2.5, 7), TestTables.threeD("CL", "MACH", "ALPHA", "BETA")};
        Float64Table[] results = interpolate(tables);
        for (int i = 0; i < tables.length; ++i)
            TestTables.assertLinear(tables[i], results[i], 1e-6);
    }

    /** Numbers that were garbled on the way to ODIE before. */
    @ParameterizedTest
    @ValueSource(doubles = {1e-9, 1e-5, 1e6, 3e7, 1e12})
    void extremeBreakpoints(double scale) throws IOException {
        Float64Table table = TestTables.oneD("CD", -2 * scale, scale, 2 * scale, 5 * scale);
        Float64Table result = interpolate(table)[0];
        assertEquals(31, result.getNumBreakpoints(0));
        TestTables.assertLinear(table, result, 1e-4);
    }

    @Test
    void namesThatOdieWouldConfuse() throws IOException {
        Float64Table first = TestTables.oneD("Coefficient_A", 1, 2, 3);
        Float64Table second = Float64Table.valueOf("Coefficient_B", "MACH", new double[]{1, 2, 3}, new double[]{70, 80, 95});
        Float64Table third = TestTables.threeD("ListCD", "Altitude_top", "Altitude_bottom", "quit");
        Float64Table[] results = interpolate(first, second, third);
        TestTables.assertLinear(first, results[0], 1e-6);
        TestTables.assertLinear(second, results[1], 1e-6);
        TestTables.assertLinear(third, results[2], 1e-6);
    }

    /** ODIE writes nothing at all if asked for too many breakpoints. */
    @Test
    void manyBreakpoints() throws IOException {
        double[] x = new double[1000];
        for (int i = 0; i < x.length; ++i)
            x[i] = i + 1.0 / 7;
        Float64Table table = TestTables.oneD("CD", x);
        Float64Table result = interpolate(table)[0];
        assertTrue(result.getNumBreakpoints(0) > x.length);
        assertEquals(table.lookupValue(500.5), result.lookupValue(500.5), 1e-2);
    }

    /** Every fit type must reach ODIE, and curves must still pass through the data. */
    @Test
    void fitTypes() throws IOException {
        double[] x = {0, 1, 2, 3, 4, 5, 6};
        double[] y = {0, 0, 1, 5, 2, 2, 2};
        Float64Table linear = Float64Table.valueOf("CD", "MACH", x, y);
        double mid = linear.lookupValue(2.5);
        double[] between = new double[5];
        int[] degrees = {0, 1, 3, 5, 6};
        for (int i = 0; i < degrees.length; ++i) {
            Float64Table table = Float64Table.valueOf("CD", "MACH", x, y);
            OTISFit.set(table, 0, degrees[i], 0.25);
            Float64Table result = interpolate(table)[0];
            between[i] = result.lookupValue(2.5);
            if (degrees[i] == 3 || degrees[i] == 5)
                for (int k = 0; k < x.length; ++k)
                    assertEquals(y[k], result.lookupValue(x[k]), 1e-6, "degree " + degrees[i] + " at " + x[k]);
        }
        assertEquals(1.0, between[0], 1e-6, "floor");
        assertEquals(mid, between[1], 1e-6, "linear");
        assertEquals(mid, between[4], 1e-6, "a chamfer is linear away from the corners");
        assertNotEquals(mid, between[2], 1e-3, "cubic");
        assertNotEquals(mid, between[3], 1e-3, "quintic");

        //  A chamfer rounds off the corner at 3, by an amount that depends on its width.
        double[] corner = new double[2];
        double[] widths = {0.05, 0.4};
        for (int i = 0; i < 2; ++i) {
            Float64Table table = Float64Table.valueOf("CD", "MACH", x, y);
            OTISFit.set(table, 0, 6, widths[i]);
            corner[i] = interpolate(table)[0].lookupValue(3.0);
        }
        assertTrue(corner[1] < corner[0] && corner[0] < 5, Arrays.toString(corner));
    }

    static Stream<File> sampleFiles() {
        File[] files = new File(System.getProperty("test.sampleDir", "Sample Data"))
                .listFiles(f -> f.isFile() && !f.getName().startsWith("."));
        Arrays.sort(files);
        return Arrays.stream(files);
    }

    @ParameterizedTest
    @MethodSource("sampleFiles")
    void sampleFileInterpolates(File file) throws Exception {
        FTableReader reader = FTReaderFactory.getReader(file);
        FTableList tables;
        try (InputStream in = Files.newInputStream(file.toPath())) {
            tables = reader.read(in);
        }
        try (ODIERunner odie = new ODIERunner(ODIE, dir, tables)) {
            odie.start();
            for (int i = 0; i < tables.size(); ++i) {
                if (tables.get(i).getDimensions() > 5)
                    continue;
                assertTrue(odie.interpolate(i).size() >= tables.get(i).size(), tables.get(i).getName().toString());
            }
        }
    }
}
