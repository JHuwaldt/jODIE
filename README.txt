README for:  jODIE
Written by:  Joseph A. Huwaldt <jhuwaldt@me.com>
Version:  1.1.0
Date:  December 22, 2026
Web site:  https://github.com/JHuwaldt/jODIE


jODIE is a Java wrapper program for the OTIS utility "ODIE".  jODIE can read n-dimensional functional tables from various file formats and convert between them and the native OTIS table format. In addition, jODIE allows you to preview how OTIS will interpret a particular table with various interpolation options by plotting the table data overlaid with how OTIS will interpolate the table.

jODIE works by calling the native FORTRAN program "odie" in the background, hiding its complexities from the user.  The source code for a modified version of the ODIE executive program is supplied with jODIE, but it requires the full OTIS 4 package in order to compile and run it.  You must replace the standard ODIE that comes with OTIS with this modification and recompile the OTIS package in order to use jODIE. If you do not have OTIS, this program will not be useful!

OTIS stands for "Optimal Trajectories by Implicit Simulation" and is a trajectory analysis and optimization simulation program. It was developed by NASA and Boeing and is used primarily for aerospace applications in the United States.  OTIS and ODIE are products of the United States government and are in the public domain.  OTIS itself is restricted by U.S. export regulations (ITAR in particular) and so cannot be distributed by me.  However, the ODIE utility and any tools that work with it are not export restricted.  You can find out more about OTIS here:
https://software.nasa.gov/software/LEW-20403-1


Installing on macOS:
Download jODIE_MacOS.dmg, open it by double-clicking it, and drag the jODIE icon to a convenient location on your hard drive (usually the "Applications" folder).  You do not need to install Java.  You do need your own copy of OTIS with the modified ODIE, as described above; the modified source file, odie.f, is included on the disk image.

The security settings of macOS will prevent you from running jODIE the first time, because it was downloaded from the internet and does not have an Apple Developer ID signature (I am not an "identified developer").  After trying to run it once and dismissing the warning, do the following:

1) Open System Settings.
2) Open Privacy & Security.
3) Scroll down to "Security".
4) Find the message saying that jODIE was prevented from running and click the "Open Anyway" button.

You should be able to run jODIE normally from then on.

Alternatively, you can use Terminal to remove the quarantine flag that macOS puts on downloaded files.  Copy the application to its final location first, then open Terminal and run this command (adjust the path if you put the application somewhere other than "Applications"):

    xattr -dr com.apple.quarantine "/Applications/jODIE.app"

After that, the application should start with a double-click.

Once jODIE is running, choose your "odie" executable in its Preferences.  This isn't necessary if "odie" is on your search path.


Revision History:
Version: 1.1.0 22-DEC-2026
* Fixed cases where ODIE was given the wrong numbers, giving wrong or empty plots: breakpoints smaller than 0.0001 or from 1,000,000 up, and computers that use a decimal comma.
* Fixed problems with tables that share the first 8 characters of their names, or whose names ODIE takes to be commands.
* Fixed chamfer fits not being sent to ODIE, tables being sent with only 6 digits, and fit types of lower-case variable names being ignored.
* A table with no fit type is now shown, and sent to ODIE, as linear.
* Failures of ODIE are now reported, and Cancel stops it. ODIE may be in a folder with spaces in its name.
* An ODIE found on the search path is used without having to be set in the Preferences.
* Fixed crashes when opening files from the command line, plotting tables with nearly equal breakpoints, and dropping unreadable files onto the window.
* A failed save no longer damages the existing file, and editing a table cell keeps full precision.
* Updated the table readers and writers from the author's code library.
* Now licensed under version 3 of the GNU General Public License.

Version: 1.0.7c 26-NOV-2026
* Fixed an issue with running on macOS 27.2. Other OS versions are unchanged.

Version: 1.0.7b 05-FEB-2025
* Fixed an issue with running on macOS 15.1. Other OS versions are unchanged.

Version: 1.0.7 19-JAN-2024
* Removed the seriously out-of-date MRJAdapter and Bare Bones Browser Launcher libraries and replaced them with the now-standard java.awt.Desktop class.
* Modified the macOS application bundle to work better on modern versions of macOS.
* The macOS version has a Java 11-compatible JRE bundled with the application (you do not need to have Java installed to run this version).
* Created a new application icon.

Version: 1.0.6 09-OCT-2020
* Fixed a bug with an underlying library (MRJAdapter) that wasn't compatible with recent versions of Java (Java 15 in particular).

Version 1.0.5	16-MAR-2017
* Fixed a bug introduced with the last update that prevented the program from reading OTIS table files with the extension "itd".

Version 1.0.4	13-MAR-2017
* Modified the OTIS table reader to ignore anything after the 30th column in most of the table header lines.  Some users were putting comments out there.
* Modified the CSV table reader to not write out blank lines in the header but instead to write out a single comma.  Recent versions of Excel simply skip the blank lines, messing up the format completely.
* Improved an error message output from the POST 2 table reader to better explain what really happened.
* Fixed a long-standing bug with the Windows menu getting out of sync with the open windows.

Version 1.0.3	6-SEP-2014
* Changed the default OTIS table file extension from "dat" to "itd".  Also fixed a problem where running ODIE would fail for certain numbers.

Version 1.0.2	10-MAY-2014
* Added the ability to load in tables passed to the program via arguments on the command line interface: java -jar jODIE.jar file1.itd file2.itd file3.dat.

Version 1.0.1	27-APR-2014
* Fixed a threading issue that could cause the program to randomly freeze up on some systems (especially Windows).
* Fixed a problem where a Java 7 class was being used in an otherwise Java 6 program.
* Updated to the latest version of JFreeChart (1.0.17).
* The program now requires Java 1.6 (Java 6) or later.

Version 1.0.0	27-NOV-2013
* Initial release of the jODIE program, based on TableReader version 1.13.0.


Legal notice:
jODIE -- The OTIS ODIE utility wrapper program.
Copyright (C) 2013-2026, Joseph A. Huwaldt <jhuwaldt@mac.com>

This program is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation; either version 3 of the License, or (at your option) any later version.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with this program; if not, see https://www.gnu.org/licenses/

Some of the code for this program is protected by the GNU Lesser General Public License, version 3 or later.  You can find a copy of this license included with the program and with the source code.

Some of the libraries used by this program have other licenses, such as the Apache License.  Copies are in the Licenses folder.

The source code for this program is available here:
https://github.com/JHuwaldt/jODIE

