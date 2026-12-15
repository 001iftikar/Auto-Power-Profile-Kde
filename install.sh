#!/usr/bin/env bash
programPath="$HOME/Iftikar/auto-power-profile-kde"
mkdir -p "$programPath"
./gradlew installDist
installDir="$(find build/install -type f -executable)"
cp installDir programPath/
