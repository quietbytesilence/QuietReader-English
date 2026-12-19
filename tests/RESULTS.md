# Validation — English edition 0.2.1

Automatic validation covers EPUB metadata, spine, TOC anchors, Unicode, normalized paths; global pagination and chapter transitions, theme and font changes, text selection, annotation persistence, search, bookmark storage, and resume behavior.

The reader tests simulate native Android integration in Chromium. The parser is tested in a JVM using an original synthetic EPUB. The Android package is built and signature-verified separately. Real Android hardware validation remains outstanding.

- Keep-screen-on: the mocked native bridge records the default active flag, disabling/enabling the setting, and restoration of normal timeout upon leaving the reader. Native Android hardware idle-time validation is pending.
