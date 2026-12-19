# Privacy statement

QuietReader is built around the principle that private reading should remain private.

## Network access

The Android manifest does not request `android.permission.INTERNET`. The reading interface and EPUB resources are served locally by the app. The application does not operate a server, send analytics, provide an advertising SDK, request a login, or synchronize data to a QuietReader cloud service.

The `quietreader.local` resource URLs inside the WebView are intercepted and served locally. They are not a remote service.

## Data on your device

The app stores the following to support reading:

- Copies of EPUB files that you choose to add to your library.
- Book metadata, reading positions, bookmarks, annotations, and categories.
- Appearance settings and custom fonts you import.
- Temporary opened books and generated quote images in app cache.

Imported EPUB copies and reading state are kept in app-private Android storage. Android's app backup is disabled in the manifest; the app provides explicit local backup export instead. App-private storage is not equivalent to a guarantee against access on a compromised device.

## Permissions and user actions

QuietReader uses Android's document picker to import selected files and save backups or exported notes. It does not need unrestricted access to your filesystem.

When you tap **Share**, the text or generated quotation image is provided to the app you choose through Android's share sheet. When you select a destination for an exported ZIP or Markdown file, that destination may be a local folder, a cloud provider, or another app. Those services have their own privacy terms. QuietReader does not automatically upload your files.

## Deletes and backups

Removing a book deletes its private copy and associated library data; your original file remains unchanged. Uninstalling removes app-private data. User-created exports remain wherever you chose to save them.

ZIP backups are not encrypted by QuietReader. They can include your full reading library and annotations, so store and share them carefully.

## External software

Android, Android System WebView, the document picker, and user-selected applications are separate system components. Their behavior and policies are outside QuietReader's control.

## Security and limitations

This is an early-stage project, not a security-audited application. Publisher scripts, external links, and active content are intentionally restricted. Report possible security or privacy issues according to [SECURITY.md](SECURITY.md).
