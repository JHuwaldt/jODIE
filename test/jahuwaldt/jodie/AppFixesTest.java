package jahuwaldt.jodie;

import jahuwaldt.js.tables.FTableList;
import jahuwaldt.js.tables.FTableReader;
import jahuwaldt.js.tables.Float64Table;
import jahuwaldt.swing.MDIApplication;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.JTextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Tests of the GUI classes' data handling. The windows need a display, so most of these are
 * skipped when there is none.
 */
class AppFixesTest {

    @BeforeAll
    static void startApp() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display");
        new AppGUI(ResourceBundle.getBundle("appStrings"));
        MDIApplication.setPreferences(new AppPreferences());
    }

    private static Object field(Object o, String name) throws Exception {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(o);
            } catch (NoSuchFieldException e) {
                //  Try the super class.
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static Object call(Object o, String name, Object... args) throws Exception {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                    m.setAccessible(true);
                    return m.invoke(o, args);
                }
            }
        }
        throw new NoSuchMethodException(name);
    }

    // ---- Saving must never damage an existing file. ----

    private static FTableReader failingWriter(boolean unchecked) {
        return new FTableReader() {
            @Override public int compareTo(FTableReader o) { return 0; }
            @Override public String getExtension() { return "x"; }
            @Override public int canReadData(String name, java.io.BufferedInputStream input) { return NO; }
            @Override public boolean canWriteData() { return true; }
            @Override public FTableList read(java.io.InputStream input) { return null; }
            @Override public void write(OutputStream out, FTableList tables) throws IOException {
                out.write("partial".getBytes());
                if (unchecked)
                    throw new ArrayIndexOutOfBoundsException(5);
                throw new IOException("disk full");
            }
        };
    }

    @Test
    void failedSaveLeavesExistingFile(@TempDir File dir) throws Exception {
        File f = new File(dir, "keep.x");
        Files.write(f.toPath(), "precious".getBytes());
        FTableList tables = FTableList.valueOf(TestTables.oneD("CD", 1, 2));

        assertThrows(IOException.class, () -> MainWindow.writeFileSafely(failingWriter(false), tables, f));
        assertThrows(IOException.class, () -> MainWindow.writeFileSafely(failingWriter(true), tables, f));

        assertEquals("precious", new String(Files.readAllBytes(f.toPath())));
        assertArrayEquals(new String[]{"keep.x"}, dir.list(), "no temporary file should be left behind");
    }

    // ---- Cell editing keeps full precision. ----

    private static JTable viewTable(Float64Table t) throws Exception {
        TableViewWindow w = new TableViewWindow(t);
        return ((jahuwaldt.swing.TableClipboardAdapter)field(w, "clipboard")).getJTable();
    }

    @Test
    void editingWithoutChangeKeepsValue() throws Exception {
        Float64Table t = Float64Table.valueOf("CD", "M", new double[]{1, 2}, new double[]{1.23456789, 1e-7});
        JTable jt = viewTable(t);
        for (int row = 0; row < 2; ++row) {
            jt.editCellAt(row, 1);
            jt.getCellEditor().stopCellEditing();
        }
        assertEquals(1.23456789, t.getValue(0), 0.0);
        assertEquals(1e-7, t.getValue(1), 0.0);
    }

    @Test
    void typedValueKeepsAllDigits() throws Exception {
        Float64Table t = Float64Table.valueOf("CD", "M", new double[]{1, 2}, new double[]{1.5, 2});
        JTable jt = viewTable(t);
        jt.editCellAt(1, 1);
        ((JTextField)jt.getEditorComponent()).setText("9.87654321");
        jt.getCellEditor().stopCellEditing();
        assertEquals(9.87654321, t.getValue(1), 0.0);
    }

    // ---- The interpolation choice in the View window. ----

    private static JComboBox<?> firstComboBox(java.awt.Container c) {
        for (java.awt.Component child : c.getComponents()) {
            if (child instanceof JComboBox)
                return (JComboBox<?>)child;
            if (child instanceof java.awt.Container) {
                JComboBox<?> found = firstComboBox((java.awt.Container)child);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    @Test
    void tableWithNoFitTypeIsShownAsLinear() throws Exception {
        TableViewWindow w = new TableViewWindow(TestTables.oneD("CD", 1, 2));
        assertEquals("Linear", firstComboBox(w.getContentPane()).getSelectedItem());
    }

    @Test
    void chosenFitTypeReplacesTheOneFromTheFile() throws Exception {
        Float64Table t = Float64Table.valueOf("CD", "Mach", new double[]{1, 2}, new double[]{3, 4});
        t.putMetaData("CurveFitDegree_MACH", 5);
        assertEquals(5, OTISFit.getDegree(t, 0));
        TableViewWindow w = new TableViewWindow(t);
        firstComboBox(w.getContentPane()).setSelectedIndex(2);
        assertEquals(3, OTISFit.getDegree(t, 0));
        assertEquals(1, t.getAllMetaData().size(), t.getAllMetaData().toString());
    }

    // ---- The plot dimension dialog. ----

    private static SelectPlotDimsDialog dialog() {
        Float64Table q = TestTables.threeD("CD", "a", "b", "c");
        return new SelectPlotDimsDialog(null, "t", "m", q, new int[]{0, 1, 2});
    }

    private static List<Object> names(Object dialog, String tableField) throws Exception {
        JTable t = (JTable)field(dialog, tableField);
        List<Object> list = new ArrayList<>();
        for (int i = 0; i < t.getRowCount(); ++i)
            list.add(t.getValueAt(i, 0));
        return list;
    }

    @Test
    void removeUsesTheSelectedRow() throws Exception {
        SelectPlotDimsDialog d = dialog();
        call(d, "doAddAll");
        ((JTable)field(d, "selectedTable")).setRowSelectionInterval(1, 1);
        call(d, "doRemove");
        assertEquals(Arrays.asList("c", "a"), names(d, "selectedTable"));
        assertEquals(Arrays.asList("b"), names(d, "availTable"));
    }

    @Test
    void addingTheLastRowTwiceDoesNotFail() throws Exception {
        SelectPlotDimsDialog d = dialog();
        ((JTable)field(d, "availTable")).setRowSelectionInterval(2, 2);
        call(d, "doAdd");
        assertDoesNotThrow(() -> call(d, "doAdd"));
    }

    // ---- Plots. ----

    @Test
    void plotWithNearlyEqualBreakpointsHasUniqueSeriesNames() {
        Float64Table t = Float64Table.valueOf("CD", new String[]{"a", "b"}, new double[]{0.0001, 0.0002}, new double[]{1, 2},
                new double[][]{{1, 2}, {3, 4}});
        assertDoesNotThrow(() -> new TablePlotWindow("x", t, t.copy()));
    }

    @Test
    void stepButtonsFollowThePosition() throws Exception {
        Float64Table t = TestTables.threeD("CD", "a", "b", "c");
        TablePlotWindow p = new TablePlotWindow("x", t, t.copy());
        JButton right = (JButton)field(p, "_rightButton");
        JButton left = (JButton)field(p, "_leftButton");
        assertTrue(right.isEnabled());
        assertFalse(left.isEnabled());
        call(p, "doRightButton");
        assertFalse(right.isEnabled());
        assertTrue(left.isEnabled());
        assertDoesNotThrow(() -> call(p, "doRightButton"));
    }

    @Test
    void stepButtonsAreOffWhenThereIsNowhereToStep() throws Exception {
        Float64Table t = Float64Table.valueOf("CD", new String[]{"a", "b", "c"}, new double[][]{{1}, {1, 2}, {1, 2}}, null);
        TablePlotWindow p = new TablePlotWindow("x", t, t.copy());
        assertFalse(((JButton)field(p, "_rightButton")).isEnabled());
        assertFalse(((JButton)field(p, "_leftButton")).isEnabled());
    }

    // ---- Closed windows must not stay registered, and notes from later files are kept. ----

    private static int size(String staticField) throws Exception {
        Field f = MDIApplication.class.getDeclaredField(staticField);
        f.setAccessible(true);
        return ((java.util.Collection<?>)f.get(null)).size();
    }

    @Test
    void closedWindowsAreForgotten() throws Exception {
        int quit0 = size("quitList");
        for (int i = 0; i < 3; ++i) {
            MainWindow w = new MainWindow();
            MDIApplication.addWindow(w);
            w.setVisible(true);
            javax.swing.SwingUtilities.invokeAndWait(() -> { });
            w.dispose();
            javax.swing.SwingUtilities.invokeAndWait(() -> { });
        }
        javax.swing.SwingUtilities.invokeAndWait(() -> { });
        assertEquals(quit0, size("quitList"), "quit listeners of closed windows");
    }

    @Test
    void notesFromLaterFilesAreMerged() throws Exception {
        MainWindow w = new MainWindow();
        FTableList a = FTableList.valueOf(TestTables.oneD("A", 1, 2));
        a.addNote("first file");
        FTableList b = FTableList.valueOf(TestTables.oneD("B", 1, 2));
        b.addNote("second file");
        b.addNote("first file");
        w.addNewTables(a);
        w.addNewTables(b);
        FTableList all = (FTableList)field(w, "allTables");
        assertEquals(2, all.size());
        assertEquals(2, all.numberOfNotes());
    }
}
