# Keep archive import

Quillpad Extra can import a Keep archive ZIP locally. No account connection is required by the app.

## Export and import

1. Create a ZIP export of your notes using the source service's data export page.
2. If the export is split into several ZIP files, import each file separately.
3. In Quillpad Extra, open Settings and choose **Import Keep**.
4. Select the ZIP and confirm the import. Review the result for failed notes or missing attachments.

Text, checklists, labels, dates, colors, pinned and archived status are imported where present. Available attachments are copied into app storage. Trashed notes are skipped. Colors are mapped to the closest available Quillpad color.

The importer skips unchanged notes previously imported from the same archive path and JSON content. An edited note or a renamed archive entry can be imported again as a new note. Keep the original export until you have checked the results.

The importer accepts ZIP archives up to 1 GiB and individual attachments up to 100 MiB. Reminders and collaborators are not imported.
