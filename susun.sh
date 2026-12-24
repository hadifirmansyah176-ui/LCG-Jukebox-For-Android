#!/bin/bash
# Menyusun proyek Gradle dari file datar, dipanggil oleh build.yml
set -e
P=build-app
J=$P/app/src/main/java/com/musikH/lcgjukebox
R=$P/app/src/main/res/drawable
rm -rf $P
mkdir -p $J $R
cp MainActivity.java PlayerService.java $J/

# Gambar opsional: logo (logo.* atau download.jpg), vol_up, vol_down, ikon_timer
conv() {
  for e in png jpg jpeg PNG JPG JPEG webp; do
    if [ -f "$1.$e" ]; then
      convert "$1.$e[0]" -resize "$3^" -gravity center -extent "$3" "$R/$2.png"
      return 0
    fi
  done
  return 1
}
ICON=""
if conv logo ic_launcher 192x192 || conv download ic_launcher 192x192; then
  ICON='android:icon="@drawable/ic_launcher"'
fi
# ikon PNG transparan disalin apa adanya (tanpa diubah) agar tidak ada tepi putih
for n in vol_up vol_down ikon_timer; do
  if [ -f "$n.png" ]; then cp "$n.png" "$R/$n.png"; else conv "$n" "$n" 128x128 || true; fi
done

cat > $P/settings.gradle <<'EOF'
pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "LCGJukebox"
include ':app'
EOF

cat > $P/build.gradle <<'EOF'
plugins {
    id 'com.android.application' version '8.3.2' apply false
}
EOF

cat > $P/gradle.properties <<'EOF'
org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
EOF

cat > $P/app/build.gradle <<'EOF'
plugins {
    id 'com.android.application'
}
android {
    namespace 'com.musikH.lcgjukebox'
    compileSdk 34
    defaultConfig {
        applicationId 'com.musikH.lcgjukebox'
        minSdk 21
        targetSdk 34
        versionCode 20
        versionName '2.0'
    }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}
EOF

cat > $P/app/src/main/AndroidManifest.xml <<EOF
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"/>
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>
    <uses-permission android:name="android.permission.INTERNET"/>
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="28"/>
    <uses-permission android:name="android.permission.WAKE_LOCK"/>
    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"/>
    <uses-permission android:name="android.permission.RECORD_AUDIO"/>
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32"/>
    <uses-permission android:name="android.permission.READ_MEDIA_AUDIO"/>
    <application
        android:label="LCG Jukebox"
        $ICON
        android:allowBackup="false"
        android:theme="@android:style/Theme.Material.Light.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:launchMode="singleTop"
            android:screenOrientation="portrait">
            <intent-filter>
                <action android:name="android.intent.action.MAIN"/>
                <category android:name="android.intent.category.LAUNCHER"/>
            </intent-filter>
        </activity>
        <service
            android:name=".PlayerService"
            android:exported="false"
            android:foregroundServiceType="mediaPlayback"/>
    </application>
</manifest>
EOF
echo "Proyek tersusun di $P"
