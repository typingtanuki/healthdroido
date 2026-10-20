# Japanese medication notebook import and tracking

## Goal

Import Japan's electronic medication notebook data, maintain a local history that distinguishes dispensing from confirmed use, and offer useful opt-in reminders without inferring dosing advice.

## Research

Japan's electronic お薬手帳 ecosystem supports pharmacy-issued QR codes. JAHIS Ver. 2.4 (`JAHISTC07`) and Ver. 2.5/2.6 (`JAHISTC08`) use tagged CSV-style data, including prescription records (`201`) and OTC medicine records (`3`). This is a data interchange format, not a QR capacity standard. JAHIS allows optional fields, so imported records must preserve distinctions between dispensing dates and OTC use dates and tolerate unavailable fields. Individual pharmacy/app support can vary.

Sources:

- [JAHIS standard listing](https://www.jahis.jp/standard/id=88)
- [JAHIS Electronic Medication Notebook Data Format Ver. 2.4 (PDF)](https://www.jahis.jp/files/user/04_JAHIS%20standard/19-105_JAHIS%E9%9B%BB%E5%AD%90%E7%89%88%E3%81%8A%E8%96%AC%E6%89%8B%E5%B8%B3%E3%83%87%E3%83%BC%E3%82%BF%E3%83%95%E3%82%A9%E3%83%BC%E3%83%9E%E3%83%83%E3%83%88%E4%BB%95%E6%A7%98%E6%9B%B8Ver2.4.pdf)
- [JAHIS Electronic Medication Notebook Data Format Ver. 2.6 (PDF)](https://www.jahis.jp/files/user/04_JAHIS%20standard/24-104_JAHIS%20電子版お薬手帳データフォーマット仕様書Ver.2.6.pdf)
- [Japan Ministry of Health: electronic medication notebooks](https://www.mhlw.go.jp/stf/seisakunitsuite/bunya/e-okusuritecho.html)
- [Japan Pharmaceutical Association eお薬手帳](https://www.nichiyaku.or.jp/e-okusuri3/)

## Implementation progress

The Android app imports JAHIS `JAHISTC07` and `JAHISTC08` prescription (`201`) and OTC (`3`) records, including OTC-only datasets, through a custom CameraX preview and on-device ZXing QR decoder. It sorts visible symbols in reading order. C08 parts use their split-control records and can arrive in any order; C07 QR fragments are concatenated in printed order because splits can occur within a CSV record. Incomplete data is held for another scan; unsupported data is rejected, and duplicate rescans are suppressed. Records are stored locally and excluded from Android backup/device transfer. Use status begins unconfirmed and can be explicitly marked current or past. Optional daily reminders require user-entered start/end dates and times; they can be edited, paused, resumed, or stopped. Reminders use inexact Android alarms, are restored on reboot/time change, may be delivered up to 24 hours late under the documented recovery policy, and hide medicine names on the lock screen. Users can separately record and correct Taken, Skipped, or Unconfirmed status for scheduled occurrences in the Journal; reminder delivery never changes dose status. Imported directions are never used to create schedules or infer dose events.

Unit tests cover representative prescription and OTC rows, Japanese text, optional dates, malformed OTC dates/creator codes, duplicate records, C08 split assembly, C07 fragments split inside a CSV record, Shift-JIS decoding, and reminder validation/eligibility. JAHIS permits ASCII or Shift-JIS text; the decoder uses Shift-JIS as its default byte-mode character set and sorts multiple QR symbols by their printed position. The supplied QR photo was decoded offline; no photo fixture or personal data is kept in the repository. The live camera remains unverified on device hardware.

### Health Connect interoperability

The notebook has an opt-in, read-only loader for Health Connect `MedicationRequest` and `MedicationStatement` resources. It requests the separate medication-read permission, checks Medical Records feature availability, pages through FHIR resources, and displays source/status separately from local use status. Linked `Medication` resources are used for names but are not shown as treatment events. Loaded summaries stay in memory and are not copied to the local notebook or uploaded.

Writing JAHIS records to Health Connect remains deferred. Medical Records uses FHIR resources and separate permissions; writing also requires a `MedicalDataSource` and valid FHIR resources. The official Android guide notes feature availability and evolving Play policy requirements. A dispensing record alone does not establish a `MedicationRequest` or confirmed use, so automatic write-back and reminder creation remain out of scope until there is a validated mapping and explicit user need.

Sources:

- [Health Connect Medical Records overview](https://developer.android.com/health-and-fitness/health-connect/medical-records)
- [Medical Records data format](https://developer.android.com/health-and-fitness/health-connect/medical-records/data-format)
- [Read medical data](https://developer.android.com/health-and-fitness/health-connect/medical-records/read-data)
- [Write medical data](https://developer.android.com/health-and-fitness/health-connect/medical-records/write-data)

## Remaining work

- Verify read-only Medical Records loading with Health Connect test data on a device, including permission revocation, paging, and unsupported-feature states.
- Verify representative JAHIS payloads from multiple pharmacy apps and scanner behavior on actual devices; assess alternative import paths only if scanner coverage proves inadequate.
- Validate optional fields and encoding behavior against additional real-world payloads from pharmacy apps.
- Exercise Android reminder behavior under reboot, time-zone changes, notification denial, Doze, and app force-stop on device hardware. Confirm the documented late-delivery policy and that dose statuses remain user-entered.

## Acceptance criteria

- A user can import supported prescription or OTC JAHIS QR data, review it, and avoid duplicate journal entries on rescans.
- Prescription dispensing dates and OTC use dates remain distinct; source/creator information is retained when present.
- Current and past status is explicit user input; unknown status is never shown as current.
- Reminders are opt-in and created only from user-confirmed dates/times; users can edit, pause, resume, or stop them. Reminder limitations and notification behavior are explained.
- Unsupported or incomplete QR data fails clearly without silently losing or misrepresenting medication information.
- Medication history remains local by default and outside Android cloud backup/device transfer.
