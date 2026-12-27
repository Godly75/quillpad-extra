# Keep archive import

Quillpad Extra imports a user-selected ZIP locally. No account connection is required.

## Import

1. Open **Settings → Import Keep**.
2. Select the ZIP. If the export is split into parts, import each part separately.
3. Choose **Update previous imports** to replace recognized imported fields or **Skip previous imports** to leave them unchanged.
4. Review the imported, updated, skipped and failed counts, along with missing attachments.

Updating uses the original archive fingerprint and recorded note identity. Local edits to imported fields are overwritten. Unmatched or trashed notes are left alone. If an attachment is missing during an update, existing attachments are retained.

Text, checklists, labels, dates, colors, pinned status and archived status are imported where present. Colors are mapped to the closest available app color. Checklist nesting is restored when the JSON contains child items or explicit indentation. Exports that omit this information leave those items at the top level.

The importer accepts ZIP archives up to 1 GiB and individual attachments up to 100 MiB. Reminders and collaborators are not imported.
