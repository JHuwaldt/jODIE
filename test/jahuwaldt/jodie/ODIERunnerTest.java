package jahuwaldt.jodie;

import jahuwaldt.js.tables.FTableList;
import jahuwaldt.js.tables.Float64Table;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.CancellationException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Tests of the conversation with ODIE, using {@link FakeODIE} in place of ODIE. The paths
 * used contain spaces.
 */
class ODIERunnerTest {

    @BeforeAll
    static void unixOnly() {
        assumeFalse(System.getProperty("os.name").startsWith("Windows"), "the stand-in is a shell script");
    }

    @TempDir
    File temp;

    private File workDir;

    private ODIERunner runner(String mode, Float64Table... tables) throws IOException {
        File bin = new File(temp, "a folder");
        workDir = new File(temp, "work dir");
        bin.mkdirs();
        workDir.mkdirs();
        File exe = new File(bin, "fake odie");
        String script = "#!/bin/sh\nexec \"" + System.getProperty("java.home") + "/bin/java\" -Djava.awt.headless=true -cp \""
                + System.getProperty("java.class.path") + "\" " + FakeODIE.class.getName() + " " + mode + "\n";
        Files.write(exe.toPath(), script.getBytes());
        assertTrue(exe.setExecutable(true));
        ODIERunner runner = new ODIERunner(exe, workDir, FTableList.valueOf(tables));
        runner.setTimeout(20000);
        return runner;
    }

    private List<String> received() throws IOException {
        return Files.readAllLines(new File(workDir, "received.log").toPath());
    }

    @Test
    void pointsArePlacedInTheRightOrder() throws IOException {
        Float64Table table = TestTables.threeD("CD", "MACH", "ALPHA", "BETA");
        try (ODIERunner odie = runner("ok", table)) {
            odie.start();
            Float64Table interp = odie.interpolate(0);
            assertEquals(11, interp.getNumBreakpoints(0));
            assertEquals(21, interp.getNumBreakpoints(1));
            assertEquals("CD_interp", interp.getName().toString());
            assertEquals("MACH", interp.getIndepName(0).toString());
            TestTables.assertLinear(table, interp, 1e-7);
        }
    }

    /** ODIE only sees 8 characters, and takes names starting with "list" or "quit" as commands. */
    @Test
    void confusableNamesAreReplaced() throws IOException {
        Float64Table first = TestTables.oneD("Coefficient_A", 1, 2, 3);
        Float64Table second = Float64Table.valueOf("Coefficient_B", "MACH", new double[]{1, 2, 3}, new double[]{70, 80, 95});
        Float64Table quit = TestTables.threeD("quitting", "Altitude_top", "Altitude_bottom", "ListX");
        try (ODIERunner odie = runner("ok", first, second, quit)) {
            odie.start();
            TestTables.assertLinear(first, odie.interpolate(0), 1e-7);
            Float64Table b = odie.interpolate(1);
            TestTables.assertLinear(second, b, 1e-7);
            assertEquals("Coefficient_B_interp", b.getName().toString());
            Float64Table c = odie.interpolate(2);
            TestTables.assertLinear(quit, c, 1e-7);
            assertEquals("ListX", c.getIndepName(2).toString());
        }
        List<String> lines = received();
        assertTrue(lines.containsAll(java.util.Arrays.asList("T001", "T002", "T003", "V1", "V2")), lines.toString());
    }

    @Test
    void crashIsReportedWithOdiesOutput() throws IOException {
        try (ODIERunner odie = runner("crash", TestTables.oneD("CD", 1, 2))) {
            odie.start();
            IOException e = assertThrows(IOException.class, () -> odie.interpolate(0));
            assertTrue(e.getMessage().contains("stopped unexpectedly"), e.getMessage());
            assertTrue(e.getMessage().contains("something went badly wrong"), e.getMessage());
        }
    }

    @Test
    void rejectedInputIsReported() throws IOException {
        try (ODIERunner odie = runner("nomatch", TestTables.oneD("CD", 1, 2))) {
            odie.start();
            IOException e = assertThrows(IOException.class, () -> odie.interpolate(0));
            assertTrue(e.getMessage().contains("NO MATCH"), e.getMessage());
        }
    }

    @Test
    void silenceTimesOut() throws IOException {
        try (ODIERunner odie = runner("silent", TestTables.oneD("CD", 1, 2))) {
            odie.start();
            odie.setTimeout(500);
            IOException e = assertThrows(IOException.class, () -> odie.interpolate(0));
            assertTrue(e.getMessage().contains("stopped responding"), e.getMessage());
        }
    }

    @Test
    void cancelStopsWaiting() throws IOException {
        try (ODIERunner odie = runner("silent", TestTables.oneD("CD", 1, 2))) {
            odie.start();
            long end = System.nanoTime() + 500_000_000L;
            odie.setCancelCheck(() -> System.nanoTime() > end);
            assertThrows(CancellationException.class, () -> odie.interpolate(0));
        }
    }

    @Test
    void missingPlotFileIsReported() throws IOException {
        try (ODIERunner odie = runner("nofile", TestTables.oneD("CD", 1, 2))) {
            odie.start();
            IOException e = assertThrows(IOException.class, () -> odie.interpolate(0));
            assertTrue(e.getMessage().contains("CD"), e.getMessage());
        }
    }

    @Test
    void missingExecutableIsReported() throws IOException {
        workDir = temp;
        try (ODIERunner odie = new ODIERunner(new File(temp, "none"), temp, FTableList.valueOf(TestTables.oneD("CD", 1, 2)))) {
            IOException e = assertThrows(IOException.class, odie::start);
            assertTrue(e.getMessage().contains("none"), e.getMessage());
        }
    }
}
