#!/bin/sh
./gradlew assembleDebug 
mv ~/AndroidStudioProjects/Vybz/app/build/outputs/apk/debug/app-debug.apk ~/Transferências && echo "all done\n"
