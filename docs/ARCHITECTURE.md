# Architecture

## Dependency rule

```
androidApp / iosApp -> shared -> feature/* -> core/designsystem -> core/domain
                         |          └------> core/document ----> core/domain
                         └-----> core/data ---------------------> core/domain
```

- `core/domain` has no UI, database or platform code.
- Features never depend on each other or on `core/data`. `shared/App.kt` connects them.
- Each screen has a ViewModel that exposes one `StateFlow` of UI state. Rules live in use cases or `calc/`.

## Platform code

`commonMain` defines the interface and each platform implements it.

| Need | Interface | Android | iOS |
|---|---|---|---|
| Database file | `platformDatabaseModule` | app database folder | Application Support |
| PDF drawing | `PdfRenderer` | `PdfDocument` | `UIGraphicsPDFRenderer` |
| Sharing | `DocumentSharer` | WhatsApp or share intent, via `FileProvider` | share sheet |

## Decisions

1. **Money is whole paise and quantities have two decimals, both as `Long`.** Area is rounded to the two decimals
   printed on the document before it's multiplied, so a customer can check every line.
2. **Documents are snapshots.** Lines, rates and customer details are copied in. Changing an item never changes an
   old quote. An invoiced quotation can't be edited.
3. **Quotations and invoices have separate number series.** Invoice numbers never reset or repeat, and are assigned in
   the same transaction that stores the invoice and reduces stock.
4. **GST** is calculated per rate. Same state splits into CGST + SGST; different state codes in the two GSTINs use IGST.
   Without a GSTIN, no GST can be charged and the bill is titled "Invoice" rather than "Tax Invoice". Charges are taxed
   at 18%.
5. **Profit** is invoiced revenue before GST, minus item cost and minus charges. Transport and labour charges count as
   passed on at cost. Items without a cost rate trigger a notice, because profit is overstated until it's added.
6. **A PDF is a list of drawing commands** (`DocumentLayout`). The PDF and the on-screen preview draw the same list.
   The table (`TableLayout`) follows the material and the look (`DocumentStyle`) is the user's choice, so they combine.
7. **Lines and rules are JSON columns.** They're always read whole. Anything that needs querying gets its own column.
8. **Versions are pinned for Android Studio 2025.3.4**, which supports AGP up to 9.2. Compose 1.13 needs Android SDK
   37.1 and a newer AGP. Upgrade Android Studio, AGP and Compose together.

## How to add things

- **A trade:** add an entry to `core/data/.../StarterCatalog.kt`. No screen changes. Existing installs only get it
  through a database migration, because the catalogue is written once.
- **A unit:** add it to `MeasureUnit`.
- **A way of measuring:** add a `UnitRule` and `Measurement`, their cases in `LineCalculator.kt`, and an input in
  `SizesStep.kt`. The compiler points out most of the places.
- **A PDF look or table:** add a `DocumentStyle` or `TableLayout`.
- **A database change:** raise the version in `QuoteMateDatabase` and add a migration. Schemas are in
  `core/data/schemas`.

## Not built yet

Logins, cloud sync, staff roles, purchasing, credit notes and invoice cancellation, accounting exports, e-invoicing.
Sync belongs behind the repository interfaces in `core/domain`.

## Verification status (29 Dec 2026)

- **Android:** debug build run on an API 36 emulator through the full flow: profile, quote, PDF, invoice, payment, reports.
- **iOS:** domain and database tests pass on the simulator. The full app, its screens, PDF drawing and share sheet have
  **not been compiled or run yet**. Build the `iosApp` scheme in Xcode to check them.
