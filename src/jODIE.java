/*
 *  jODIE  -- A Java Application for interacting with the OTIS utility "ODIE".
 *
 *  Copyright (C) 2013-2014, Joseph A. Huwaldt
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

import jahuwaldt.swing.MDIApplication;
import jahuwaldt.swing.AppUtilities;
import jahuwaldt.swing.MainApp;
import jahuwaldt.swing.Preferences;
import jahuwaldt.jodie.MainWindow;
import jahuwaldt.jodie.AppGUI;
import jahuwaldt.jodie.AppPreferences;
import java.util.Locale;
import java.util.ResourceBundle;
import java.io.File;
import java.text.MessageFormat;
import javax.swing.JOptionPane;

/**
 * An application that can interact with the OTIS utility ODIE (OTIS Data Interactive
 * Examiner) to understand how OTIS will interpolate data tables.
 * 
 * <p> Modified by: Joseph A. Huwaldt </p>
 * 
 * @author Joseph A. Huwaldt Date: November, 4, 2013
 * @version April 24, 2014
 */
public class jODIE implements MainApp {

    /**
     * The resource bundle containing the string resources for this application. Resource
     * bundles are useful for localizing applications. New localities (languages) can be
     * added by adding properties files only -- no code modifications.
     */
    public static final ResourceBundle RESBUNDLE = ResourceBundle.getBundle("appStrings", Locale.getDefault());
    
    //	A reference to our GUI application instance.
    private final MDIApplication guiApp;
    
    /**
     * The user preferences for this program.
     */
    private final AppPreferences prefs;
    

    //-----------------------------------------------------------------------------------
    /**
     * Entry point for this application. This is where it starts up from.
     */
    public static void main(String[] args) {

        // Schedule a job for the event-dispatching thread:
        // creating and showing this application's GUI.
        javax.swing.SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                createAndShowGUI();
            }
        });

    }

    /**
     * Create the GUI and show it. For thread safety, this method should be invoked from
     * the event-dispatching thread.
     */
    private static void createAndShowGUI() {

        try {
            // Create an instance of our application to get things rolling.
            jODIE mainapp = new jODIE();


        } catch (NoSuchMethodException e) {
            e.printStackTrace();
            AppUtilities.showException(null, RESBUNDLE.getString("noSuchMethodTile"),
                    RESBUNDLE.getString("unexpectedMsg"), e);
            System.exit(0);

        } catch (Throwable e) {
            e.printStackTrace();
            AppUtilities.showException(null, RESBUNDLE.getString("unexpectedTitle"),
                    RESBUNDLE.getString("unexpectedMsg"), e);
            System.exit(0);
        }
    }

    /**
     * Construct a new jODIE application and open and empty window.
     */
    public jODIE() throws NoSuchMethodException, Exception {

        guiApp = new AppGUI(RESBUNDLE, this);

        //	Load in the user preferences.
        prefs = new AppPreferences(this);

        // Check the configuration.
        boolean setPrefs = checkPathPreference(AppPreferences.ODIEPATH, "ODIE");

        //  Create a main window frame for this application.
        MainWindow window = new MainWindow(this);
        window.setVisible(true);
        guiApp.addWindow(window);

        //	Display the preferences dialog if necessary.
        if (setPrefs)
            prefs.showPreferenceDialog();
    }

    /**
     * Checks to see if the specified path exists in the preferences.
     *
     * @param prefKey The key to the preference path to look for.
     * @param fileDesc The brief description of the file being looked for.
     */
    private boolean checkPathPreference(String key, String fileDesc) {
        String path = prefs.get(key);
        if (path == null) {
            JOptionPane.showMessageDialog(null,
                    MessageFormat.format(RESBUNDLE.getString("execPathNotSet"), fileDesc));
            return true;
        }
        File file = new File(path);
        if (!file.exists()) {
            JOptionPane.showMessageDialog(null,
                    MessageFormat.format(RESBUNDLE.getString("execPathNotValid"), fileDesc));
            return true;
        }
        return false;
    }

    //-----------------------------------------------------------------------------------
    /**
     * Returns the resource bundle stored with this application. If no resource bundle has
     * been stored, then null is returned.
     */
    public final ResourceBundle getResourceBundle() {
        return RESBUNDLE;
    }

    /**
     * Return a reference to this program's GUI application or null if we are running in
     * batch mode.
     */
    public final MDIApplication getGUIApplication() {
        return guiApp;
    }

    /**
     * Return a reference to the user preferences for this application.
     */
    public final Preferences getPreferences() {
        return prefs;
    }
}
