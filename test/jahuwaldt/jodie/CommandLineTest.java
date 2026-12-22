package jahuwaldt.jodie;

import java.io.File;
import java.nio.file.Files;
import java.util.ResourceBundle;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

/**
 * The options that only print something must exit without starting the GUI.
 */
class CommandLineTest {

    @ParameterizedTest
    @ValueSource(strings = {"-v", "-h", "--help"})
    void printsAndExits(String option, @TempDir File dir) throws Exception {
        File out = new File(dir, "out.txt");
        Process p = new ProcessBuilder(System.getProperty("java.home") + "/bin/java", "-Djava.awt.headless=true",
                "-cp", System.getProperty("java.class.path"), "jODIE", option)
                .redirectErrorStream(true).redirectOutput(out).start();
        try {
            assertTrue(p.waitFor(30, TimeUnit.SECONDS), "the program did not exit");
        } finally {
            p.destroyForcibly();
        }
        String text = new String(Files.readAllBytes(out.toPath()));
        assertEquals(0, p.exitValue(), text);
        String expected = option.equals("-v")
                ? "jODIE version " + ResourceBundle.getBundle("appStrings").getString("appVersion") : "Usage:";
        assertTrue(text.contains(expected), text);
    }
}
