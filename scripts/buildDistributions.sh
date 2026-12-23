#!/bin/sh
# Script used to collect together and archive the various distributions.

# The MacOS distribution can only be created on a MacOS platform
# but this can be commented out for running this on other platforms.
#
# The Source distribution is built from the committed files of this git
# repository (git archive HEAD), so commit your changes first.  It also needs
# the sibling ../MyJavaLib folder for the third party sources; comment that
# part out to run this script on a system without it.
#
# Each distribution includes FORTRAN/odie.f.  The odie executable is part of
# OTIS, which is export restricted, so it must never be put in any of them.
#
# The script can be run from any folder.  Its output goes in dist/ in the
# project folder, the parent of the folder holding this script.

cd "$(dirname "$0")/.." || exit 1

# Build the windows distribution.
DEST_FILE_PFX="jODIE_Windows"
DEST_DIR="dist/"$DEST_FILE_PFX
rm -rf $DEST_DIR &>/dev/null
mkdir $DEST_DIR
mkdir $DEST_DIR/Licenses
cp Licenses/*.* $DEST_DIR/Licenses/.
cp dist/jODIE.jar $DEST_DIR/.
cp FORTRAN/odie.f $DEST_DIR/.
cp README.txt $DEST_DIR/.
fold -s $DEST_DIR/README.txt > $DEST_DIR/tmp.txt
mv $DEST_DIR/tmp.txt $DEST_DIR/README.txt
mkdir $DEST_DIR/"Sample Data"
cp "Sample Data"/*.* $DEST_DIR/"Sample Data"/.
# The text files here have LF line endings; "zip -l" below converts them to DOS ones.
cd dist
rm $DEST_FILE_PFX.zip &>/dev/null
zip -9 -l -r $DEST_FILE_PFX $DEST_FILE_PFX
cd ..

# Build the Linux distribution.
DEST_FILE_PFX="jODIE_Linux_and_Others"
DEST_DIR="dist/"$DEST_FILE_PFX
rm -rf $DEST_DIR &>/dev/null
mkdir $DEST_DIR
mkdir $DEST_DIR/Licenses
cp Licenses/*.* $DEST_DIR/Licenses/.
cp dist/jODIE.jar $DEST_DIR/.
cp FORTRAN/odie.f $DEST_DIR/.
cp README.txt $DEST_DIR/.
cp -r dist/jODIE_Windows/Sample\ Data $DEST_DIR/Sample\ Data
tar -cvzf dist/$DEST_FILE_PFX.tgz -C dist $DEST_FILE_PFX

# Build the source code distribution.
DEST_FILE_PFX="jODIE_Source"
DEST_DIR="dist/"$DEST_FILE_PFX
rm -rf $DEST_DIR &>/dev/null
mkdir -p $DEST_DIR
git archive HEAD | tar -x -C $DEST_DIR
rm -f $DEST_DIR/.gitignore $DEST_DIR/.gitattributes
mkdir -p $DEST_DIR/dist
rm -rf $DEST_DIR/dist/"jODIE.app"
cp dist/jODIE.jar $DEST_DIR/dist/.
cp -r dist/"jODIE.app" $DEST_DIR/dist/.
mkdir $DEST_DIR/Third_Party
cp -r ../MyJavaLib/JARs/jscience-4.3 $DEST_DIR/Third_Party/.
rm -rf $DEST_DIR/Third_Party/jscience-4.3/api &>/dev/null
cp -r ../MyJavaLib/JARs/JSR-275_0.9.4_mod $DEST_DIR/Third_Party/.
cp -r ../MyJavaLib/NativeJavaApplicationStub $DEST_DIR/Third_Party/.
cp -r ../MyJavaLib/universal_jre-main $DEST_DIR/Third_Party/.
cp -r ../MyJavaLib/JarBundler-master $DEST_DIR/Third_Party/.
cd dist
rm $DEST_FILE_PFX.zip &>/dev/null
zip -9 -r $DEST_FILE_PFX $DEST_FILE_PFX
cd ..


# Build the MacOS distribution.
DEST_FILE_PFX="jODIE_MacOS"
DEST_DIR="dist/"$DEST_FILE_PFX
rm -rf $DEST_DIR dist/$DEST_FILE_PFX.dmg &>/dev/null
mkdir $DEST_DIR
mkdir $DEST_DIR/Licenses
cp Licenses/*.* $DEST_DIR/Licenses/.
cp -R dist/"jODIE.app" $DEST_DIR/"jODIE.app"
ln -s /Applications $DEST_DIR/Applications
cp FORTRAN/odie.f $DEST_DIR/.
cp README.txt $DEST_DIR/.
cp -r dist/jODIE_Windows/Sample\ Data $DEST_DIR/Sample\ Data
scripts/makeDmg.sh $DEST_DIR "jODIE" dist/$DEST_FILE_PFX.dmg "jODIE.app"
