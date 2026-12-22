
name: Build THE SYSTEM ARIS APK

on:
  workflow_dispatch:
  push:
    branches:
      - main

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.9'

      - name: Inspect Android Manifest
        run: |
          echo "===== MANIFEST FILE ====="
          ls -l app/src/main/AndroidManifest.xml
          echo "===== MANIFEST CONTENT ====="
          cat -A app/src/main/AndroidManifest.xml
          echo "===== XML VALIDATION ====="
          python3 -c "import xml.etree.ElementTree as ET; ET.parse('app/src/main/AndroidManifest.xml'); print('XML IS VALID')"

      - name: Build debug APK
        run: gradle assembleDebug --stacktrace

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: the-system-aris-debug-apk
          path: app/build/outputs/apk/debug/app-debug.apk
          if-no-files-found: error
