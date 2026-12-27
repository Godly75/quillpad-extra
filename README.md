# Quillpad Extra

A free, open-source Android notebook for notes, checklists and everyday ideas. Built on [Quillpad](https://github.com/quillpad/quillpad), Quillpad Extra adds flexible checklist editing, local capture tools and archive import.

## Features

- **Nested checklists** with two indentation levels, inline checkboxes, item colors, configurable swipe actions and undo/redo.
- **Group dragging** with compact child bars while moving a parent and its items together.
- **Markdown** formatting, numbered-list conversion and export for individual or multiple notes.
- **Search and organization** with labels, color, reminder and note-type filters, plus local version history.
- **Capture tools** for drawings, photo annotations and on-device text recognition.
- **Home screen widgets** with pinned notes first, list or two-column layouts, and quick access to notes.
- **Archive import** for notes, checklists, labels, colors, attachments and pinned or archived status. Previous imports can be updated from the same ZIP.
- **Nextcloud sync** for notes and checklists, with Markdown storage for nested items.

## Importing an archive

Open **Settings → Import Keep**, select the ZIP and choose **Update previous imports** to replace recognized imported fields. Local edits to those fields will be overwritten. Choose **Skip previous imports** to leave them unchanged.

The importer restores nesting when the archive contains hierarchy data. Some exports omit it, so those items remain at the top level. Colors are mapped to the closest available app color. See the [archive import guide](KEEP-ARCHIVE-IMPORT.md) for limits and details.

## Build from source

Install JDK 21 and Android SDK Platform 37. On Windows, run

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

For smaller ARM test APKs, see the [phone test build guide](PHONE-TEST-BUILDS.md). Test builds use a separate application ID and are intended for testing.

## Documentation

- [Checklist gestures and storage](NESTED-CHECKLISTS.md)
- [Feature details](KEEP-FEATURES.md)
- [Archive import](KEEP-ARCHIVE-IMPORT.md)
- [Distribution and F-Droid preparation](DISTRIBUTION.md)

An F-Droid listing has not yet been published.

## License and credits

Quillpad Extra is distributed under the GNU General Public License version 3. See [LICENSE](LICENSE). The original Quillpad and Quillnote credits and copyright notices are retained in the upstream project history.
