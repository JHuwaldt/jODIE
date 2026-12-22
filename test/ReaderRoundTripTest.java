import jahuwaldt.js.tables.FTableList;
import jahuwaldt.js.tables.Float64Table;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Reads every sample file and round-trips tables through each writable format.
 */
class ReaderRoundTripTest {

    static Stream<File> sampleFiles() {
        File[] files = ReaderTestSupport.sampleDir().listFiles(f -> f.isFile() && !f.getName().startsWith("."));
        assertNotNull(files, "Sample Data folder not found");
        Arrays.sort(files);
        return Arrays.stream(files);
    }

    @ParameterizedTest
    @MethodSource("sampleFiles")
    void sampleFileReads(File f) throws Exception {
        FTableList list = ReaderTestSupport.readFile(f);
        assertFalse(list.isEmpty(), f.getName());
    }

    /** Writable formats, with the tolerance each can be expected to keep. */
    static Stream<Object[]> writableFormats() {
        return Stream.of(new Object[]{"CSVReader", 1e-12}, new Object[]{"POSTTableReader", 1e-7},
                new Object[]{"POST2TableReader", 1e-12}, new Object[]{"FDAReader", 1e-6},
                new Object[]{"OTISTableReader", 0.0});
    }

    @ParameterizedTest
    @MethodSource("sampleFiles")
    void sampleFileSurvivesCSV(File f) throws Exception {
        for (Float64Table t : ReaderTestSupport.readFile(f)) {
            FTableList back = ReaderTestSupport.roundTrip("CSVReader", t);
            assertEquals(1, back.size(), f.getName());
            ReaderTestSupport.assertSameTable(t, back.get(0), 1e-12);
        }
    }

    /** OTIS files are free format, so full double precision must survive. */
    @org.junit.jupiter.api.Test
    void otisKeepsFullPrecision() throws Exception {
        Float64Table t = Float64Table.valueOf("CD", "M", new double[]{0.1, 1.0 / 3.0, 2e-9, 12345678.123456789},
                new double[]{Math.PI, -1e-7, 123456.7890123457, 1e22});
        Float64Table b = ReaderTestSupport.roundTrip("OTISTableReader", t).get(0);
        ReaderTestSupport.assertSameTable(t, b, 0.0);
    }

    @ParameterizedTest
    @MethodSource("writableFormats")
    void oneDimensionalTable(String fmt, double tol) throws Exception {
        Float64Table t = Float64Table.valueOf("CD", "M", new double[]{0.5, 1, 2.25, 4}, new double[]{1.5, -2.25, 0.125, 7});
        FTableList back = ReaderTestSupport.roundTrip(fmt, t);
        assertEquals(1, back.size());
        ReaderTestSupport.assertSameTable(t, back.get(0), tol);
    }

    @ParameterizedTest
    @MethodSource("writableFormats")
    void twoDimensionalTable(String fmt, double tol) throws Exception {
        Float64Table t = Float64Table.valueOf("CD", new String[]{"M", "A"}, new double[]{1, 2, 3}, new double[]{-5, 0, 5, 10},
                new double[][]{{1, 2, 3, 4}, {5, 6, 7, 8}, {9, 10, 11, 12.5}});
        FTableList back = ReaderTestSupport.roundTrip(fmt, t);
        assertEquals(1, back.size());
        ReaderTestSupport.assertSameTable(t, back.get(0), tol);
    }

    @ParameterizedTest
    @MethodSource("writableFormats")
    void threeDimensionalTable(String fmt, double tol) throws Exception {
        double[][][] d = new double[2][3][2];
        for (int i = 0; i < 2; ++i)
            for (int j = 0; j < 3; ++j)
                for (int k = 0; k < 2; ++k)
                    d[i][j][k] = i * 6 + j * 2 + k + 0.5;
        Float64Table t = Float64Table.valueOf("CD", new String[]{"M", "A", "B"}, new double[]{1, 2}, new double[]{0, 1, 2},
                new double[]{10, 20}, d);
        FTableList back = ReaderTestSupport.roundTrip(fmt, t);
        assertEquals(1, back.size());
        ReaderTestSupport.assertSameTable(t, back.get(0), tol);
    }

    // ---- Cases from the code review. Each one failed before its fix. ----

    /** Item 3: POST 2 sub-tables with different breakpoints must be reported, not merged silently. */
    @Test
    void post2DifferingBreakpointsAreRejected() {
        String s = " cd = cd, multi, mach, 0, lin_inp, noxt,\n 1, 1,\n 2, 2,\n"
                + " cd = cd, multisub, alpha, 1, lin_inp, noxt,\n 0, 10,\n 5, 20,\n"
                + " cd = cd, multisub, alpha, 2, lin_inp, noxt,\n 0, 30,\n 50, 40,\n";
        assertThrows(IOException.class, () -> ReaderTestSupport.read("POST2TableReader", s.getBytes()));
    }

    /** Item 4: POST can't hold 4 dimensions; refuse rather than write a header with no data. */
    @Test
    void postRefusesFourDimensions() {
        double[][] bp = {{1, 2}, {1, 2}, {1, 2}, {1, 2}};
        Float64Table t = Float64Table.valueOf("C4", new String[]{"a", "b", "c", "d"}, bp, null);
        assertThrows(IOException.class, () -> ReaderTestSupport.write("POSTTableReader", t));
    }

    /** Item 5: repeated breakpoints in a CSV table. */
    @Test
    void csvRepeatedBreakpoints() throws Exception {
        Float64Table t = Float64Table.valueOf("CD", "M", new double[]{0, 1, 1, 2}, new double[]{10, 11, 21, 22});
        FTableList back = ReaderTestSupport.roundTrip("CSVReader", t);
        ReaderTestSupport.assertSameTable(t, back.get(0), 1e-12);
    }

    /** Item 7: two FDA numbers that fill the 14 character column must still be read as two numbers. */
    @Test
    void fdaFullWidthNumbers() throws Exception {
        Float64Table t = Float64Table.valueOf("CD", "M", new double[]{0.5, 1, 2}, new double[]{1.5, -0.00012345678, -0.00012345678});
        FTableList back = ReaderTestSupport.roundTrip("FDAReader", t);
        ReaderTestSupport.assertSameTable(t, back.get(0), 1e-6);
    }

    /** Item 13: names with spaces or commas. The name may change, but the table must read back. */
    @ParameterizedTest
    @MethodSource("namedFormats")
    void awkwardNames(String fmt, String name, String indep) throws Exception {
        Float64Table t = Float64Table.valueOf(name, indep, new double[]{1, 2, 3}, new double[]{3, 4, 5});
        FTableList back = ReaderTestSupport.roundTrip(fmt, t);
        assertEquals(1, back.size());
        ReaderTestSupport.assertSameTable(t, back.get(0), 1e-6);
    }

    static Stream<Object[]> namedFormats() {
        return Stream.of(new Object[]{"FDAReader", "Drag Coef", "Mach No"}, new Object[]{"POST2TableReader", "Drag Coef", "Mach No"},
                new Object[]{"CSVReader", "CD, total", "M, no"});
    }

    /** Item 14: OTIS curve fit degree 6, chamfer width, and variable names that differ in case. */
    @Test
    void otisDegreeSixAndChamfer() throws Exception {
        Float64Table t = Float64Table.valueOf("CD", "M", new double[]{1, 2, 3}, new double[]{3, 4, 5});
        t.putMetaData("CurveFitDegree_M", 6);
        t.putMetaData("OTISChamferWidth_M", 0.1);
        Float64Table b = ReaderTestSupport.roundTrip("OTISTableReader", t).get(0);
        String n = b.getIndepName(0).toString();
        assertEquals(6, ((Number)b.getMetaData("CurveFitDegree_" + n)).intValue());
        assertEquals(0.1, ((Number)b.getMetaData("OTISChamferWidth_" + n)).doubleValue(), 1e-6);
    }

    @Test
    void otisMixedCaseName() throws Exception {
        Float64Table t = Float64Table.valueOf("CD", "Mach", new double[]{1, 2, 3}, new double[]{3, 4, 5});
        t.putMetaData("CurveFitDegree_Mach", 3);
        Float64Table b = ReaderTestSupport.roundTrip("OTISTableReader", t).get(0);
        //  The OTIS file holds the sanitized (upper case) name, so look the setting up by that name.
        assertEquals(3, ((Number)b.getMetaData("CurveFitDegree_" + b.getIndepName(0))).intValue());
    }
}
