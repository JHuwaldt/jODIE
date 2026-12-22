import jahuwaldt.js.tables.FTReaderFactory;
import jahuwaldt.js.tables.FTableList;
import jahuwaldt.js.tables.FTableReader;
import jahuwaldt.js.tables.Float64Table;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Helpers shared by the reader tests.
 */
final class ReaderTestSupport {

    private ReaderTestSupport() { }

    /** The folder holding the sample files (set by the ant test target). */
    static File sampleDir() {
        return new File(System.getProperty("test.sampleDir", "Sample Data"));
    }

    static FTableReader reader(String className) throws Exception {
        return (FTableReader)Class.forName("jahuwaldt.js.tables." + className)
                .getDeclaredConstructor().newInstance();
    }

    static byte[] write(String readerClass, Float64Table... tables) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        reader(readerClass).write(out, FTableList.valueOf(tables));
        return out.toByteArray();
    }

    static FTableList read(String readerClass, byte[] data) throws Exception {
        return reader(readerClass).read(new ByteArrayInputStream(data));
    }

    static FTableList roundTrip(String readerClass, Float64Table... tables) throws Exception {
        return read(readerClass, write(readerClass, tables));
    }

    static FTableList readFile(File f) throws IOException {
        FTableReader r = FTReaderFactory.getReader(f);
        if (r == null)
            throw new IOException("No reader accepts " + f);
        try (java.io.InputStream in = new java.io.FileInputStream(f)) {
            return r.read(in);
        }
    }

    /**
     * Assert that two tables have the same shape, breakpoints and data, to within
     * <code>relTol</code> relative (or the same amount absolute for values near zero).
     */
    static void assertSameTable(Float64Table expected, Float64Table actual, double relTol) {
        assertEquals(expected.getDimensions(), actual.getDimensions(), "dimensions");
        for (int i = 0; i < expected.getDimensions(); ++i) {
            assertEquals(expected.getBreakpoints(i).getDimension(), actual.getBreakpoints(i).getDimension(),
                    "breakpoint count in dimension " + i);
            for (int j = 0; j < expected.getBreakpoints(i).getDimension(); ++j)
                near(expected.getBreakpoints(i).getValue(j), actual.getBreakpoints(i).getValue(j), relTol,
                        "breakpoint " + j + " of dimension " + i);
        }
        int n = expected.getAll().vectorization().getDimension();
        assertEquals(n, actual.getAll().vectorization().getDimension(), "data count");
        for (int k = 0; k < n; ++k)
            near(expected.getAll().vectorization().getValue(k), actual.getAll().vectorization().getValue(k),
                    relTol, "data value " + k);
    }

    static void near(double expected, double actual, double relTol, String what) {
        double tol = relTol * Math.max(1.0, Math.abs(expected));
        assertEquals(expected, actual, tol, what);
    }
}
