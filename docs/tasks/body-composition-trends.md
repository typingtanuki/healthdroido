# Body-composition trends

## Goal

Make repeated body-fat and lean-mass measurements easier to interpret over time without inventing missing values.

## Behavior

The Body page shows 90-date daily range charts for body-fat percentage and lean mass. Points come from the private Health history cache, preserve source attribution, and leave dates with no measurement blank. Collection starts on the first cache sync; older measurements are not backfilled. Weight keeps its existing timestamped 90-day chart.

## Validation

Run `./gradlew :androidApp:assembleDebug :composeApp:desktopTest`.
