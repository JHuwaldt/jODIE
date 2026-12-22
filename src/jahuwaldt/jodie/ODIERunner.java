/*
 *  ODIERunner -- Runs the OTIS utility "ODIE" to interpolate tables.
 *
 *  Copyright (C) 2013-2026, Joseph A. Huwaldt. All rights reserved.
 *
 *  This program is free software; you can redistribute it and/or
 *  modify it under the terms of the GNU General Public License
 *  as published by the Free Software Foundation; either version 3
 *  of the License, or (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package jahuwaldt.jodie;

import jahuwaldt.js.tables.FTableList;
import jahuwaldt.js.tables.Float64Table;
import jahuwaldt.js.tables.OTISTableReader;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.MessageFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javolution.util.FastTable;
import org.jscience.mathematics.number.Float64;
import org.jscience.mathematics.number.Integer64;
import org.jscience.mathematics.vector.Float64Vector;

/**
 * Holds a conversation with a running copy of ODIE in order to interpolate tables the way
 * OTIS does. The tables are written to a working directory, then each one is interpolated
 * with {@link #interpolate}. Every question ODIE asks is waited for before it is answered,
 * so that if ODIE stops, rejects an answer or stops responding, an IOException with
 * ODIE's last output is thrown.
 *
 * <p>
 * The tables are given temporary names ("T001", "T002", ...) in the file that ODIE reads,
 * because ODIE only sees the first 8 characters of a name and treats some names as
 * commands.
 * </p>
 *
 * @author Joseph A. Huwaldt
 */
class ODIERunner implements AutoCloseable {

    /** The number of intervals that each original breakpoint interval is divided into. */
    static final int ENRICH = 10;

    /** The preferred maximum number of interpolated points in a table. */
    static final int MAX_POINTS = 500000;

    /**
     * The maximum number of breakpoints sent in one dimension. ODIE silently produces
     * nothing at all if it gets too many (3046 or more with OTIS 4).
     */
    static final int MAX_PER_DIMENSION = 3000;

    //  The name of the OTIS table file passed to ODIE.
    private static final String TBLFILE = "orig_tables.dat";

    //  Placed in the output queue when ODIE's output ends.
    private static final String END_OF_OUTPUT = new String("<end>");

    //  The number of lines of ODIE's output to show in error messages.
    private static final int HISTORY = 12;

    private final ResourceBundle resBundle = ResourceBundle.getBundle("appStrings");
    private final File odieExe;
    private final File workDir;
    private final FTableList tables;
    private final List<List<String>> sentIndepNames = new ArrayList<>();
    private final LinkedBlockingQueue<String> output = new LinkedBlockingQueue<>();
    private final Deque<String> recent = new ArrayDeque<>();

    private Process process;
    private PrintWriter input;
    private long timeout = 50000;
    private BooleanSupplier cancelled = () -> false;

    /**
     * Write the tables to the working directory in preparation for running ODIE.
     *
     * @param odieExe The ODIE executable.
     * @param workDir A directory, used for nothing else, that ODIE is run in.
     * @param tables  The tables that are to be interpolated.
     * @throws IOException if the table file could not be written.
     */
    ODIERunner(File odieExe, File workDir, FTableList tables) throws IOException {
        this.odieExe = odieExe;
        this.workDir = workDir;
        this.tables = tables;

        FTableList renamed = FTableList.newInstance();
        renamed.addNote("Temporary table file written by jODIE.");
        for (int i = 0; i < tables.size(); ++i)
            renamed.add(rename(tables.get(i), datasetName(i)));
        try (OutputStream os = new FileOutputStream(new File(workDir, TBLFILE))) {
            new OTISTableReader().write(os, renamed);
        }
    }

    /** Set the longest time, in milliseconds, that ODIE may be silent. */
    void setTimeout(long milliseconds) {
        timeout = milliseconds;
    }

    /** Set a test that returns true if the user has asked to stop. */
    void setCancelCheck(BooleanSupplier check) {
        cancelled = check;
    }

    /**
     * Start ODIE and have it read the table file.
     */
    void start() throws IOException {
        ProcessBuilder pb = new ProcessBuilder(odieExe.getAbsolutePath());
        pb.redirectErrorStream(true);
        pb.directory(workDir);
        try {
            process = pb.start();
        } catch (IOException e) {
            throw new IOException(MessageFormat.format(resBundle.getString("odieStartErrMsg"),
                    odieExe.getPath(), e.getMessage()), e);
        }
        input = new PrintWriter(process.getOutputStream());

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.ISO_8859_1));
        Thread gobbler = new Thread(() -> {
            try (BufferedReader in = reader) {
                String line;
                while ((line = in.readLine()) != null)
                    output.add(line);
            } catch (IOException ignore) {
                //  The process has been killed.
            } finally {
                output.add(END_OF_OUTPUT);
            }
        }, "ODIE output");
        gobbler.setDaemon(true);
        gobbler.start();

        await("Tabular Input File Name", null);
        send(TBLFILE);
        await("What Dataset Do You Want", null, "NOT FOUND IN THIS DIRECTORY");
    }

    /**
     * Have ODIE interpolate one of the tables.
     *
     * @param index The index of the table in the list given to the constructor.
     * @return A table of the interpolated values, with the original names and many more
     *         breakpoints than the original table.
     * @throws IOException if ODIE fails.
     * @throws CancellationException if the user asked to stop.
     */
    Float64Table interpolate(int index) throws IOException {
        Float64Table table = tables.get(index);
        int numDims = table.getDimensions();

        //  Come up with a reasonable number of breakpoints to insert.
        int enrich = ENRICH;
        if (table.size() * Math.pow(enrich, numDims) > MAX_POINTS) {
            double exp = Math.log10(MAX_POINTS / (double)table.size()) / numDims;
            enrich = Math.max((int)Math.pow(10, exp), 3);
        }

        //  The breakpoints for every dimension, as they will be sent to ODIE.
        List<List<String>> breakpoints = new ArrayList<>();
        for (int dim = 0; dim < numDims; ++dim)
            breakpoints.add(breakpointStrings(table, dim, enrich));

        //  Each table gets its own plot file, so that one table's results can never
        //  be taken for another's.
        String plotName = "plot" + (index + 1) + ".txt";
        File plotFile = new File(workDir, plotName);

        send(datasetName(index));
        await("Plot File Needed", null, "NO MATCH WAS FOUND");
        send("Y");
        for (int dim = 0; dim < numDims; ++dim) {
            //  ODIE doesn't ask for the name of the last independent.
            if (dim < numDims - 1) {
                await("Thing To Vary", null);
                send(sentIndepNames.get(index).get(dim));
            }
            await("list of breakpoints (2)", null, "A VALID CHOICE", "ALREADY BEEN PICKED");
            send("2");
            await("in G10.7 Format", null);
            send(String.join("", breakpoints.get(dim)));
        }
        await("Plot File Name", null);
        send(plotName);
        await("What Dataset Do You Want", plotFile);

        return readPlotFile(table, plotFile, breakpoints);
    }

    /** Ask ODIE to quit, and kill it if it doesn't. */
    @Override
    public void close() {
        if (process == null)
            return;
        send("Quit");
        input.close();
        try {
            if (!process.waitFor(500, TimeUnit.MILLISECONDS))
                process.destroyForcibly().waitFor(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
        }
        process = null;
    }

    private void send(String line) {
        input.print(line);
        input.print('\n');
        input.flush();
    }

    /**
     * Wait until ODIE prints a line containing <code>key</code>.
     *
     * @param key      The text to wait for.
     * @param progress A file that ODIE is writing, or null. As long as it grows, ODIE is
     *                 still working.
     * @param failures Text that means ODIE rejected the last answer.
     */
    private void await(String key, File progress, String... failures) throws IOException {
        long quietSince = System.nanoTime();
        long size = 0;
        while (true) {
            if (cancelled.getAsBoolean())
                throw new CancellationException();
            String line;
            try {
                line = output.poll(20, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new CancellationException();
            }
            if (line == null) {
                if (progress != null && progress.length() != size) {
                    size = progress.length();
                    quietSince = System.nanoTime();
                } else if (System.nanoTime() - quietSince > TimeUnit.MILLISECONDS.toNanos(timeout))
                    throw failure("odieTimeoutMsg");
                continue;
            }
            if (line == END_OF_OUTPUT)
                throw failure("odieExitedMsg");
            quietSince = System.nanoTime();
            if (!line.trim().isEmpty()) {
                recent.add(line);
                if (recent.size() > HISTORY)
                    recent.remove();
            }
            for (String text : failures) {
                if (line.contains(text))
                    throw failure("odieRejectedMsg");
            }
            if (line.contains(key))
                return;
        }
    }

    private IOException failure(String messageKey) {
        return new IOException(MessageFormat.format(resBundle.getString("odieOutputMsg"),
                resBundle.getString(messageKey), String.join("\n", recent)));
    }

    private static String datasetName(int index) {
        return String.format("T%03d", index + 1);
    }

    /**
     * Make a copy of a table, with the name that ODIE will know it by. Independent names are
     * only changed if ODIE could not tell them apart or would take one for a command.
     */
    private Float64Table rename(Float64Table table, String name) {
        int numDims = table.getDimensions();

        List<String> indepNames = new ArrayList<>();
        Set<String> unique = new HashSet<>();
        boolean usable = true;
        for (int dim = 0; dim < numDims; ++dim) {
            String indep = OTISTableReader.sanitizeIndepName(table.getIndepName(dim)).toString();
            usable &= unique.add(indep) && indep.matches("[\\x21-\\x7E]+") && !indep.startsWith("LIST");
            indepNames.add(indep);
        }
        if (!usable) {
            for (int dim = 0; dim < numDims; ++dim)
                indepNames.set(dim, "V" + (dim + 1));
        }
        sentIndepNames.add(indepNames);

        FastTable<Float64Vector> breakpoints = FastTable.newInstance();
        for (int dim = 0; dim < numDims; ++dim)
            breakpoints.add(table.getBreakpoints(dim));
        Float64Table copy = Float64Table.valueOf(name, indepNames, breakpoints, table.getAll());
        for (int dim = 0; dim < numDims; ++dim)
            OTISFit.set(copy, dim, OTISFit.getDegree(table, dim), OTISFit.getChamferWidth(table, dim));

        return copy;
    }

    /**
     * The breakpoints to ask ODIE for in one dimension: the original breakpoints with
     * points inserted between them, each formatted as a 10 character field.
     */
    List<String> breakpointStrings(Float64Table table, int dim, int enrich) throws IOException {
        int count = table.getNumBreakpoints(dim);
        if (count > MAX_PER_DIMENSION)
            throw new IOException(MessageFormat.format(resBundle.getString("tooManyBreakpointsMsg"),
                    table.getName(), MAX_PER_DIMENSION, table.getIndepName(dim)));
        if (count > 1)
            enrich = Math.min(enrich, (MAX_PER_DIMENSION - 1) / (count - 1));

        List<String> list = new ArrayList<>();
        for (int i = 0; i < count - 1; ++i) {
            double x = table.getBreakpointValue(dim, i);
            double dx = (table.getBreakpointValue(dim, i + 1) - x) / enrich;
            for (int k = 0; k < enrich; ++k)
                addUnique(list, formatG10(x + dx * k));
        }
        addUnique(list, formatG10(table.getBreakpointValue(dim, count - 1)));

        return list;
    }

    //  Points closer together than 10 characters can express are only sent once.
    private static void addUnique(List<String> list, String value) {
        if (list.isEmpty() || !list.get(list.size() - 1).equals(value))
            list.add(value);
    }

    /**
     * Format a number for ODIE's FORTRAN "G10.7" input: exactly 10 characters, keeping as
     * many digits as will fit, always with a decimal point (without one, FORTRAN supplies
     * its own). The short exponent form, such as "1.234567-5", is used when it is needed.
     */
    String formatG10(double value) throws IOException {
        if (Double.isNaN(value) || Double.isInfinite(value))
            throw new IOException(MessageFormat.format(resBundle.getString("badBreakpointMsg"), String.valueOf(value)));
        if (value == 0)
            return "        0.";

        BigDecimal exact = BigDecimal.valueOf(value);
        for (int precision = 17;; --precision) {
            BigDecimal rounded = exact.round(new MathContext(precision, RoundingMode.HALF_UP)).stripTrailingZeros();
            String text = rounded.toPlainString();
            if (text.indexOf('.') < 0)
                text += ".";
            if (text.length() > 10) {
                String digits = rounded.unscaledValue().abs().toString();
                int exponent = digits.length() - 1 - rounded.scale();
                text = (rounded.signum() < 0 ? "-" : "") + digits.charAt(0) + "." + digits.substring(1)
                        + (exponent < 0 ? "-" : "+") + Math.abs(exponent);
            }
            //  A single digit always fits, so this loop ends.
            if (text.length() <= 10)
                return "          ".substring(text.length()) + text;
        }
    }

    /**
     * Parse a number written by FORTRAN, which may leave the "E" out of an exponent.
     */
    static double parseFortran(String text) {
        return Double.parseDouble(text.trim().replaceFirst("(?<=[0-9.])(?=[+-][0-9]+$)", "E"));
    }

    /**
     * Read the plot file written by ODIE. ODIE writes the points in a fixed order (the
     * first independent changes fastest), so each value is placed by its position and the
     * independent values that ODIE wrote are only used to check it.
     */
    private Float64Table readPlotFile(Float64Table table, File plotFile, List<List<String>> breakpoints)
            throws IOException {
        int numDims = table.getDimensions();

        int numPoints = 1;
        double[][] values = new double[numDims][];
        FastTable<Float64Vector> vectors = FastTable.newInstance();
        FastTable<Integer64> pos = FastTable.newInstance();
        for (int dim = 0; dim < numDims; ++dim) {
            List<String> strings = breakpoints.get(dim);
            values[dim] = strings.stream().mapToDouble(ODIERunner::parseFortran).toArray();
            vectors.add(Float64Vector.valueOf(values[dim]));
            pos.add(Integer64.ZERO);
            numPoints *= values[dim].length;
        }
        Float64Table result = Float64Table.valueOf(table.getName() + "_interp", table.getIndepNames(), vectors, null);

        int lineNumber = 1;
        try (BufferedReader reader = Files.newBufferedReader(plotFile.toPath(), StandardCharsets.ISO_8859_1)) {
            reader.readLine();      //  Skip the header line.

            for (int point = 0; point < numPoints; ++point) {
                String line;
                do {
                    line = reader.readLine();
                    ++lineNumber;
                } while (line != null && line.trim().isEmpty());
                if (line == null)
                    throw plotFileError(table, lineNumber, null);

                String[] tokens = line.trim().split("\\s+");
                if (tokens.length <= numDims)
                    throw plotFileError(table, lineNumber, null);

                int stride = 1;
                for (int dim = 0; dim < numDims; ++dim) {
                    int i = (point / stride) % values[dim].length;
                    stride *= values[dim].length;
                    double expected = values[dim][i];
                    if (Math.abs(parseFortran(tokens[dim]) - expected) > 1e-6 * Math.abs(expected))
                        throw plotFileError(table, lineNumber, null);
                    pos.set(dim, Integer64.valueOf(i));
                }
                result.set(pos, Float64.valueOf(parseFortran(tokens[numDims])));
            }

        } catch (NumberFormatException | java.nio.file.NoSuchFileException e) {
            throw plotFileError(table, lineNumber, e);
        }

        return result;
    }

    private IOException plotFileError(Float64Table table, int lineNumber, Exception cause) {
        return new IOException(MessageFormat.format(resBundle.getString("odiePlotFileMsg"),
                table.getName(), lineNumber), cause);
    }
}
