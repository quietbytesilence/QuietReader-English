# Architecture and building

## Runtime design

QuietReader uses the native Android platform and a local reading interface rather than shipping a framework or a third-party EPUB engine.

```text
File picker / Open with
         |
         v
MainActivity (Android, Java)
         |-- Epub.java: ZIP, OPF, metadata, spine, NAV/NCX
         |-- Private EPUB and JSON storage
         |-- Local backup and Markdown export
         |-- Android Canvas quote image + restricted content provider
         |
         v
Android System WebView (local resources only)
         |-- reader.js: sanitization, CSS column pagination, anchors
         |-- page count measurement, search, annotation UI
         '-- index.html + style.css
```

## Important paths

- `AndroidManifest.xml` — Android API levels, application ID and intents, private quote provider, and permission declarations.
- `src/app/quietreader/Epub.java` — EPUB metadata, path normalization, archive validation, spine, table of contents, and chapter decoding.
- `src/app/quietreader/MainActivity.java` — native lifecycle, import/export, local resource interception, persistent state, and image generation.
- `src/app/quietreader/QuoteProvider.java` — narrowly scoped read-only PNG sharing.
- `assets/reader.js` — text rendering and pagination, location-based bookmarks and annotations, reading preferences, and UI.
- `tests/` — synthetic EPUB fixture, parser test, and Chromium UI test with a mocked Android bridge.

## Pagination

Each chapter is rendered in CSS columns matching the reading area's width and height. Page turns scroll horizontally by one column. Text offsets and section indices are used to retain reading positions across visual changes.

The page counter measures other sections in an off-screen column layout in small increments. It yields between sections, uses estimated counts for unmeasured sections, and caches results by book and layout parameters. A changed layout triggers recalculation. This estimates the full book's reflowed page count rather than a publication's original print pagination.

## Build requirements

- Java JDK 17 or later (Java 8 bytecode target).
- Android SDK platform 35.
- Android SDK Build Tools 34 or later with aapt2, d8, zipalign, and apksigner.
- Bash, zip, and keytool.

```bash
export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
export BUILD_TOOLS="$ANDROID_HOME/build-tools/34.0.0"
./build.sh
```

The default output is `../QuietReader-English.apk`. Use `OUTPUT` to specify another path. The script supports `ECJ_JAR` as an alternative to javac. It builds resources, Java classes, DEX, aligns the APK, signs it, and verifies its signature.

For repeat builds, keep the same private signing key:

```bash
export KEYSTORE=/absolute/path/to/your-private-key.jks
export KEY_ALIAS=quietreader
./build.sh
```

Enter the signing password when prompted. Do not commit signing keys, passwords, APK signing configuration with secrets, or user data. If a signing key does not exist, the script creates a new local one. It will not be able to update an app installed with a different signer.

## Tests

### Synthetic EPUB

```bash
python3 tests/make-fixture.py
```

The generated sample is original, fictional content intended only for testing.

### EPUB parser

With org.json on your JVM classpath (for example, org.json:json:20240303), run:

```bash
mkdir -p build/testclasses
javac -encoding UTF-8 -cp /path/to/json.jar -d build/testclasses \
  src/app/quietreader/Epub.java tests/EpubTest.java
java -cp build/testclasses:/path/to/json.jar \
  app.quietreader.EpubTest tests/sample.epub
```

### Reader interface

With Node.js, Playwright, and Chrome/Chromium installed:

```bash
npm install --no-save playwright
CHROME_BIN=/path/to/chromium node tests/ui-test.js
```

The UI test mocks the Android bridge and checks pagination, themes, navigation, annotations, search, bookmark persistence, and resume behavior. It is not a substitute for device instrumentation.

See [test results](../tests/RESULTS.md) for the latest verification scope.
