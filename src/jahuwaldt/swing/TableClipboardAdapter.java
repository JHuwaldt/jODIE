/**
 *   This code was not written by me, but has been modified by
 *   me to meet my needs.  The original authors are listed below.
 *
 *   This code is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *
 *      --- Joseph A. Huwaldt
 * */
package jahuwaldt.swing;

import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.table.TableCellEditor;

/**
 * Enables Copy-Paste Clipboard functionality on JTables. The clipboard data format used
 * by the adapter is compatible with the clipboard format used by Excel as well as other
 * spreadsheets (tab delimited). This provides for clipboard interoperability between
 * enabled JTables and Excel.
 *
 * <p> Modified by: Joseph A. Huwaldt  </p>
 *
 * @author Ashok Banerjee and Jignesh Mehta
 * @version December 25, 2023
 */
public class TableClipboardAdapter implements ActionListener {

    private String rowstring, value;
    private Clipboard system;
    private StringSelection stsel;
    private JTable jTable1;

    /**
     * The Excel Adapter is constructed with a JTable on which it enables Copy-Paste and
     * acts as a Clipboard listener.
     */
    public TableClipboardAdapter(JTable myJTable) {
        jTable1 = myJTable;
        Toolkit tk = Toolkit.getDefaultToolkit();
        system = tk.getSystemClipboard();
        int accCharMask = tk.getMenuShortcutKeyMaskEx();

        // Identifying the copy KeyStroke user can modify this
        // to copy on some other Key combination.
        KeyStroke copy = KeyStroke.getKeyStroke(KeyEvent.VK_C, accCharMask, false);

        // Identifying the Paste KeyStroke user can modify this
        //to copy on some other Key combination.
        KeyStroke paste = KeyStroke.getKeyStroke(KeyEvent.VK_V, accCharMask, false);

        jTable1.registerKeyboardAction(this, "Copy", copy, JComponent.WHEN_FOCUSED);
        jTable1.registerKeyboardAction(this, "Paste", paste, JComponent.WHEN_FOCUSED);
    }

    public JTable getJTable() {
        return jTable1;
    }

    public void setJTable(JTable jTable1) {
        this.jTable1 = jTable1;
    }

    /**
     * This method is activated on the Keystrokes we are listening to in this
     * implementation. Here it listens for Copy and Paste ActionCommands. Selections
     * comprising non-adjacent cells result in invalid selection and then copy action
     * cannot be performed. Paste is done by aligning the upper left corner of the
     * selection with the 1st element in the current selection of the JTable.
     */
    @Override
    public void actionPerformed(ActionEvent e) {

        if (e.getActionCommand().compareTo("Copy") == 0)
            copy();

        if (e.getActionCommand().compareTo("Paste") == 0) {

            try {
                paste();

            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    /**
     * Method that formats the JTable contents into an Excel compatible tab-delimited
     * format and places that data on the clipboard.
    *
     */
    public void copy() {

        StringBuilder sbf = new StringBuilder();

        // Check to ensure we have selected only a contiguous block of
        // cells
        int numcols = jTable1.getSelectedColumnCount();
        int numrows = jTable1.getSelectedRowCount();
        int[] rowsselected = jTable1.getSelectedRows();
        int[] colsselected = jTable1.getSelectedColumns();

        //	Nothing to copy if there is no selection.
        if (rowsselected.length == 0 || colsselected.length == 0)
            return;


        if (!((numrows - 1 == rowsselected[rowsselected.length - 1] - rowsselected[0]
                && numrows == rowsselected.length)
                && (numcols - 1 == colsselected[colsselected.length - 1] - colsselected[0]
                && numcols == colsselected.length))) {
            JOptionPane.showMessageDialog(null, "Invalid Copy Selection",
                    "Invalid Copy Selection", JOptionPane.ERROR_MESSAGE);
            return;
        }

        for (int i = 0; i < numrows; i++) {
            for (int j = 0; j < numcols; j++) {
                sbf.append(jTable1.getValueAt(rowsselected[i], colsselected[j]));
                if (j < numcols - 1)
                    sbf.append("\t");
            }
            sbf.append("\n");
        }
        stsel = new StringSelection(sbf.toString());
        system = Toolkit.getDefaultToolkit().getSystemClipboard();
        system.setContents(stsel, stsel);
    }

    /**
     * Method that attempts to parse the clipboard contents and add that data to the
     * JTable.
     *
     * @throw Throws any number of exception types if the data on the clipboard is not in
     * Excel tab-delimited format.
    *
     */
    public void paste() throws Exception {

        int[] selRows = jTable1.getSelectedRows();
        int[] selCols = jTable1.getSelectedColumns();
        if (selRows.length == 0 || selCols.length == 0)
            return;
        
        int startRow = selRows[0];
        int startCol = selCols[0];

        String trstring = (String) (system.getContents(this).getTransferData(DataFlavor.stringFlavor));
        
        //	Split into rows and cells without discarding empty ones, so that the
        //	remaining cells stay lined up with the right rows and columns.
        String[] lines = trstring.split("\r?\n", -1);
        int numLines = lines.length;
        if (numLines > 0 && lines[numLines - 1].isEmpty())
            --numLines;		//	Ignore the newline at the end of the last row.

        TableCellEditor editor = jTable1.getCellEditor();
        if (editor != null)
            editor.cancelCellEditing();

        for (int i = 0; i < numLines; i++) {
            rowstring = lines[i];
            String[] cells = rowstring.split("\t", -1);
            for (int j = 0; j < cells.length; j++) {
                value = cells[j];
                
                //	Empty cells in the clipboard text leave the corresponding table cell alone.
                if (value.isEmpty())
                    continue;
                
                if (startRow + i < jTable1.getRowCount() && startCol + j < jTable1.getColumnCount()
                        && jTable1.isCellEditable(startRow + i, startCol + j))
                    jTable1.setValueAt(value, startRow + i, startCol + j);
            }
        }
        jTable1.repaint();

    }

}
