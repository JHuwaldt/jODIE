package jahuwaldt.jodie;

import jahuwaldt.js.tables.Float64Table;
import java.io.File;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tables and checks shared by the ODIE tests.
 */
final class TestTables {

    private TestTables() { }

    static Float64Table oneD(String name, double... x) {
        double[] y = new double[x.length];
        for (int i = 0; i < x.length; ++i)
            y[i] = 2 + 3 * i;
        return Float64Table.valueOf(name, "MACH", x, y);
    }

    static Float64Table threeD(String name, String a, String b, String c) {
        double[][][] d = new double[2][3][2];
        for (int i = 0; i < 2; ++i)
            for (int j = 0; j < 3; ++j)
                for (int k = 0; k < 2; ++k)
                    d[i][j][k] = 100 * i + 10 * j * j + k + 0.5;
        return Float64Table.valueOf(name, new String[]{a, b, c}, new double[]{1, 2}, new double[]{0, 1, 3},
                new double[]{10, 20}, d);
    }

    /** Every interpolated point must match linear interpolation of the original table. */
    static void assertLinear(Float64Table original, Float64Table interp, double relTol) {
        int dims = original.getDimensions();
        assertEquals(dims, interp.getDimensions());
        int[] pos = new int[dims];
        double[] x = new double[dims];
        for (int n = 0; n < interp.size(); ++n) {
            int rest = n;
            for (int d = 0; d < dims; ++d) {
                pos[d] = rest % interp.getNumBreakpoints(d);
                rest /= interp.getNumBreakpoints(d);
                x[d] = interp.getBreakpointValue(d, pos[d]);
            }
            double expected = original.lookupValue(x);
            assertEquals(expected, interp.lookupValue(x), relTol * Math.max(1, Math.abs(expected)),
                    "at " + java.util.Arrays.toString(x));
        }
    }

    static boolean delete(File dir) {
        return jahuwaldt.io.FileUtils.deleteDirectory(dir);
    }
}
