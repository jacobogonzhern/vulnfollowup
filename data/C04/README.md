# C04 — Test fixtures

These records are fictional and must only be used in a test environment. They are not real CVE disclosures, customer records or credentials.

## Sources and scope

- A01/A03 model: `240d7a3e1d1c7562187dcfa4c3693ee7e59963c5` (main).
- A06 contract: `f0511d79d05082c250e01f6df9537c53983655ac` (feature/A06-contrato-api, not merged when prepared).
- Contract location: `docs/api/openapi.yaml`. Recheck changes before A10 integration.

## Files and loading order

1. `proveedores.json`: array of three ProviderRequest objects. Create providers through the eventual provider API and retain each returned ID keyed by name.
2. `activos.json`: five asset fixtures. `providerName` is a fixture reference, not an AssetRequest field. Replace it with `providerId` using the actual IDs returned in step 1. Do not assume IDs 1, 2 or 3. Omit providerName from the HTTP request.
3. `vulnerabilidades-validas.json`: exactly 25 ImportRecord objects, passed as an array to the future multipart import endpoint `/api/imports`. References use exact asset names. Includes all five severity bands, four statuses and N:M relationships.
4. `vulnerabilidades-con-errores.json`: same 25-record batch with three deliberate errors. `errores-esperados.json` identifies them by 1-based record number and identifier.

All assessments use CVSS Base 3.1, unchanged scope. The fixtures do not cover CVSS 4.0 validation. Dates are fixed for reproducibility: provider review scenarios use 2026-11-04 as the reference date; their results will change if evaluated at another date.

## Local checks

Run from the repository root with Python 3.10+ (standard library only):

```text
python data/C04/validar_datos.py
```

Expected: PASS, 25 valid records with no errors; errors in records 7 (severity), 15 (score), 22 (unknown asset). The check recomputes the Base 3.1 scores used by these fixtures. This small fixture checker does not implement backend task A08 or importer A10.

## Integration checks pending A10

Use a disposable test database and an authorised ADMIN user. Create providers and assets first. Import the valid batch: expect COMPLETADA and 25 records. Recreate the same initial test state before importing the negative batch, so duplicate identifiers cannot hide the intended errors. Expect FALLIDA with record diagnostics and no new vulnerabilities from that batch. Compare before/after counts and identifiers to demonstrate rollback. Never clear a shared database for this check.

The local validation report is in `docs/evidencias/C04/validacion-local.json`. No backend import or rollback has been executed yet.

## Decisions

He usado JSON frente a CSV porque A06 define un array de ImportRecord y permite expresar directamente assetNames y references. He utilizado identificadores internos VFU para no inventar datos de CVE reales. He separado las referencias de proveedores por nombre de los IDs de la API para que el lote no dependa del orden de autoincremento. Mantengo fechas fijas para poder reproducir los escenarios.

Equation reference: https://www.first.org/cvss/v3.1/specification-document (Base metrics, S:U).
