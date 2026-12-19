# QuietReader

**Your books. Your pace. Your privacy.**

QuietReader is a lightweight, privacy-first EPUB reader for Android. The goal is simple: open a book, disappear into its pages, and pick up right where you left off. No advertising, no account, no tracking, no subscription, and no cloud service required.

This is the independent English-language edition of the [QuietReader project](https://github.com/quietbytesilence/QuietReader), designed for an international community. All reading controls, settings, and messages are in English. Books may be in any language supported by the device's text renderer.

## Why QuietReader?

- **Offline by design:** the Android application does not declare the INTERNET permission.
- **Local library:** imported EPUB copies, reading positions, notes, and bookmarks remain in app-private storage.
- **Distraction-free:** tap the center of the page to hide or reveal all reading controls. The display stays awake during reading by default; turn this off in reading settings if you prefer the system screen timeout.
- **Lightweight:** a small native Android shell and a local JavaScript/CSS reading engine; no third-party runtime libraries bundled in the APK.
- **Open development:** inspect the implementation, build the application yourself, report bugs, and contribute improvements.

## Features

| Reading | Personal library | Study and sharing |
| --- | --- | --- |
| EPUB 2/3 reflowable text | Local imports and Android Open with | 16 annotation colors |
| True-black AMOLED theme | Book covers and metadata | Highlight, underline, strikeout |
| White, sepia, gray, and custom colors | Collections, filtering, and sorting | Notes and page bookmarks |
| Custom fonts, sizes, margins, line/letter/word spacing | Resume by text location | Search and navigable table of contents |
| Tap, swipe, and optional volume-key page turns | Local ZIP backup/restore | Markdown annotation export |
| Whole-book page counter, e.g. 64 of 128 | Temporary read without adding to library | Share quote as text or PNG |

Page counts reflect the current screen and typography rather than a printed edition. The approximate count is marked with ≈ until the remaining sections have been measured.

## Interface preview

<table>
<tr><td align="center"><strong>Library</strong></td><td align="center"><strong>Distraction-free reading</strong></td><td align="center"><strong>Reading controls</strong></td></tr>
<tr>
<td><img src="docs/screenshots/library.png" alt="QuietReader library with a synthetic sample book" width="240"></td>
<td><img src="docs/screenshots/reading.png" alt="QuietReader AMOLED reading without controls" width="240"></td>
<td><img src="docs/screenshots/controls.png" alt="QuietReader reading controls and global page counter" width="240"></td>
</tr>
</table>

Previews from the simulated mobile interface using original fictional test text, not screenshots from an Android device.

## Installation

QuietReader requires **Android 8.0 (API 26) or newer** and an Android System WebView.

1. If a signed English APK is available under this repository's Releases, download it to your device. Alternatively, build your own APK from source.
2. Open the downloaded APK in your file manager. Android may prompt you to allow installation from that specific source.
3. Open **QuietReader English** and select an EPUB file without DRM.
4. Read, customize the appearance, and create a local backup before uninstalling or replacing the app.

The English edition uses package ID `app.quietreader.en`, allowing it to coexist with the original QuietReader. An update must be signed with the same key as the version already installed. For detailed setup and troubleshooting, see [Installation](docs/INSTALLATION.md).

## Read from source

Requires a JDK, Android SDK platform 35, Android Build Tools 34+, Bash, and ZIP.

```bash
git clone https://github.com/quietbytesilence/QuietReader-English.git
cd QuietReader-English

export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
export BUILD_TOOLS="$ANDROID_HOME/build-tools/34.0.0"

./build.sh
```

The build asks for a signing-key password. It creates a local signing key if one does not already exist and generates `../QuietReader-English.apk`. Keep that key private and back it up: it is required to install updates over your own build.

See [Build and architecture](docs/ARCHITECTURE.md) for technical information and tests.

## Privacy

No ads. No analytics SDK. No account. No app-operated backend. No app-level network permission.

Books, preferences, and notes are processed on-device. Exporting a backup or sharing a quotation is an explicit action performed through Android's document picker or share sheet. Other apps and storage providers may apply their own privacy practices.

Read the complete [Privacy statement](PRIVACY.md).

## Status and limitations

QuietReader is an early-stage project, not a production-certified reader. The EPUB parser and reading interface have automated tests, including global pagination, search, annotation persistence, and text-location resumption using simulated Android integration. Native Android installation, sharing, document-picker behavior, and accessibility still need real-device testing.

The current scope is reflowable EPUB 2/3 without DRM. Fixed-layout EPUB, PDF, MOBI, embedded scripts, publisher CSS, audio/video, and complex mathematics are not supported. Some tables and complex books may render imperfectly. See [Roadmap](docs/ROADMAP.md).

## Contributing

Bug reports, reproducible test cases, translations, accessibility improvements, and pull requests are welcome. Please read [Contributing](CONTRIBUTING.md) and [Security](SECURITY.md) first. Do not attach copyrighted books or private reading data to issues; use an original or public-domain minimal example.

Please keep contributions offline-first, lightweight, and free from analytics or advertising.

## License

QuietReader is open source under the [MIT License](LICENSE).

## Project links

- [Changelog](CHANGELOG.md)
- [Installation guide](docs/INSTALLATION.md)
- [Architecture and build](docs/ARCHITECTURE.md)
- [Privacy statement](PRIVACY.md)
- [Roadmap](docs/ROADMAP.md)
