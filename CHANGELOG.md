# Changelog

## @JavascriptInterface public void readMode(boolean mode,boolean hide,boolean volume,boolean keepScreenOn){
            runOnUiThread(()->{
                reading=mode;hidden=hide;volumeKeys=volume;
                // Keep the visible reading window awake without a wake lock or additional permission.
                if(mode&&keepScreenOn)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                applyImmersive();
            });
        } — 18 December 2026

- Keep the screen awake during visible reading, enabled by default with an optional setting.
- Restore the ordinary system screen timeout on leaving the reader or disabling the option; no wake-lock permission needed.


## 0.2.0 (English edition) — 18 December 2026

- Independent English-language edition, including all reader interface text, menus, and messages.
- Separate Android application ID and signing-key guidance.
- Whole-book pagination in the format `64 of 128`, with an explicit approximation indicator during background measurement.
- Recalculate pages when typography, spacing, margins, or viewport dimensions change.
- Keep page count and all controls hidden in distraction-free mode.
- Public-facing documentation covering setup, privacy, architecture, contribution guidelines, limitations, and future work.

## 0.1.0 — initial QuietReader implementation

- Local EPUB library, native Android import, reflowable pagination, and appearance customization.
- Annotations, bookmarks, search, table of contents, quote PNGs, and local backups.
