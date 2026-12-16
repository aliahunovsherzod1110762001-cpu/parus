#!/bin/bash
# Сборка без Gradle: aapt + javac + dx + apksigner
set -e; export LC_ALL=C.UTF-8; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; cd "$(dirname "$0")"; [ -f key.env ] && . ./key.env; : "${PARUS_PASS:=changeit}"; J=/usr/lib/android-sdk/platforms/android-23/android.jar; B=build; rm -rf $B; mkdir -p $B/gen $B/stub $B/cls $B/dex
aapt package -f -m -J $B/gen -M AndroidManifest.xml -S res -A assets -I $J --custom-package app.parus -F $B/a.apk
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath $J -d $B/stub $(find stubs -name '*.java') 2>&1 | grep -v -i 'warning\|^Note' || true
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath $J:$B/stub -cp libs/exoplayer.jar -d $B/cls $(find src $B/gen -name '*.java') 2>&1 | grep -v 'warning' | grep -v '^Note' || true
test -f $B/cls/app/parus/SettingsActivity.class
dalvik-exchange --dex --min-sdk-version=28 --output=$B/dex/classes.dex $B/cls libs/exoplayer.jar
python3 patch.py $B/a.apk $B/dex/classes.dex $B/u.apk
zipalign -f 4 $B/u.apk $B/z.apk
[ -f parus.jks ] || keytool -genkeypair -keystore parus.jks -storepass "$PARUS_PASS" -keypass "$PARUS_PASS" -alias parus -keyalg RSA -keysize 3072 -validity 20000 -dname "CN=Parus"
apksigner sign --v1-signing-enabled true --v2-signing-enabled true --ks parus.jks --ks-pass pass:"$PARUS_PASS" --out $B/Parus.apk $B/z.apk && ls -l $B/Parus.apk
