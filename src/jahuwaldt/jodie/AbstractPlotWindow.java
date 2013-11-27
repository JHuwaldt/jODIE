package jahuwaldt.jodie;


import jahuwaldt.io.ExtFilenameFilter;
import jahuwaldt.swing.AppUtilities;
import jahuwaldt.swing.ImageSelection;
import jahuwaldt.swing.MainApp;

import java.awt.Dimension;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowEvent;
import java.awt.print.PageFormat;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ResourceBundle;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.WindowConstants;

import net.roydesign.app.AboutJMenuItem;
import net.roydesign.app.QuitJMenuItem;

import org.apache.batik.dom.GenericDOMImplementation;
import org.apache.batik.dom.svg.SVGDOMImplementation;
import org.apache.batik.svggen.SVGGraphics2D;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.ChartUtilities;
import org.jfree.chart.JFreeChart;
import org.w3c.dom.DOMImplementation;


/**
*  An abstract window that displays a plot.
*
*  <p>  Modified by:  Joseph A. Huwaldt    </p>
*
*  @author    Joseph A. Huwaldt    Date:  September 3, 2011
*  @version   October 2, 2011
**/
@SuppressWarnings("serial")
public abstract class AbstractPlotWindow extends JFrame {

	private static final short	fWidth = 1020;					//	Application frame width & height.
	private static final short	fHeight = 640;

	/**
	*  Reference to the main application class.
	**/
	protected MainApp _app;
	
	//	The name of the plot.
	private String _dataName;
	
	//	The page format used for printing.
	private PageFormat _pf = null;
	
	//	The panel used to display the chart.
	private ChartPanel _chartPanel;
	
	
	/**
	*  Construct a new AbstractPlotWindow with the given parameters.
	*
	*  @param  title       The title for the window.
	*  @param  dataName    Name of the data being plotted (possibly the name of the file it came from).
	*  @param  application Reference to the main application class.
	*  @param  prefs       The preferences for this application.
	**/
	public AbstractPlotWindow( String title, String dataName, MainApp application ) throws NoSuchMethodException {
		super( title );

		_app = application;
		_app.getGUIApplication().addWindow(this);
		_dataName = dataName;
		
		_app.getResourceBundle();
		
		setResizable( true );
		setSize(fWidth, fHeight);
		
		//  Position the window so that each new window can be seen.
		AppUtilities.positionWindow( this, fWidth, fHeight );

		//  Have the window dispose of itself when it closes.
		setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
		
		//  Create a menu bar for this window.
		JMenuBar menuBar = createMenuBar();
		this.setJMenuBar(menuBar);
		
	}


	/**
	*  Sets the title for this window to the specified string.  Also notifies the main
	*  application class so that the "Windows" menu gets updated too.
	*
	*  @param  title The title to be displayed in the frame's border.
	*                A null value is treated as an empty string, "".
	**/
    @Override
	public void setTitle(String title) {
		super.setTitle(title);
		_app.getGUIApplication().windowTitleChanged(this);
	}
	
	/**
	*  Return the name to use for the data in this window.
	**/
	public String getDataName() {
		return _dataName;
	}
	
	/**
	*  Initializes the menus associated with this window.
	**/
	private JMenuBar createMenuBar() throws NoSuchMethodException {
		ResourceBundle resBundle = _app.getResourceBundle();

		JMenuBar menuBar = new JMenuBar();
		
		// Set up the file menu.
		int row=0;
		String[][] menuStrings = new String[11][3];
		menuStrings[row][0] = resBundle.getString("newItemText");
		menuStrings[row][1] = resBundle.getString("newItemKey");
		menuStrings[row][2] = "handleNew";
		++row;
		menuStrings[row][0] = resBundle.getString("openItemText");
		menuStrings[row][1] = resBundle.getString("openItemKey");
		menuStrings[row][2] = null;
		++row;
		++row;	//	Blank line
		menuStrings[row][0] = resBundle.getString("closeItemText");
		menuStrings[row][1] = resBundle.getString("closeItemKey");
		menuStrings[row][2] = "handleClose";
		++row;
		menuStrings[row][0] = resBundle.getString("saveItemText");
		menuStrings[row][1] = resBundle.getString("saveItemKey");
		menuStrings[row][2] = null;
		++row;
		menuStrings[row][0] = resBundle.getString("saveAsPNGItemText");
		menuStrings[row][1] = null;
		menuStrings[row][2] = "handleSaveAsPNG";
		++row;
		menuStrings[row][0] = resBundle.getString("saveAsSVGItemText");
		menuStrings[row][1] = null;
		menuStrings[row][2] = "handleSaveAsSVG";
		++row;
		int exportAsMItem = row;
		menuStrings[row][0] = resBundle.getString("exportAsItemText");
		menuStrings[row][1] = null;
		menuStrings[row][2] = null;
		++row;
		++row;	//	Blank line
		menuStrings[row][0] = resBundle.getString("pageSetupItemText");
		menuStrings[row][1] = null;
		menuStrings[row][2] = "handlePageSetup";
		++row;
		menuStrings[row][0] = resBundle.getString("printItemText");
		menuStrings[row][1] = resBundle.getString("printItemKey");
		menuStrings[row][2] = "handlePrint";
		JMenu menu = AppUtilities.buildMenu( this, resBundle.getString("fileMenuText"), menuStrings );
		menuBar.add(menu);

		//	Add the Export As sub-menu.
		JMenu exportMenu = buildExportMenu(menu.getItem(exportAsMItem).getText());
		if (exportMenu != null) {
			menu.remove(exportAsMItem);
			menu.add(exportMenu, exportAsMItem);
		}

		//  Add a Quit menu item.
		QuitJMenuItem quit = _app.getGUIApplication().getQuitJMenuItem();
		quit.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				_app.getGUIApplication().handleQuit(e);
			}
		});
		if (!QuitJMenuItem.isAutomaticallyPresent()) {
			menu.addSeparator();
			menu.add(quit);
		}

		// Set up the edit menu.
		row=0;
		menuStrings = new String[6][3];
		menuStrings[row][0] = resBundle.getString("undoItemText");
		menuStrings[row][1] = resBundle.getString("undoItemKey");
		menuStrings[row][2] = null;
		++row;
		menuStrings[row][0] = resBundle.getString("redoItemText");
		menuStrings[row][1] = null;
		menuStrings[row][2] = null;
		++row;
		++row;	//	Blank line.
		menuStrings[row][0] = resBundle.getString("cutItemText");
		menuStrings[row][1] = resBundle.getString("cutItemKey");
		menuStrings[row][2] = null;
		++row;
		menuStrings[row][0] = resBundle.getString("copyItemText");
		menuStrings[row][1] = resBundle.getString("copyItemKey");
		menuStrings[row][2] = "handleCopy";
		++row;
		menuStrings[row][0] = resBundle.getString("pasteItemText");
		menuStrings[row][1] = resBundle.getString("pasteItemKey");
		menuStrings[row][2] = null;
		menu = AppUtilities.buildMenu( this, resBundle.getString("editMenuText"), menuStrings );
		menuBar.add( menu );
		
		//  Create a Window's menu.
		menu = _app.getGUIApplication().newWindowsMenu(resBundle.getString("windowsMenuText"));
		menuBar.add(menu);
		
		//	Create an about menu item.
		AboutJMenuItem about = _app.getGUIApplication().createAboutMenuItem();
		
		//	Create a "Help" menu for non-MacOS platforms.
		if (!AboutJMenuItem.isAutomaticallyPresent()) {
			//	Create Help menu.
			menu = new JMenu(resBundle.getString("helpMenuText"));
			menuBar.add(menu);
			
			//	Add the "About" item to the Help menu.
			menu.add(about);
		}
		
		return menuBar;
	}

	/**
	*  Method that will build an "Export" menu containing a list of all the objects that
	*  are capable of writing to files.
	*
	*  @param  title	The title for the menu that is created.
	*  @returns A JMenu instance containing a list of all the objects that can write to
	*           files in various formats.  If there are no appropriate readers available,
	*           null is returned.
	**/
	protected abstract JMenu buildExportMenu(String title) throws NoSuchMethodException;

	
	/**
	*  Return a reference to the panel used to display the chart (may be <code>null</code> if
	*  the chart has not been created yet).
	**/
	public ChartPanel getChartPanel() {
		return _chartPanel;
	}
	
	/**
	*  Creates a panel that contains the chart of the data and modifies the chart's pop-up menu
	*  to provide custom behavior.
	*
	*  @param  chart  The chart to add to the chart panel.
	*  @param  target    The object that receives the action events.  Must have the
	*                    following methods defined:  "handlePrint(ActionEvent e)",
	*                    "handlePageSetup(ActionEvent e)", "handleSaveAsPNG(ActionEvent e)",
	*                    and "handleSaveAsSVG(ActionEvent e)".
	*  @see getChartPanel
	**/
	protected void createChartPanel(JFreeChart chart, Object target) throws NoSuchMethodException {
	
		_chartPanel = new ChartPanel(chart);
        _chartPanel.setMouseZoomable(true);
		_chartPanel.setFillZoomRectangle(false);	//	Use an outline (performance issues on Windows with filled rectangle).
        _chartPanel.setHorizontalAxisTrace(false);
        _chartPanel.setVerticalAxisTrace(false);
        _chartPanel.setPreferredSize(new Dimension(640, 480));
		
		
		//	Modify the chart panel's pop-up menu.
		JPopupMenu chartMenu = _chartPanel.getPopupMenu();

		//	Replace the default Print... menu item with our own.
		chartMenu.remove(4);
		
		//	Add our own Print... item to chart menu.
		ResourceBundle resBundle = _app.getResourceBundle();
		JMenuItem item = new JMenuItem( resBundle.getString("printItemText") );
		ActionListener listener = AppUtilities.getActionListenerForMethod(target, "handlePrint");
		item.addActionListener( listener );
		item.setActionCommand( resBundle.getString("printItemText") );
		item.setEnabled( true );
		chartMenu.add(item, 4);

		//	Add Page Setup to the chart menu.
		item = new JMenuItem( resBundle.getString("pageSetupItemText") );
		listener = AppUtilities.getActionListenerForMethod(target, "handlePageSetup");
		item.addActionListener( listener );
		item.setActionCommand( resBundle.getString("pageSetupItemText") );
		item.setEnabled( true );
		chartMenu.add(item, 4);
		
		
		//	Replace the default Save As... item with our own implementation.
		chartMenu.remove(2);
		
		//	Add our own Save As PNG... item to chart menu.
		item = new JMenuItem(resBundle.getString("saveAsPNGItemText"));
		listener = AppUtilities.getActionListenerForMethod(this, "handleSaveAsPNG");
		item.addActionListener( listener );
		item.setActionCommand( resBundle.getString("saveAsPNGItemText") );
		item.setEnabled( true );
		chartMenu.add(item, 2);
		
		//	Add our own Save As SVG... item to chart menu.
		item = new JMenuItem(resBundle.getString("saveAsSVGItemText"));
		listener = AppUtilities.getActionListenerForMethod(this, "handleSaveAsSVG");
		item.addActionListener( listener );
		item.setActionCommand( resBundle.getString("saveAsSVGItemText") );
		item.setEnabled( true );
		chartMenu.add(item, 3);
		
	}
	
	/**
	*  Handles the user choosing "New..." from the File menu.
	*  Creates a new application window instance.
	**/
	public void handleNew( ActionEvent event) {
		_app.getGUIApplication().handleNew(event);
	}

	/**
	*  Handle the user choosing "Close" from the File menu.  This implementation
	*  dispatches a "Window Closing" event to this window.
	**/
	public void handleClose( ActionEvent event ) {
		this.dispatchEvent( new WindowEvent( this, WindowEvent.WINDOW_CLOSING ) );
	}
	
	/**
	*  Handle the user choosing "Save As PNG..." from the File menu.  Saves the currently displayed
	*  plot as a PNG format image file.
	**/
	public void handleSaveAsPNG( ActionEvent event ) {
		try {
			//	Go off and actually do the Save As PNG....  Catch exceptions here.
			doSaveAsPNG();
			
		} catch( IOException e ) {
			String msg = e.getMessage();
			if (msg == null) {
				Throwable cause = e.getCause();
				if (cause != null)
					msg = cause.getMessage();
			}
			ResourceBundle resBundle = _app.getResourceBundle();
			JOptionPane.showMessageDialog( this, msg, resBundle.getString("ioErrorTitle"), JOptionPane.ERROR_MESSAGE );
		
		} catch (Exception e) {
			ResourceBundle resBundle = _app.getResourceBundle();
			AppUtilities.showException(this, resBundle.getString("unexpectedTitle"), resBundle.getString("unexpectedMsg"), e);
			e.printStackTrace();
		}
		
	}
	
	/**
	*  Handle the user choosing "Save As SVG..." from the File menu.  Saves the currently displayed
	*  plot as an SVG format file.
	**/
	public void handleSaveAsSVG( ActionEvent event ) {
		try {
			//	Go off and actually do the Save As SVG....  Catch exceptions here.
			doSaveAsSVG();
			
		} catch( IOException e ) {
			String msg = e.getMessage();
			if (msg == null) {
				Throwable cause = e.getCause();
				if (cause != null)
					msg = cause.getMessage();
			}
			ResourceBundle resBundle = _app.getResourceBundle();
			JOptionPane.showMessageDialog( this, msg, resBundle.getString("ioErrorTitle"), JOptionPane.ERROR_MESSAGE );
		
		} catch (Exception e) {
			ResourceBundle resBundle = _app.getResourceBundle();
			AppUtilities.showException(this, resBundle.getString("unexpectedTitle"), resBundle.getString("unexpectedMsg"), e);
			e.printStackTrace();
		}
		
	}
	
	/**
	*  Handle the user choosing "Page Setup..." from the File menu.  Displays a
	*  Page Setup dialog allowing the user to change the page settings.
	**/
	public void handlePageSetup( ActionEvent event ) {
		PrinterJob job = PrinterJob.getPrinterJob();
		if (_pf == null)	_pf = job.defaultPage();
		_pf = job.pageDialog(_pf);
	}

	/**
	*  Handle the user choosing "Print" from the File menu.
	*  Prints the currently displayed plot.
	**/
	public void handlePrint( ActionEvent event ) {
		PrinterJob job = PrinterJob.getPrinterJob();

		if (_pf == null)	_pf = job.defaultPage();
		job.setPrintable(getChartPanel(), _pf);

		if (job.printDialog()) {
			try {

				job.print();

			} catch (PrinterException e) {
				JOptionPane.showMessageDialog(this, e);
			}
		}

	}
	
	/**
	*  Handle the user choosing "Save As PNG..." from the File menu.  This asks
	*  the user for input and then saves the file.  This
	*  method throws all exceptions.
	*
	*  @return true if the user cancels, false if the file was saved.
	**/
	private boolean doSaveAsPNG() throws IOException {
		ResourceBundle resBundle = _app.getResourceBundle();
		
		//	Build the filename to prompt the user with.
		String extension = "png";
		String dir = _app.getPreferences().getLastPath();
		String fileName = _dataName;
		fileName += "." + extension;
		
		ExtFilenameFilter fnFilter = new ExtFilenameFilter();
		fnFilter.addExtension( extension );
		
		//	Ask the user to select a file for saving.
		File theFile = AppUtilities.selectFile4Save(this,
						resBundle.getString("fileSaveDialog1") + extension.toUpperCase() + " " + resBundle.getString("fileSaveDialog2"),
						dir, fileName, fnFilter, extension,
						resBundle.getString("fileExists1"), resBundle.getString("fileExists2") );
		
		if (theFile != null) {
			if (theFile.exists() && !theFile.canWrite())
				throw new IOException(resBundle.getString("canNotWrite2File"));
			
			//	Write out the PNG file.
			ChartPanel plotPanel = getChartPanel();
			ChartUtilities.saveChartAsPNG(theFile, plotPanel.getChart(),
                    plotPanel.getWidth(), plotPanel.getHeight());
						
			return false;
		}
		
		return true;
	}

	/**
	*  Handle the user choosing "Save As SVG..." from the File menu.  This asks
	*  the user for input and then saves the file.  This
	*  method throws all exceptions.
	*
	*  @return true if the user cancels, false if the file was saved.
	**/
	private boolean doSaveAsSVG() throws IOException {
		ResourceBundle resBundle = _app.getResourceBundle();
	
		//	Build the filename to prompt the user with.
		String extension = "svg";
		String dir = _app.getPreferences().getLastPath();
		String fileName = _dataName;
		fileName += "." + extension;
		
		ExtFilenameFilter fnFilter = new ExtFilenameFilter();
		fnFilter.addExtension( extension );
		
		//	Ask the user to select a file for saving.
		File theFile = AppUtilities.selectFile4Save(this,
						resBundle.getString("fileSaveDialog1") + extension.toUpperCase() + " " + resBundle.getString("fileSaveDialog2"),
						dir, fileName, fnFilter, extension,
						resBundle.getString("fileExists1"), resBundle.getString("fileExists2") );
		
		if (theFile != null) {
			if (theFile.exists() && !theFile.canWrite())
				throw new IOException(resBundle.getString("canNotWrite2File"));
			
			//	Write out the SVG file.
			FileOutputStream outputStream = null;
			try {
			
				outputStream = new FileOutputStream(theFile);
				ChartPanel plotPanel = getChartPanel();
				saveChartAsSVG(plotPanel.getChart(), outputStream, plotPanel.getWidth(), plotPanel.getHeight());
				
			} finally {
				if (outputStream != null)
					outputStream.close();
			}
									
			return false;
		}
	
		return true;
	}

	/**
	* Write .svg file based on provided JFreeChart.
	*
	* @param aChart Chart to be written out as SVG.
	* @param an OutputStream to a file that will hold SVG XML.
	* @param aWidth Width of image.
	* @param aHeight Height of image.
	**/
	public void saveChartAsSVG( JFreeChart aChart, OutputStream outputStream, int aWidth, int aHeight ) throws IOException {
		
		//	Get an SVG XML document object model.
		final String svgNS = SVGDOMImplementation.SVG_NAMESPACE_URI;
		final DOMImplementation dom = GenericDOMImplementation.getDOMImplementation();
		org.w3c.dom.Document document = dom.createDocument(svgNS, "svg", null);
		
		//	Render the chart into an SVG graphics context.
		SVGGraphics2D svgGraphic = new SVGGraphics2D(document);
		aChart.draw( svgGraphic, new java.awt.Rectangle(aWidth, aHeight) );
		
		boolean useCSS = true; // we want to use CSS style attributes
		Writer output = new OutputStreamWriter(outputStream, "UTF-8");
		svgGraphic.stream(output, useCSS);
		outputStream.flush();
		outputStream.close();
		
	}
	
	/**
	*  Handle the user choosing "Copy" from the Edit menu.
	*  Copies the currently displayed plot as an image to the clipboard.
	**/
	public void handleCopy( ActionEvent event ) {
		
		//	Get a copy of the current plot as an image.
		ChartPanel plotPanel = getChartPanel();
		int width = plotPanel.getWidth();
		int height = plotPanel.getHeight();
		JFreeChart chart = plotPanel.getChart();
		Image chartImage = chart.createBufferedImage(width*2, height*2, width, height, null);
		
		//	Place the image in the clipboard.
		setClipboard(chartImage);
	}
	
	
	/**
	*  Method that places an image on the clipboard.
	**/
	private static void setClipboard(Image image) {
		ImageSelection imgSel = new ImageSelection(image);
		Toolkit.getDefaultToolkit().getSystemClipboard().setContents(imgSel, null);
	}
	
}

