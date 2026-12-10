#!/bin/sh
set -e -u

echo "Generating ~/console-icons/ic_launcher.png..."
mkdir -p ~/console-icons/

vector2svg ../app/src/main/res/drawable/ic_launcher.xml ~/console-icons/ic_launcher.svg

sed -i "" 's/viewBox="0 0 108 108"/viewBox="18 18 72 72"/' ~/console-icons/ic_launcher.svg

SIZE=512
rsvg-convert \
	-w $SIZE \
	-h $SIZE \
	-o ~/console-icons/ic_launcher_$SIZE.png \
	~/console-icons/ic_launcher.svg

rsvg-convert \
	-b black \
	-w $SIZE \
	-h $SIZE \
	-o ~/console-icons/ic_launcher_square_$SIZE.png \
	~/console-icons/ic_launcher.svg
