<img src="art/IconAssets.iconset/icon_256.png" alt="jODIE icon" width="160">

# jODIE

jODIE shows how OTIS will interpolate a table of data. OTIS ("Optimal Trajectories by Implicit Simulation", a trajectory simulation and optimization program developed by NASA and Boeing) comes with a utility called ODIE that evaluates tables the way OTIS does. The results of its curve fits can be surprising, and ODIE is awkward to use by hand. jODIE runs ODIE for you and plots its results on top of your data.

- **Plot** a table together with ODIE's interpolation of it, including cross-plots of tables with many dimensions.
- **Choose the curve fit** for each independent variable (floor, linear, cubic, quintic or linear with chamfer) and see the effect. A variable with no fit specified is linear.
- **View and edit** table values and breakpoints.
- **Convert** tables to the OTIS format, and between the other formats listed below.

See [README.txt](README.txt) for the full revision history. The program's home page is [github.com/JHuwaldt/jODIE](https://github.com/JHuwaldt/jODIE).

## You need OTIS

jODIE is only useful if you have OTIS 4, which I can't distribute because it is restricted by US export regulations. ODIE must be **rebuilt with the modified [`FORTRAN/odie.f`](FORTRAN/odie.f)** supplied here: replace the `odie.f` that comes with OTIS with this one and recompile. ODIE itself is in the public domain. You can find out more about OTIS at [software.nasa.gov](https://software.nasa.gov/software/LEW-20403-1).

Tell jODIE where your `odie` executable is in its Preferences. If `odie` is on your search path, jODIE uses it without being told.

ODIE accepts no more than about 3000 breakpoints for one independent variable, so jODIE does not ask it for more.

## Supported formats

| Format | Extension | Read | Write |
| --- | --- | :---: | :---: |
| OTIS | `.itd` | ✓ | ✓ |
| CSV (specially organized) | `.csv` | ✓ | ✓ |
| FDA (Function Data Handling System ASCII) | `.fda` | ✓ | ✓ |
| POST | `.dat` | ✓ | ✓ |
| POST 2 | `.dat` | ✓ | ✓ |

The [Sample Data](Sample%20Data) folder has example files.

## Running

The macOS application has its own Java runtime, so Java does not need to be installed. On other systems, install Java 11 or later and double-click `jODIE.jar`, or run it from the command line:

```bash
java -jar jODIE.jar [file ...]
```

`-v` prints the version and `-h` the command line help.

### First run on macOS

macOS will block jODIE the first time you open it, because it was downloaded from the internet and does not have an Apple Developer ID signature. Drag the application from the disk image to your Applications folder, try to open it once and dismiss the warning, and then:

1. Open **System Settings**.
2. Open **Privacy & Security**.
3. Scroll down to **Security**.
4. Find the message saying that jODIE was prevented from running and click **Open Anyway**.

Alternatively, remove the quarantine flag that macOS puts on downloaded files by running this command in Terminal (adjust the path if you put the application somewhere else):

```bash
xattr -dr com.apple.quarantine "/Applications/jODIE.app"
```

## Building

You need a Java 11 or later JDK and [Apache Ant](https://ant.apache.org/). The required libraries are in `lib/`.

```bash
ant jar      # build jars/jODIE.jar
ant run-jar  # build and run the program
ant test     # run the JUnit 5 tests
```

The tests that run the real ODIE are skipped unless there is an executable at `FORTRAN/odie`, or one is named with `ant test -Dtest.odie=/path/to/odie`.

Running `ant` with no target also builds the macOS application in `dist/`. That works only on macOS, and it needs a Java runtime in `../MyJavaLib/universal_jre-main`, which is not part of this repository.

## Project layout

| Folder | Contents |
| --- | --- |
| `src/` | `jODIE.java`, which starts the program |
| `src/jahuwaldt/jodie/` | The application |
| `src/jahuwaldt/` (the rest) | Table, file format and Swing code, kept in step with the author's separate `jahuwaldt-java-lib` library |
| `FORTRAN/` | The modified ODIE source |
| `resources/` | User interface text, icon and the list of file formats |
| `test/`, `lib-test/` | Tests and the JUnit launcher |
| `Sample Data/` | Example table files |

## License

Copyright © 2013-2026 Joseph A. Huwaldt

jODIE is free software, licensed under the [GNU General Public License](Licenses/GPL_license_3.0.txt), version 3 or (at your option) any later version. It comes with no warranty.

Some source files are instead under the [GNU Lesser General Public License](Licenses/LesserGPL_license_3.0.txt), version 3 or later, or are in the public domain, as noted at the top of each file. The bundled third-party libraries have their own licenses; see the [Licenses](Licenses) folder.
