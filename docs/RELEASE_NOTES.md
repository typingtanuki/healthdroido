# Release notes

Changes are listed chronologically, oldest first. No release tags are present in the available Git history, so entries are grouped by commit date rather than release. The history available in this checkout begins on 2026-10-09.

## 2026-10-09

- Bootstrapped the project.

## 2026-10-10

- Set up the Android app with the Compose Multiplatform stack.
- Added independent Health Connect widgets and permission guidance.
- Improved the dashboard UI, widget coverage, histogram scaling and average lines, and dark-theme readability.

## 2026-10-11

- Added derived health summaries and project documentation.
- Added activity tracking and controls to review detected activities.
- Added source and freshness details for health readings, plus tracking-health and data-deletion controls.
- Added time and elevation details for detected activities.
- Added selectable trend time ranges and indicators for potentially overlapping readings.
- Clarified Health Connect and missing-data states; refreshed the roadmap.

## 2026-10-12

- Added configurable daily step targets.
- Paginated Health Connect records and clarified history limits.
- Added a higher-frequency location mode for workouts.
- Added full editing and manual entry for detected activities.

## 2026-10-13

- Prevented deleted detected activities from reappearing.
- Removed the unimplemented iOS target and added a Linux desktop UI shell.
- Added persistent per-widget visibility controls and one-tap hiding for empty widgets.
- Added thin gold borders around dashboard widgets.
- Steps histograms now color values below the daily target gold and the excess green.
- Added Health Connect RMSSD heart-rate variability readings and daily trends.
- Defined a personal-baseline recovery design that avoids a synthetic Body Battery score.
- Added recorded sleep-stage durations to the latest sleep widget.
- Added opt-in hourly weather and pressure context to tracked activities.
- Added Health Connect activity-intensity totals when supported and separately granted.
- Added recent Health Connect workout sessions with available non-overlapping distance and energy details.
- Added separate HRV, resting heart-rate, and sleep comparisons against personal baselines, with explicit windows and sample coverage.
- Added a Weather tab with current conditions and 24-hour temperature and pressure widgets.
- Sleep totals and averages now count overlapping Health Connect session time only once.
- Pending weather requests can no longer restore samples after weather data is cleared.
- Weather trends now scale to observed values, including below-zero temperatures and small pressure changes.
- Added subtle weather-condition and measurement symbols to weather widget backgrounds.

## 2026-10-14

- Added a seven-day activity overview aligning daily steps and optional Health Connect intensity minutes with separate coverage.
- Added sleep timing consistency using local bedtime/wake-time variation across recorded nights.
- Added weekly Health Connect workout counts and overlap-safe duration totals, separate from detected activities.
- Added an exercise-and-next-sleep view using local session-start dates, without causal interpretation.
- Added a Personal trends card reusing the existing personal baseline, sleep, and weekly workout comparisons without a composite score.
- Fixed Health Connect widget loading by using a local-date range for daily period aggregation; refresh failures now include diagnostic logs.
- Refined dashboard surfaces, gold contrast, scrollable pill navigation, chart guides, widget details, empty-vitals grouping, and action-button colors.
- Expanded the Personal trends card into a full-width summary with independent values and coverage for HRV, resting heart rate, sleep, and workouts.
- Added an opt-in exploratory weather-and-sleep comparison with timestamp matching and minimum coverage safeguards.
- Added a 90-day weight trend using actual measurement timestamps, source details, and blank gaps for unmeasured dates.
- Added timestamp-matched weather and pressure details to recent Health Connect workouts when samples fall within the workout interval.
- Added optional editable notes to local detected and manual activities, excluded from Android backup and device transfer.
- History charts show date endpoints and identify missing readings.
- Grouped Detected tab content under Tracking, Weather, Privacy and data, and Activities headings.
- Dashboard widgets open a detail dialog with supporting context and an enlarged history chart.
- Standardized widget detail presentation around the existing title, value, supporting context, and history order.
- Dashboard widget titles can wrap to two lines while retaining the established two-column card grid.
- Clarified widget labels for permission-needed, no-record, and unsupported states; retained contextual permission actions.
- Reviewed dashboard card content and kept chart, summary, and provenance details where each adds distinct context.
- History details now show known per-interval sources for record-based vitals and disclose when aggregate histories cannot attribute sources.
- Grouped widget visibility switches by dashboard category in Settings.
- Added local JAHIS 2.6 prescription and OTC QR import with an on-device CameraX/ZXing scanner that captures multiple visible parts, supports Shift-JIS, and avoids automatic zoom.
- Added explicit current/past medication status and opt-in reminders from user-entered dates and times, with pause/edit/stop controls and lock-screen-private notifications.
- Added JAHISTC07 import with printed-order reassembly for QR fragments split inside CSV records.
- Added opt-in read-only loading of Health Connect medication requests and statements, with source and FHIR status kept separate from local use status.
- Added an off-by-default Wellness media-listening tracker using active media metadata, with local daily duration and creator summaries.
- Organized Android Settings into focused Permissions, Targets, Widgets, Tracking, and Weather pages.
- Renamed Detected to Movement and displayed read-only Health Connect workouts separately from on-device activities.
- Wellness notification counts now exclude notifications ranked as ambient/silent.
- Activity detection now rechecks the location buffer on every accepted fix instead of throttling analysis to hourly.
- Moved the optional active-media tracking switch to Settings → Permissions.
- Added a conditional Review tab for substantial, well-covered personal sleep and HRV changes, with links to their supporting widgets.

## 2026-10-15

- Made tracking status reflect successful service startup and recovery.
- Reduced repeated activity-detection work and made detection/point matching scans more efficient.
- Preserved valid local activity and weather records when stored JSON contains malformed entries.
- Medication reminders can now be delivered up to 24 hours late when still within the configured course dates.
- Reboot and time-change recovery now delivers eligible missed medication reminders once before restoring future alarms.
- Excluded local Wellness notification history from Android cloud backup and device transfer.
- Centralized location and camera permission status and actions in Settings → Permissions.
- Added left/right swipe navigation between Settings subpages.
- Added activity detail dialogs with available local speed and altitude graphs.
- Added a week-paged health journal with local-time day parts, available Health Connect and on-device data, and scheduled medication entries.
- Journal metric values now open the matching existing detail popup in place without leaving the selected week.
- Expanded journal sections with sleep duration, HRV, activity intensity, and average weather measurements; future dates are faded and day-part labels are vertical.

## 2026-10-16

- Added hourly gold min/average/max sparklines beneath journal metrics, with gaps for missing data.
- Improved activity detection with uncertainty-aware movement filtering and support for location fixes up to ±150 m accuracy.
- Merged journal day-parts into daily cards and extended metric sparklines across each local calendar day.
- Made step and floor journal sparklines cumulative, carrying values across missing hourly bins.

## 2026-10-17

- Decoupled hourly weather collection from activity detection, allowing it to run independently with a lower-frequency location service and a more tolerant location-accuracy limit.
- Moved activity-detection and weather opt-in switches to Settings → Permissions; workout controls remain in Tracking.
- Made tab selections scroll into view, changed selected chips to gold, and added gold/black frames to buttons and dashboard widgets.
- Preserved the dashboard instance across device orientation changes to avoid resetting its state and reloading all data.
- Invalidated in-flight weather requests on every opt-in change and rejected repeated Health Connect medication page tokens.
- Added regression tests for weather-request invalidation and medication reminder delivery gates.
- Added a Morning overview page for last sleep, latest available readings, and collected current weather.
- Updated the Morning overview to show previous-night hourly vital sparklines instead of the latest readings.
- Added a Tonight overview for day-to-date steps and Wellness totals, hourly vital sparklines, and separately attributed workouts and on-device activities.
- Updated weather widgets immediately when background collection stores a new sample.

## 2026-10-18

- Added an optional coverage-aware screen-time and sleep comparison to the Wellness tab.
- Added an editable local daily context log to Journal with explicit Yes, No, and Not recorded responses and a clear-all control.
- Added side-by-side nearby same-type health-source readings in direct metric and sleep details, with timestamps, units, and conversion notes.

## 2026-10-19

- Reworked the Android and desktop UI and medication QR scanner to use the requested blue, navy, amber, and orange palette.
- Added chronological, source-attributed blood pressure and glucose histories to Vitals details, with explicit no-reading dates and selectable 7-, 14-, or 30-day windows.
- Added user-entered Taken, Skipped, and Unconfirmed medication dose statuses to scheduled Journal occurrences and the Tonight overview; reminder delivery never infers dose status.

## 2026-10-20

- Restarted opted-in location and weather tracking when the app returns to the foreground after a service stop.
- Added bounded retries for transient Open-Meteo request failures and kept the latest successful weather conditions visible when a later attempt fails.
- Added the time until Android's next reported alarm-clock event to Tonight, clearly separated from predicted sleep duration or alarm audibility.
- Added per-day RMSSD minimum, mean, and maximum to the HRV history for selected completed-date windows, with daily mean markers and missing-date gaps.

## 2026-10-21

- Added opt-in, periodic Health Connect checks for daily step targets and a once-per-local-day notification, with background-read permission handling and documented Android scheduling limits.
- Corrected Wellness notification counts to count each active notification once, excluding repeated updates, ongoing notifications, and below-default-importance posts.
- Added a private, backup-excluded dashboard cache so previous widget values and charts remain visible with refresh indicators while Health Connect data reloads.
- Reduced walk-to-run/cycle misclassification by basing activity type on conservative median interval speed instead of total-track average speed.

## 2026-10-23

- Replaced the crowded top chip strip with bottom navigation for Overview, Activity, Sleep, Vitals, and More; Overview switches between Morning and Tonight.
- Reduced dashboard card borders, moved chart explanations into tappable details, and improved secondary-text contrast and chart-date wording.

## 2026-10-24

- Added opt-in, source-separated seven-day Health Connect hydration, nutrition, and mindfulness summaries with explicit logged-data and provider-support limits.
- Added source-matched workout speed and running-cadence comparisons with optional Health Connect permissions and session-coverage safeguards.
- Added an exploratory, coverage-aware comparison of next-night sleep after dates with a recorded workout session and dates with no returned session; no-session dates are not labeled as confirmed rest days.
- Added a coverage-aware exploratory comparison of sleep duration with next-morning HRV and resting heart rate.
- Added source-attributed Health Connect VO₂ max trends, showing 30 dates by default and 90 dates with older-history access.
- Expanded the private one-year SQLite history cache to current Health Connect daily metrics and dated body/workout comparison inputs; sync still refreshes today and yesterday once per local date and preserves older dates on failed reads.
- Added 90-day body-fat and lean-mass history charts with source/gap visibility, plus same-type/same-source workout power and cycling-cadence comparisons.
- Added paired-date and date-range context to the exploratory Sleep-page comparison, which retains minimum per-group coverage and makes no causal claim.

## 2026-10-26

- Added regression coverage confirming an eligible missed medication reminder remains recoverable through the enabled-notification posting gate.
- Kept valid medication records visible when another stored record is malformed, and blocked notebook writes that would discard malformed records.
- Cleared enabled, running, and workout tracking state when location-service startup fails, including when Android rejects the foreground-service start.
- Step-target notifications now check the foreground Health Connect sync as well as periodic background checks, and still post at most once per local day.
- Updated Kotlin, Compose Multiplatform, Android Gradle Plugin, Gradle, org.json, and ZXing to current stable releases; other declared direct libraries were already current.

## 2026-10-27

- Persisted detected-activity records and their handled location points in one SharedPreferences transaction, so process interruption cannot strand handled points without the corresponding activities.
- Overnight vital summaries now select evening and morning bins by local clock time, including 23- and 25-hour DST days.
- Added separate square oxygen-saturation arc and sleep-duration ring widgets, with current values below their meters and accessible meter descriptions.
- Standardized widget cards with one-line titles, top-right information buttons, and value placement suited to plain metrics, histories, lists, and meters; contextual comments now appear in details.
- Standardized duration displays to hours and minutes, or minutes and seconds for shorter durations, instead of decimal-hour values.
- Documented reusable widget layout, information-popup, meter, sizing, and duration conventions for future widgets.
- Added a trailing-24-hour sleep and foreground-app ring to Tonight and Wellness, with independent Health Connect and Usage Events tracks and explicit overlap, window, permission, and coverage details.
- Updated arc values to sit at the bottom center of the meter; sleep and app-use durations now appear consecutively on one ring rather than as nested rings, with the visible sweep capped to one day.
- Corrected app-use counting to exclude locked and non-interactive periods and clarified that background media playback is tracked separately.
- Added a Morning last-night HRV arc from RMSSD samples inside recorded sleep intervals, with a preceding-14-sleep-night average tick shown only at complete sample coverage.
- Added a daily steps arc only when a target exists, capping the arc at the goal while retaining the actual step count.
- Applied the lock-aware, overlap-unioned Usage Events calculation to today's screen-time total while preserving full seven-day UsageStats coverage for the weekly summary.

## 2026-11-05

- Grouped Android notifications under Tracking, Alert, and Progress in app notification settings.

## 2026-11-06

- Grouped scanner camera access under Medication notebook scanner in Permissions and clarified that scanning does not request storage access.
- Centralized workout permission requests in Permissions and replaced the disabled media-tracking switch with an Allow action when notification access is missing.
- Replaced separate denied-permission labels and Allow buttons in Settings with a single contextual Allow action.
- Standardized permission settings with a reusable Allow action or green allowed checkmark.

## 2026-11-10

- Reduced background location power use by gating passive GPS updates on Android activity-recognition transitions, using low-power network location for hourly weather, and sampling the pressure sensor briefly each hour.
- Added a shared confirmation-dialog shell for destructive actions while preserving action-specific text, callbacks, and failure states.
- Reused a standard label, switch, alignment, and enablement row for Settings toggles.
- Reused a shared medication-record card frame for local and Health Connect records while keeping their content and controls distinct.
- Added physical activity recognition permission state and a Settings permission action that does not implicitly start tracking.
- Added Health Connect medical-record support and medication-read permission status to Settings without starting a record load.
- Removed the medication scanner's separate camera permission prompt; denied access now directs users to Settings → Permissions.
- Routed tracking, step-target, and app notification prompts through one persisted request/result flow, preserving workout intent across permission prompt recreation.
- Shared Health Connect category permission actions between Dashboard and Settings while preserving each context's existing presentation.
- Display the app icon in activity, tracking, medication, and step-target notifications.

## 2026-11-19

- Published a [health metrics and wellness insights investigation](investigations/health-metrics-and-insights.md) with recommendations for safer, source-aware health insights.
- Personal HRV and resting-heart-rate comparisons now avoid averaging across known different source apps, devices, or recording methods.
- Added source-matched overnight HR, RMSSD and respiratory-rate trends with recorded-sleep matching, equal five-minute bins, prior-night medians, coverage and freshness details; daily resting HR remains separate.
- Kept SpO₂ and body-temperature history descriptive, added individual temperature history with known site/device/method, and suppresses mixed-provenance SpO₂ chart days rather than combining them.
- Added a disabled-by-default **Settings → Health insights** opt-in preview for in-app-only personal review findings. Overnight HR/RMSSD/respiratory-rate findings require matching provenance, at least 14 prior night means, and same-direction 1.5×IQR outliers on at least two of three recent night slots; no alerts, score, diagnosis or illness/stress prediction. Synthetic tests do not establish real-world false-review frequency; wider rollout remains gated on that evaluation.
- Expanded optional Journal context with a self-reported 1–5 energy rating and note/symptom text, and added same-date exploratory comparisons with sleep plus source-separated daily HR, RMSSD HRV and respiratory-rate means. Each comparison requires five dates per side; unknown entries and neutral energy ratings are excluded, and date-only check-ins do not establish temporal order or causation.
- Expanded Sleep timing consistency with 7/30-night local-clock summaries, an optional self-selected sleep goal, and opt-in aggregate app use before recorded sleep starts. Missing Usage Event windows remain unavailable; awake duration is shown only with at least 80% recorded stage coverage.
- Added separate Health Connect moderate/vigorous activity duration with 14-day weekday coverage and complete-week comparisons. Workout comparisons now include session heart rate and explicitly elapsed running pace, with same-type/source eligibility, sample and duration coverage, and one-time cache backfill.
- Expanded optional logged Nutrition and Hydration summaries with source-separated local-time bins, explicit zero/field coverage, and fiber/sodium. Added an exploratory caffeine-timing/recorded-sleep comparison gated on at least five paired nights per timing group; no-log nights are not treated as caffeine-free and results are not causal advice.
- Added measurement-context labels for blood pressure, glucose, temperature, and VO₂ max. Weight history retains dated readings with a same-source seven-local-day median and latest-source-only 90-day change; mixed-source body-composition dates are omitted. BMI weight ranges are labeled as non-personalized adult references, not goals.
- Added optional, feature-gated skin-temperature deltas with separate source, site, and exporter reference; comparable chart bins require matching source/device/site/reference, and missing site, device, or reference metadata withholds the chart. The card is not core temperature or a fever indicator; real-exporter validation remains required before release.
- Fixed activity-intensity daily aggregation to use local-date boundaries, preventing Health Connect refresh failures on Android.
- Added read-only workout lap/segment details and optional feature-gated planned sessions with explicit-ID completion links; missing links remain unknown and no training-compliance score is inferred.
- Added optional per-source wheelchair-push counts for seven complete local dates with record coverage, a dedicated Health Connect permission, and explicit missing-data handling; no steps-equivalence or calorie estimate is inferred.
- Recorded a no-go decision on cycle-history display until a compatible Health Connect writer, real records and a clear user need are verified; no new permissions or UI were added.
- Recorded a no-go decision on workout-route display until a real Health Connect route exporter and foreground consent cases can be verified; no Health Connect route permission or route UI was added.
- Recorded no-go decisions on Garmin's separate Health API and expanded Health Connect FHIR access; retained only the current opt-in, read-only medication summary import.

## 2026-11-21

- Removed the optional skin-temperature Health Connect permission, reader, card, chart, and shared trend tests because no compatible exporter could be validated.

## 2026-12-17

- Reorganized More into Log & Records, Body & Context, and Insights & System; unpinned primary destinations remain reachable there.
- Added Activity Metrics and Workouts & activities views with distinct local/manual and Health Connect sections, direct workout-recording/manual-log actions, and updated activity notification routing.
- Added a Morning shortcut to today's Journal check-in, a Tonight active-recording indicator, and a For review page when Health insights is enabled.
- Grouped exploratory cross-metric comparisons on a dedicated More page, with compact group summaries and coverage plus method/source details on demand.
- Grouped Vitals into Overnight & Autonomic, Cardiorespiratory, and Episodic & Targeted Measurements; unrecorded episodic cards now live under Available Vitals. Body separates active trends from a source-attributed, grouped snapshot.
- Reordered Journal date cards to show daily check-ins, medication controls, and then the read-only recorded-day summary; future-date and dose-status rules are unchanged.
- Grouped Permissions by Health Connect capability, surfaced older-history access status, and standardized empty states with provider, permission, and history actions.
