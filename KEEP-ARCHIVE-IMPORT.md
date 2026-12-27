# Keep archive import

Quillpad Extra can import a Keep archive ZIP locally. No account connection is required by the app.

## Export and import

1. Create a ZIP export of your notes using the source service's data export page.
2. If the export is split into several ZIP files, import each file separately.
3. In Quillpad Extra, open Settings and choose **Import Keep**.
4. Select the ZIP and confirm the import. Review the result for failed notes or missing attachments.

Text, checklists, labels, dates, colors, pinned and archived status are imported where present. Available attachments are copied into app storage. Trashed notes are skipped. Colors are mapped to the closest available Quillpad color.

Choose **Update previous imports** when selecting the same ZIP to replace source fields of recognized imports in place. Local edits to those fields are overwritten. Unmatched or trashed notes are left alone. If attachments are missing during an update, existing attachments are retained. The skip option leaves previous imports untouched.\n\nChecklist nesting is restored when the JSON contains child items or explicit indentation. Some exports omit this information, so those items remain at the top level. Colors are mapped to the closest available app color.\n\nThe importer accepts ZIP archives up to 1 GiB and individual attachments up to 100 MiB. Reminders and collaborators are not imported.
