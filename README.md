# Quillpad Extra

Quillpad Extra is a free, open-source Android app for notes, checklists and everyday ideas. Built on Quillpad, it combines a familiar card-based notebook with tools for organizing tasks and keeping your notes under your control.

## What you can do

- **Organize checklists** with two levels of indentation, drag handles, inline checkboxes and configurable swipe actions.
- **Format notes** with Markdown, per-item colors, and undo and redo controls.
- **Capture ideas** with drawings, photo annotations, offline Dutch and English text recognition, and a home screen quick-capture widget.
- **Find and revisit notes** using labels, color and type filters, reminders and local version history.
- **Move your notes** with Markdown export for one, selected or all notes, and optional Nextcloud synchronization.

Numbered lists can be recognized as nested checklist items. Checklists are stored as Markdown when synchronized with Nextcloud.

## Getting started

Install a test APK from the project's releases when one is available, or build the app from source. Test builds use a separate application ID so they can coexist with the original Quillpad.

The [checklist guide](NESTED-CHECKLISTS.md) explains gestures and formatting. The [distribution notes](DISTRIBUTION.md) describe the current F-Droid preparation. An F-Droid listing has not been published.

## Build from source

Install JDK 21 and Android SDK Platform 37. On Windows, run `gradlew.bat testDebugUnitTest assembleDebug`. See [phone test builds](PHONE-TEST-BUILDS.md) for smaller ARM test APKs.

## License and credits

Quillpad Extra is a fork of [Quillpad](https://github.com/quillpad/quillpad), which builds on Quillnote. The project is distributed under the GNU General Public License version 3. See [LICENSE](LICENSE) and the upstream repository for original copyright notices and project history.
