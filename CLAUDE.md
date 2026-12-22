# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

jODIE is a Java 11 Swing desktop app that shows how OTIS interpolates function tables by running the Fortran utility ODIE (part of OTIS) and plotting its results against the table. It also views, edits and converts tables. It began as a copy of Table Reader (`../TableReader`), and fixes to the shared window code often apply to both. Version history is in `README.txt`.

## Build and run

Ant is the build system (`build.xml`; `nbproject/` and `nbbuild.xml` are only for NetBeans). If `LD`, `CC` or `CXX` are set, run Ant as `env -u LD -u CC -u CXX ant ...`.

```bash
ant compile   # javac into bin/
ant jar       # jars/jODIE.jar (all lib/*.jar are merged into it)
ant test      # JUnit 5 tests
ant           # jar + macOS app in dist/ (needs ../MyJavaLib/universal_jre-main)
```

- `buildDistributions.sh` assembles the Windows/Linux/Mac/source release archives. The source archive comes from `git archive HEAD`, so only committed files are included. The disk image's icon layout is set by `makeDmg.sh` through Finder, which needs a login session. The Windows zip gets DOS line endings from `zip -l`, so text files must be LF when it runs. The disk image's icon layout is set by `makeDmg.sh` through Finder, which needs a login session. The Windows zip gets DOS line endings from `zip -l`, so text files must be LF when it runs.
- `ant test`: `ODIEFormatTest` and `ODIERunnerTest` need no ODIE (the latter uses `FakeODIE`, a stand-in run through a shell script). `RealODIETest` is skipped unless `FORTRAN/odie` (or `-Dtest.odie=`) is an executable. `AppFixesTest` needs a display. There is no linter.
- Releases: the version is in `build.xml`, `resources/appStrings.properties` (`appVersion`, `appModDate`) and `README.txt`. Release tags (`vX.Y.Z`) are made at release time.

## The ODIE executable must never be committed

OTIS is export restricted. A locally built `FORTRAN/odie` may be present for testing; it is git-ignored. Only `FORTRAN/odie.f` (the modified, public domain source) belongs in the repository or in a release archive. Check `git ls-files FORTRAN` before pushing.

## Architecture

- `src/jODIE.java` parses the command line and starts `jahuwaldt.jodie.AppGUI` (an `MDIApplication`). `MainWindow` holds a table list and opens `TableViewWindow` and `TablePlotWindow`.
- `RunODIEThread` handles the progress bar and dialogs. `ODIERunner` holds the whole conversation with ODIE: it writes the tables to an OTIS file, answers ODIE's prompts through stdin/stdout, and reads the plot files.
- `OTISFit` reads and stores a table's curve fit, which is kept in the table's metadata (`CurveFitDegree_<name>`, `ChamferWidth_<name>`). Linear is the default.
- Tables are `jahuwaldt.js.tables.Float64Table`. File formats are listed in `resources/FTableReader.properties`. UI strings are in `resources/appStrings.properties` (`MessageFormat` strings, so double any apostrophe).

## ODIE's limits, which `ODIERunner` works around

- Breakpoints are sent as 10 character fields that must contain a `.`; Fortran's `1.5-5` exponent form is used when needed.
- Only the first 8 characters of a name are matched, and names starting with `quit`, `list` or `read` are commands, so tables are sent as `T001`, `T002`, ...
- Lines of the table file must stay under 132 columns.
- With more than about 3045 breakpoints in one variable ODIE silently writes no plot.
- Plot file results come in a fixed order (first variable fastest), and are placed by position.

## `src/jahuwaldt/**` is a synchronized copy of the shared library

Everything under `src/jahuwaldt/` except `jodie/` is a subset of `/Users/jhuwaldt/Programming/Java/jahuwaldt-java-lib` (its own git repository). Fix bugs in the library and copy the file here (the `synch-java-lib` skill; use `src/jahuwaldt` rather than `java/src`), never only one side.

## Version control

Git (`main`, GitHub `JHuwaldt/jODIE`), converted from Subversion with its history; each converted commit ends with `SVN-Revision: N`. Don't commit or push unless asked.
