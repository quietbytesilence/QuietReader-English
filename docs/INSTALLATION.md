# Installation and first use

## Supported devices

- Android 8.0 (API 26) or later.
- A working Android System WebView. Keep the system WebView updated using your normal Android update settings.
- EPUB 2 or 3 reflowable books without DRM.

## Install an APK

If a release APK has been made available, download the English edition from the project's Releases page. A tagged source version alone is not an APK; if no binary is attached, follow the build instructions below.

1. Verify that the download came from the project repository or another source you trust.
2. Open the APK with Android's package installer.
3. If Android asks, allow installation from the specific file manager or browser you use. You can revoke that permission after installation.
4. Locate **QuietReader English** in your launcher and start it.

You can also build the application locally from the repository using the instructions in [Architecture and build](ARCHITECTURE.md).

The original Portuguese edition and the English edition have separate application IDs and private libraries. Installing the English edition does not overwrite the other edition. An update to the same edition must be signed with the same key as the installed version. Do not uninstall solely to force an update; export a backup first.

## Import a book

- In QuietReader, select **Import**, then choose an EPUB from the Android document picker.
- Or select **Open with → QuietReader English** from a compatible file manager.
- Choose **Add to library** to keep a private EPUB copy or **Just open** for temporary reading.
- When an EPUB is already in the library, QuietReader identifies the same file by its SHA-256 digest.

## Read and navigate

| Action | Result |
| --- | --- |
| Tap the left edge | Previous page |
| Tap the right edge | Next page |
| Tap the center | Show or hide all controls |
| Swipe horizontally | Turn pages, if enabled |
| Long-press text | Select a passage |
| Open Contents | Navigate to a section |
| Open Annotations | View passages, notes, and bookmarks |
| Open Settings | Change appearance and gestures |

The whole-book page display (for example, 64 of 128) changes when the layout changes. The ≈ symbol means the current total is provisional.

## Keep the screen on

By default, the screen stays on while the reading window is visible, even if you take a long time to read a page. Turn off **Keep screen on while reading** in Reading settings to use the normal Android screen timeout. Leaving the reader or sending the app to the background restores normal screen timeout behavior. You can still lock the phone manually. Keeping the display on longer uses battery.

## Backup and restore

From the library's Settings, choose **Create ZIP backup** and save the archive to a location you control. It includes the imported books, annotations, preferences, and imported fonts. The backup is not encrypted by QuietReader; protect it as you would your private books and notes. **Restore ZIP backup** adds missing books and restores preferences, preserving existing entries.

Uninstalling the application removes its private library and reading data. Keep your original EPUB files and a verified backup.

## Troubleshooting

- If a book is missing from Open with, use the in-app importer instead.
- If installation reports an incompatible signature, do not erase your library. Export a backup and find a build signed with the same key.
- If pagination changes, check font size, spacing, margins, screen dimensions, and whether the full-book count is still being measured.
- For unsupported DRM or fixed-layout files, choose a compatible DRM-free reflowable EPUB.
- For bugs, provide Android and WebView versions, app version, reproduction steps, and a minimal shareable EPUB rather than personal reading files.
