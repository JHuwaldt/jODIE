package jahuwaldt.jodie;

import jahuwaldt.js.tables.FTableList;
import jahuwaldt.js.tables.Float64Table;
import jahuwaldt.js.tables.OTISTableReader;
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A stand-in for ODIE that asks the same questions and writes the same style of plot file,
 * using linear interpolation. The first argument selects a way for it to misbehave.
 */
public final class FakeODIE {

    private static final BufferedReader IN = new BufferedReader(new InputStreamReader(System.in));
    private static PrintWriter log;

    private static String ask(String prompt) throws IOException {
        System.out.println(prompt);
        System.out.flush();
        String line = IN.readLine();
        if (line == null)
            System.exit(1);
        log.println(line);
        log.flush();
        return line;
    }

    public static void main(String[] args) throws Exception {
        String mode = args[0];
        log = new PrintWriter("received.log");

        String file = ask(" What Is Your Tabular Input File Name?").trim();
        FTableList tables;
        try (InputStream in = new FileInputStream(file)) {
            tables = new OTISTableReader().read(in);
        }

        while (true) {
            String name = ask("What Dataset Do You Want To Examine? (Type Quit To Exit)").trim();
            if (name.equalsIgnoreCase("quit"))
                return;
            Float64Table table = null;
            for (Float64Table t : tables) {
                if (t.getName().toString().equals(name))
                    table = t;
            }
            if (table == null || mode.equals("nomatch")) {
                System.out.println("NO MATCH WAS FOUND FOR THE INPUT DATASET NAME " + name);
                continue;
            }
            if (mode.equals("crash")) {
                System.out.println("STOP something went badly wrong");
                return;
            }
            if (mode.equals("silent")) {
                Thread.sleep(60000);
                return;
            }
            ask(" Is A Plot File Needed? (Input Y Or N) ");

            int dims = table.getDimensions();
            List<double[]> breakpoints = new ArrayList<>();
            for (int d = 0; d < dims; ++d) {
                if (d < dims - 1)
                    ask("What Is The Number " + (d + 1) + " Thing To Vary?");
                ask("Input min/max/incr (1) or list of breakpoints (2) for X");
                String line = ask("Input Breakpoint Values in G10.7 Format For X");
                double[] values = new double[line.length() / 10];
                for (int i = 0; i < values.length; ++i)
                    values[i] = ODIERunner.parseFortran(line.substring(10 * i, 10 * i + 10));
                breakpoints.add(values);
            }

            String plot = ask(" Please Input Your Plot File Name").trim();
            if (mode.equals("nofile"))
                continue;
            int count = 1;
            for (double[] values : breakpoints)
                count *= values.length;
            try (PrintWriter out = new PrintWriter(plot)) {
                out.println("   HEADER");
                double[] x = new double[dims];
                for (int n = 0; n < count; ++n) {
                    int rest = n;
                    StringBuilder line = new StringBuilder();
                    for (int d = 0; d < dims; ++d) {
                        x[d] = breakpoints.get(d)[rest % breakpoints.get(d).length];
                        rest /= breakpoints.get(d).length;
                        line.append(String.format(Locale.US, " %17.8E", x[d]));
                    }
                    line.append(String.format(Locale.US, " %17.8E", table.lookupValue(x)));
                    out.println(line);
                    if ((n + 1) % breakpoints.get(0).length == 0)
                        out.println(" ");
                }
            }
        }
    }
}
