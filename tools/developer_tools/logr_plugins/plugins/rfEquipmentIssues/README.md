# RF equipment issues POC

This plugin keeps the standard BELY logbook list and uses **Add** to open an RF issue form. The four-level equipment catalog comes from the RF mockup and is maintained in `java/RfEquipmentCatalog.java`.

## Development setup

1. From the repository root, run `source setup.sh`, `make test-plugins`, and `make deploy-cdb-plugin-dev`. Choose the default storage directory and select `rfEquipmentIssues`.
2. Rebuild and deploy the development portal with `make deploy-web-portal-dev`, or use Clean and Build and redeploy in NetBeans.
3. As an administrator, record the previous **Custom List** value on a disposable leaf logbook type, then set it to `plugin:rfEquipmentIssues`. Open that type from the menu or its canonical `list?et=<id>` link and click **Add**.

## What BELY saves

Each submission creates a standard log document in the selected logbook type. Its title contains the equipment path and a short unique suffix. The document starts with one Markdown entry recording the equipment path, status, urgency, and description. The description is literal text (up to 8,000 characters). BELY uses the signed-in author and normal owner defaults. The plugin does not copy the logbook's document template or assign a BELY System. Add attachments after saving using BELY's normal entry tools.

The first valid submission creates the internal Logbook property type `RF Equipment Issue Metadata` if needed. Each new RF issue stores one property whose value is the equipment path and whose metadata keys are **Status**, **Urgency**, **Sector**, **Cavity**, **Group**, and **Equipment**. Subsequent submissions reuse the type. An incompatible type with the reserved name causes an error rather than being overwritten. BELY hides internal properties from the stock document’s **Properties** panel and editor. Existing issues are not backfilled.

On the stock document view, documents of an assigned type show an **RF Equipment Issue** panel above the entries with the saved **Equipment path** (the property value), **Status**, and **Urgency**. It is read-only and comes from `xhtml/itemDetailsViewSections/logbookSections.xhtml` via the plugin document view section hook. Documents without the RF property, and documents of other types, show no panel.

Once the type exists, the RF list shows **Status** and **Urgency** as display-only columns in the standard table. The cells come from the saved property, not the Markdown entry. The four equipment fields are still stored but do not get their own columns. Issues without metadata show blank cells. Stock filters, other lists, and saved display settings are unchanged.

## Verify and clean up

- Submit a valid issue and confirm BELY opens the saved document with the expected author, owner, logbook type, and one entry. Verify multiline text with Markdown or HTML characters renders literally. Reload the document, then confirm it appears in the logbook list. Report the same equipment again and confirm a distinct document is created.
- In a disposable database, verify that visiting the form or submitting an invalid issue does not create the property type. After submitting as a regular user, use a read-only DB check to confirm one `property_type` row, six `property_type_metadata` definitions, and one linked `property_value` with six `property_metadata` values on the new document. Compare them with the submitted values. Submit again and confirm the second document reuses the same type.
- Confirm a missing selection or blank description cannot save. Check that an invalid or unassigned `et` cannot open the form, that removing the assignment prevents saving an already-open form, and that two assigned types opened in separate tabs save to their own types.
- Verify that the RF list opens without RF columns before the property type exists. After the first valid submission, reopen the RF list and check that Status and Urgency are the only RF metadata columns, including blank cells on any older issue. Confirm **Add** and document links still work, and check an unrelated list in the same session for unchanged columns and settings.
- Open a new issue and confirm the RF panel above the entries matches the form and the list's Status and Urgency. Open an older issue without metadata and a document of an unassigned type; neither shows the panel. Entry add/reply, Previous/Next, and Back to List still work.
- Remove the test documents and restore the previous **Custom List** value. To uninstall, run `./tools/developer_tools/logr_plugins/remove_plugin.py`, select `rfEquipmentIssues`, and rebuild and redeploy the portal. Removing the plugin does not remove existing log documents or the RF property type.
