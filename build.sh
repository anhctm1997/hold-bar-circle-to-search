#!/bin/bash
# Build and sign without Gradle. Output: out/cuchi.apk
set -euo pipefail
cd "$(dirname "$0")"
SDK=~/Android/Sdk; BT=$SDK/build-tools/36.1.0; JAR=$SDK/platforms/android-36/android.jar
KS=key/cuchi.jks
rm -rf out; mkdir -p out key; chmod 700 key
if [ ! -f $KS ]; then
  head -c 24 /dev/urandom | base64 | tr -d '/+=' > key/pass; chmod 600 key/pass
  keytool -genkeypair -keystore $KS -storepass:file key/pass -alias cuchi -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=cuchi" 2>/dev/null
fi
build() { # name dir versionCode versionName
  local n=$1 d=$2 w=out/$1; mkdir -p $w/classes
  local res=(); if [ -d $d/res ]; then $BT/aapt2 compile --dir $d/res -o $w/res.zip; res=($w/res.zip); fi
  $BT/aapt2 link -I $JAR --manifest $d/AndroidManifest.xml --min-sdk-version 33 --target-sdk-version 34 --version-code $3 --version-name $4 -o $w/base.apk "${res[@]}"
  java -m jdk.compiler/com.sun.tools.javac.Main -nowarn -Xlint:-options -source 17 -target 17 -cp $JAR -d $w/classes $(find $d/src shared -name '*.java')
  $BT/d8 --release --min-api 33 --lib $JAR --output $w $(find $w/classes -name '*.class')
  python3 -I -c "import sys,zipfile;z=zipfile.ZipFile(sys.argv[1]+'/base.apk','a',zipfile.ZIP_DEFLATED);z.write(sys.argv[1]+'/classes.dex','classes.dex')" $w
  $BT/zipalign -f 4 $w/base.apk $w/aligned.apk
  $BT/apksigner sign --ks $KS --ks-pass file:key/pass --out out/$n.apk $w/aligned.apk 2>/dev/null
  $BT/apksigner verify out/$n.apk 2>/dev/null && ls -l out/$n.apk && $BT/aapt2 dump permissions out/$n.apk
}
build cuchi . 25 2.5
