# Japanese medication notebook import and tracking

## Goal

Import Japan's electronic medication notebook data, maintain a local history that distinguishes dispensing from confirmed use, and offer useful opt-in reminders without inferring dosing advice.

## Research

Japan's electronic お薬手帳 ecosystem supports pharmacy-issued QR codes. The JAHIS Electronic Medication Notebook Data Format Ver. 2.6 (September 2024) includes prescription medicine records (`201`), OTC medicine records (`3`), tagged CSV-style data, and split QR payloads. This is a data interchange format, not a QR capacity standard. JAHIS allows optional fields, so imported records must preserve distinctions between dispensing dates and OTC use dates and tolerate unavailable fields. Individual pharmacy/app support can vary.

Sources:

- [JAHIS standard listing](https://www.jahis.jp/standard/id=88)
- [JAHIS Electronic Medication Notebook Data Format Ver. 2.6 (PDF)](https://www.jahis.jp/files/user/04_JAHIS%20standard/24-104_JAHIS%20電子版お薬手帳データフォーマット仕様書Ver.2.6.pdf)
- [Google ML Kit Barcode reference](https://developers.google.com/android/reference/com/google/mlkit/vision/barcode/common/Barcode): `rawValue` is available for UTF-8; use `rawBytes` for other encodings.
- [Japan Ministry of Health: electronic medication notebooks](https://www.mhlw.go.jp/stf/seisakunitsuite/bunya/e-okusuritecho.html)
- [Japan Pharmaceutical Association eお薬手帳](https://www.nichiyaku.or.jp/e-okusuri3/)

## Implementation progress

The Android app imports JAHIS 2.6 prescription (`201`) and OTC (`3`) records, including OTC-only datasets, through Google Play services' code scanner. It assembles split parts in any order, rejects unsupported/incomplete data, and suppresses duplicate rescans. Records are stored locally and excluded from Android backup/device transfer. Use status begins unconfirmed and can be explicitly marked current or past. Optional daily reminders require user-entered start/end dates and times; they can be edited, paused, resumed, or stopped. Reminders use inexact Android alarms, are restored on reboot/time change, hide medicine names on the lock screen, and do not track doses or issue catch-up alerts. Imported directions are never used to create a schedule.

Unit tests cover representative prescription and OTC rows, Japanese text, optional dates, malformed OTC dates/creator codes, duplicate records, split assembly, Shift-JIS decoding, and reminder validation/eligibility. JAHIS permits ASCII or Shift-JIS text; the scanner's UTF-8 string is used when available, with strict Shift-JIS decoding from raw barcode bytes otherwise. No real pharmacy QR samples or device alarm-delivery test has been run.

### Health Connect interoperability decision

Defer Health Connect integration for now. Current Health Connect Medical Records uses FHIR resources (`Medication`, `MedicationRequest`, and `MedicationStatement`) rather than a simple medication record. It requires separate medical-data permissions and feature-availability checks; writing additionally requires a `MedicalDataSource` and valid FHIR resources. The official Android guide describes these APIs as experimental and notes that Play policy requirements are still developing. Mapping the JAHIS dispensing and OTC fields to FHIR would require decisions about provenance, patient/resource identity, and medication status that the QR data does not establish. The notebook therefore remains local and does not request medical-data permissions or export inferred medication status. Reconsider if there is a concrete interoperability use case and a validated mapping.

Sources:

- [Health Connect Medical Records overview](https://developer.android.com/health-and-fitness/health-connect/medical-records)
- [Medical Records data format](https://developer.android.com/health-and-fitness/health-connect/medical-records/data-format)
- [Read medical data](https://developer.android.com/health-and-fitness/health-connect/medical-records/read-data)
- [Write medical data](https://developer.android.com/health-and-fitness/health-connect/medical-records/write-data)

## Remaining work

- Verify representative payloads from multiple pharmacy apps and scanner behavior on actual devices; assess alternative import paths only if scanner coverage proves inadequate.
- Validate optional fields and encoding behavior against additional real-world payloads from pharmacy apps.
- Exercise Android reminder behavior under reboot, time-zone changes, notification denial, Doze, and app force-stop on device hardware.

## Acceptance criteria

- A user can import supported prescription or OTC JAHIS QR data, review it, and avoid duplicate journal entries on rescans.
- Prescription dispensing dates and OTC use dates remain distinct; source/creator information is retained when present.
- Current and past status is explicit user input; unknown status is never shown as current.
- Reminders are opt-in and created only from user-confirmed dates/times; users can edit, pause, resume, or stop them. Reminder limitations and notification behavior are explained.
- Unsupported or incomplete QR data fails clearly without silently losing or misrepresenting medication information.
- Medication history remains local by default and outside Android cloud backup/device transfer.
