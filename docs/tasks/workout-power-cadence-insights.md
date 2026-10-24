# Workout power, speed, and cadence insights

## Goal

Compare available workout power, speed, cycling cadence, and running cadence with the user's own recent sessions, not generic targets.

## Behavior

Activity includes separate optional Health Connect permissions for power, speed, and running cadence. Cycling cadence uses existing Exercise access. Running cadence is read only for Running and Running treadmill sessions. Session metrics use only samples whose source matches and whose full interval belongs unambiguously to one workout. Each latest session is compared with three prior sessions of the same type and source, using cached last-90-day summaries. Sparse records do not produce a comparison. Results are descriptive, not a training prescription.

## Validation

Run `./gradlew :androidApp:assembleDebug :composeApp:desktopTest`.
