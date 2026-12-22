/*
 *  RunODIEThread -- A thread that runs the ODIE program and gather's it's output.
 *
 *  Copyright (C) 2013-2026, Joseph A. Huwaldt. All rights reserved.
 *
 *  This program is free software; you can redistribute it and/or
 *  modify it under the terms of the GNU General Public License
 *  as published by the Free Software Foundation; either version 2
 *  of the License, or (at your option) any later version.
 *  
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, write to the Free Software
 *  Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
 *  Or visit:  http://www.gnu.org/licenses/gpl.html
 */
package jahuwaldt.jodie;

import jahuwaldt.io.FileUtils;
import jahuwaldt.js.tables.FTableList;
import jahuwaldt.js.tables.Float64Table;
import jahuwaldt.swing.AppUtilities;
import jahuwaldt.swing.MDIApplication;
import jahuwaldt.swing.ProgressBarHandler;
import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.text.MessageFormat;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.CancellationException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * A thread used to run the ODIE program and plot up the results.
 *
 * <p> Modified by: Joseph A. Huwaldt </p>
 *
 * @author Joseph A. Huwaldt,    Date: November 4, 2013
 * @version December 22, 2026
 */
public class RunODIEThread extends Thread {

    //  The logger for this class.
    private static final Logger LOGGER = Logger.getLogger(RunODIEThread.class.getName());

    //  The parent component for this thread.
    private final Component parent;

    //  A list of buttons to be disabled while ODIE is running.
    private final List<JButton> disableLst;

    //  A list of buttons to be enabled while ODIE is running.
    private final List<JButton> enableLst;

    //  The tables being plotted.
    private final FTableList tables;

    //  The path to the ODIE executable on the local system.
    private final File odieExe;

	/**
	*  Construct an thread that can run the ODIE program.
	*
	*  @param  parent      The parent component for this thread's dialogs.
	*  @param  inpTables   A list of tables to be processed by ODIE.
	*  @param  disable     A list of buttons to disable while ODIE is running.  Pass <code>null</code>
    *                       if there are no buttons to disable.
	*  @param  enable      A list of buttons to enable while ODIE is running.  Pass <code>null</code>
    *                       if there are no buttons to enable.
	*  @throws IOException if any of the inputs are invalid.
	*/
	public RunODIEThread(Component parent, FTableList inpTables, List<JButton> disable, List<JButton> enable) throws IOException {
        this.parent = parent;
        this.tables = inpTables;
		this.disableLst = disable;
		this.enableLst = enable;
        MDIApplication guiApp = MDIApplication.getInstance();
        ResourceBundle resBundle = guiApp.getResourceBundle();
        
		String odiePath = guiApp.getPreferences().get(AppPreferences.ODIEPATH);
		if (odiePath == null) {
			guiApp.getPreferences().showPreferenceDialog();
			throw new IOException(resBundle.getString("undefinedODIEPath"));
		}
		this.odieExe = new File(odiePath);
		if (!odieExe.exists()) {
			guiApp.getPreferences().showPreferenceDialog();
			throw new IOException(resBundle.getString("invalidODIEPath"));
		}
		
    }
    
    /**
     * This method is called automatically by the Thread class and should not be called
     * by any other classes. Call the Thread method "start()", to start this thread
     * running.
     */
    @Override
    public void run() {
        ResourceBundle resBundle = MDIApplication.getInstance().getResourceBundle();
        ProgressBarHandler progBar = new ProgressBarHandler(resBundle.getString("progBarLabel"), null);

        File tmpDir = null;
        try {
            setButtons(false);

            //  Create a temporary directory to run ODIE in.
            tmpDir = FileUtils.createTempDirectory("odie");

            progBar.setNote(resBundle.getString("progBarNoteReadingTbls"));
            progBar.setProgress(0.1F);
            try (ODIERunner odie = new ODIERunner(odieExe, tmpDir, tables)) {
                odie.setCancelCheck(progBar::isCanceled);
                odie.start();

                //  Loop over all the tables to be analyzed.
                float progRange = 0.9F/tables.size();
                for (int i = 0; i < tables.size(); ++i) {
                    Float64Table tbl = tables.get(i);
                    progBar.setNote(MessageFormat.format(resBundle.getString("progBarNoteRunODIE"),
                            tbl.getName()));
                    Float64Table interpTbl = odie.interpolate(i);

                    //  Create a plot window for this table and it's interpolation (on the Event Dispatch Thread).
                    SwingUtilities.invokeLater(new PlotTableThread(tbl, interpTbl));

                    progBar.incrementProgress(progRange);
                    progBar.setNote(MessageFormat.format(resBundle.getString("progBarNoteDone"),
                            tbl.getName()));
                }
            }

        } catch (CancellationException e) {
            LOGGER.log(Level.FINE, "Canceled by the user.");

        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, null, e);
            String msg = (e.getMessage() != null ? e.getMessage() : e.toString());
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(parent, msg,
                    resBundle.getString("ioErrorTitle"), JOptionPane.ERROR_MESSAGE));

        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, null, e);
            SwingUtilities.invokeLater(() -> AppUtilities.showException(parent,
                    resBundle.getString("unexpectedTitle"), resBundle.getString("unexpectedMsg"), e));

        } finally {
            //  Delete the temporary files before leaving.
            if (tmpDir != null)
                FileUtils.deleteDirectory(tmpDir);

            progBar.setProgress(1);
            setButtons(true);
        }
    }

    //  Set the button states for ODIE running or not (on the Event Dispatch Thread only!).
    private void setButtons(boolean finished) {
        SwingUtilities.invokeLater(() -> {
            if (disableLst != null)
                for (JButton btn : disableLst) {
                    btn.setEnabled(finished);
                }
            if (enableLst != null)
                for (JButton btn : enableLst) {
                    btn.setEnabled(!finished);
                }
        });
    }

    /**
     * A runnable that creates a plot window on the Event Dispatch Thread
     * when combined with SwingUtilities.invokeLater().
     */
    private class PlotTableThread implements Runnable {
        private final Float64Table _tbl;
        private final Float64Table _interpTbl;
        
        public PlotTableThread(Float64Table tbl, Float64Table interpTbl) {
            _tbl = tbl;
            _interpTbl = interpTbl;
        }
 
        @Override
        public void run() {
            try {
                
                //  Create a plot window for this table and it's interpolation.
                String title = MessageFormat.format(
                        MDIApplication.getInstance().getResourceBundle().getString("plotText"),
                        _tbl.getName());
                TablePlotWindow plot = new TablePlotWindow(title, _tbl, _interpTbl);
                plot.setVisible(true);
                
            } catch (NoSuchMethodException | RuntimeException e) {
                LOGGER.log(Level.SEVERE, null, e);
                if (parent != null) {
                    ResourceBundle resBundle = MDIApplication.getInstance().getResourceBundle();
                    AppUtilities.showException(parent, resBundle.getString("unexpectedTitle"),
                            resBundle.getString("unexpectedMsg"), e);
                }
            }

        }
    }
}
