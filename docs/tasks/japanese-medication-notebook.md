# Japanese medication notebook import and tracking

## Goal

Evaluate whether healthdroido can import Japan's electronic medication notebook data, display current and past medicines, and offer useful medication reminders.

## Research

Japan's electronic お薬手帳 ecosystem supports pharmacy-issued QR codes. The relevant data interchange format is the JAHIS Electronic Medication Notebook Data Format; JAHIS lists version 2.6 (September 2024). This is a medication-data format, not a fixed QR-code size or capacity standard. The specification describes tagged CSV-style records and supports splitting data across QR codes. Import therefore needs to handle multiple symbols and supported character encodings, rather than assuming one QR image contains the complete history. Individual apps and pharmacies may vary in support.

Sources:

- [JAHIS standard listing](https://www.jahis.jp/standard/id=88)
- [JAHIS Electronic Medication Notebook Data Format Ver. 2.6 (PDF)](https://www.jahis.jp/files/user/04_JAHIS%20standard/24-104_JAHIS%20電子版お薬手帳データフォーマット仕様書Ver.2.6.pdf)
- [Japan Ministry of Health: electronic medication notebooks](https://www.mhlw.go.jp/stf/seisakunitsuite/bunya/e-okusuritecho.html)
- [Japan Pharmaceutical Association eお薬手帳](https://www.nichiyaku.or.jp/e-okusuri3/)

## Implementation progress

The first increment scans JAHIS 2.6 QR data through Google Play services, assembles JAHIS data-level split parts, and stores parsed prescription records locally with duplicate-import protection. It deliberately does not infer current use or create reminders from free-text directions. OTC-only payloads, active-course confirmation, full patient details, and reminders remain future work.

## Implementation tasks

- Review the JAHIS specification in detail, including version detection, character encodings, multi-QR/split-record assembly, optional fields, and malformed or unsupported input behavior.
- Prototype importing representative pharmacy QR data; establish whether the Android camera/scanning approach can reliably capture all symbols and whether image/file import is needed.
- Map the available fields to a local medication journal, preserving source and dispensing dates. Distinguish current courses from historical records without inferring that a medicine is still being taken solely because it was dispensed recently.
- Evaluate manual confirmation/editing for ambiguous duration or dosage and make clear that imported records are not medical advice.
- Define reminder behavior only where dose schedule and course duration are known or explicitly entered by the user. Consider persistence, time zones, missed-dose behavior, notification permission, and stopping/pausing a course.
- Keep medication data local by default and determine whether Health Connect medication records are appropriate for interoperability, without making them a prerequisite for QR import.
- Test duplicate imports, repeated QR scans, out-of-order/incomplete split codes, unsupported versions, Japanese text, historical records, and reminder boundaries.

## Acceptance criteria

- A user can import supported JAHIS QR data, review the parsed result, and avoid duplicate journal entries on rescans.
- Current and past medicines are displayed with the dates and source information available in the imported record; unknown status is not presented as current.
- Reminders are opt-in and created only from a confirmed, sufficiently specified schedule; users can edit, pause, or stop them.
- Unsupported or incomplete QR data fails clearly without silently losing or misrepresenting medication information.
- Privacy, notification permission, and the limits of medication reminders are explained in the UI.
