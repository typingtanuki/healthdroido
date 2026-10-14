# Japanese medication notebook import and tracking

## Goal

Import Japan's electronic medication notebook data, maintain a local history that distinguishes dispensing from confirmed use, and offer useful opt-in reminders without inferring dosing advice.

## Research

Japan's electronic お薬手帳 ecosystem supports pharmacy-issued QR codes. The JAHIS Electronic Medication Notebook Data Format Ver. 2.6 (September 2024) includes prescription medicine records (`201`), OTC medicine records (`3`), tagged CSV-style data, and split QR payloads. This is a data interchange format, not a QR capacity standard. JAHIS allows optional fields, so imported records must preserve distinctions between dispensing dates and OTC use dates and tolerate unavailable fields. Individual pharmacy/app support can vary.

Sources:

- [JAHIS standard listing](https://www.jahis.jp/standard/id=88)
- [JAHIS Electronic Medication Notebook Data Format Ver. 2.6 (PDF)](https://www.jahis.jp/files/user/04_JAHIS%20standard/24-104_JAHIS%20電子版お薬手帳データフォーマット仕様書Ver.2.6.pdf)
- [Japan Ministry of Health: electronic medication notebooks](https://www.mhlw.go.jp/stf/seisakunitsuite/bunya/e-okusuritecho.html)
- [Japan Pharmaceutical Association eお薬手帳](https://www.nichiyaku.or.jp/e-okusuri3/)

## Implementation progress

The Android app imports JAHIS 2.6 prescription (`201`) and OTC (`3`) records, including OTC-only datasets, through Google Play services' code scanner. It assembles split parts in any order, rejects unsupported/incomplete data, and suppresses duplicate rescans. Records are stored locally and excluded from Android backup/device transfer. Use status begins unconfirmed and can be explicitly marked current or past. Optional daily reminders require user-entered start/end dates and times; they can be edited, paused, resumed, or stopped. Reminders use inexact Android alarms, are restored on reboot/time change, hide medicine names on the lock screen, and do not track doses or issue catch-up alerts. Imported directions are never used to create a schedule.

Unit tests cover representative prescription and OTC rows, Japanese text, optional dates, malformed OTC dates/creator codes, duplicate records, split assembly, and reminder validation/eligibility. No real pharmacy QR samples or device alarm-delivery test has been run.

## Remaining work

- Verify representative payloads from multiple pharmacy apps and scanner behavior on actual devices; assess alternative import paths only if scanner coverage proves inadequate.
- Complete review of optional-field and character-encoding behavior against the JAHIS specification and additional real-world payloads.
- Evaluate Health Connect medication-record interoperability and decide whether it adds enough value to justify its API and permission scope; QR import remains independent.
- Exercise Android reminder behavior under reboot, time-zone changes, notification denial, Doze, and app force-stop on device hardware.

## Acceptance criteria

- A user can import supported prescription or OTC JAHIS QR data, review it, and avoid duplicate journal entries on rescans.
- Prescription dispensing dates and OTC use dates remain distinct; source/creator information is retained when present.
- Current and past status is explicit user input; unknown status is never shown as current.
- Reminders are opt-in and created only from user-confirmed dates/times; users can edit, pause, resume, or stop them. Reminder limitations and notification behavior are explained.
- Unsupported or incomplete QR data fails clearly without silently losing or misrepresenting medication information.
- Medication history remains local by default and outside Android cloud backup/device transfer.
