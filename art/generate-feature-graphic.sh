#!/bin/bash

echo "Generating feature graphics to ~/console-icons/console-feature-graphic.png..."
mkdir -p ~/console-icons/
rsvg-convert feature-graphic.svg > ~/console-icons/feature-graphic.png
