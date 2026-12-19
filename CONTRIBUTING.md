# Contributing to QuietReader

QuietReader welcomes helpful contributions from readers and developers.

## Report an issue

Include the app version, Android version, WebView version, expected behavior, reproduction steps, and observed behavior. Screenshots may help, but redact personal information and reading content. If the issue is file-specific, provide a small original, public-domain, or otherwise shareable EPUB fixture rather than uploading a copyrighted book.

## Pull requests

1. Fork the public repository and create a focused branch.
2. Document your change and add or update tests where practical.
3. Build the APK and run the parser/interface tests from [the architecture guide](docs/ARCHITECTURE.md).
4. State which Android device or simulated environment was used.
5. Open a pull request describing the result and any limitations.

## Scope and style

- Preserve local, offline reading and user control.
- Use concise interface labels and accessible interactions.
- Avoid unnecessary runtime dependencies, telemetry, ads, accounts, and external network requests.
- Never commit signing keys, access tokens, local backups, or private test data.
- Keep pagination anchored to text positions when possible.

Security reports should follow [SECURITY.md](SECURITY.md).
