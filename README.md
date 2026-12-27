# Quillpad Extra

Quillpad Extra is an independent, open-source Android notes app based on [Quillpad](https://github.com/quillpad/quillpad) and Quillnote. It adds flexible checklists and tools for capturing and organizing notes.

## Features

- Nested checklists with two levels, drag handles, inline checkboxes and configurable swipe actions
- Per-item colors and Markdown formatting, with undo and redo in the editor
- Markdown notes, search filters, labels, reminders and local version history
- Drawing and photo annotation, plus offline Dutch and English text recognition
- A quick-capture home screen widget, attachments, backups and optional Nextcloud synchronization

See the [checklist guide](NESTED-CHECKLISTS.md) for gesture and formatting details.

## Development in progress

Numbered checklist recognition, Markdown export for individual or all notes, and improved Nextcloud checklist imports are being developed locally.

## Build locally

Use JDK 21 and Android SDK Platform 37. On Windows run `gradlew.bat testDebugUnitTest assembleDebug`. Debug builds use a separate application ID and can coexist with upstream Quillpad.

## Distribution

The source is available in this repository. An official F-Droid listing has not been submitted or approved. See [distribution preparation](DISTRIBUTION.md) for the current status.

## License and attribution

This project retains the upstream GNU General Public License version 3 and the original copyright notices. See [LICENSE](LICENSE) and [upstream Quillpad](https://github.com/quillpad/quillpad) for attribution and history.
