# Quillpad Extra features

## Search

Open search and tap the filter button. Color, label, reminder and note type can be combined with a text query or used on their own. Clear filters from the same menu.

## Version history

Open a note and choose Version history from the overflow menu. Text and checklist snapshots are stored locally, at most 30 per note. Snapshots are spaced by at least 30 seconds during editing, with an additional snapshot when leaving the editor. Restoring a version preserves the note's current attachments, labels, color and other settings. Permanently deleting a note removes its history. History is local to the device and is not synchronized or included in note exports.

## Drawing and photo text

Choose Draw or annotate from the note menu to draw on a blank page or a photo. Saving adds a PNG attachment. Undo removes the most recent stroke.

Choose Extract text from photo to recognize an attached or selected image. Review and edit the result before adding it to the note. Recognition runs on the device using Tesseract and the bundled Dutch and English language data. No photo is sent to an OCR service. Recognition quality depends on image resolution and layout.

Language models come from tesseract-ocr/tessdata_fast, version 4.1.0, under Apache License 2.0. The license is in app/src/main/assets/tessdata/LICENSE. Tesseract4Android is an Apache-licensed dependency. Its native component licenses and attribution are bundled in app/src/main/assets/third-party.

## Home screen and reminders

The existing notes widget opens pinned notes and now offers New note and New checklist buttons. Reminder notifications include a ten-minute snooze action. Android notification permission and alarm scheduling settings affect delivery.

## Distribution checks

The Android build uses Tesseract4Android from JitPack. A successful local build does not establish F-Droid acceptance. Before submission, verify the dependency's reproducible source build, native library compatibility, licenses and F-Droid build logs. Device tests are still needed for drawing, OCR, widget interactions and notification delivery.
