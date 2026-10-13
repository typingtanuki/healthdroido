# Add weather and pressure context to activities

## Goal

Record hourly environmental context during location-tracked activities and show it alongside activity history, enabling future comparison with sleep, HRV, and other metrics.

## Scope

- Capture hourly local time, approximate activity location, weather, and atmospheric pressure context while tracking is active.
- Prefer an available device barometer for local pressure readings; otherwise label pressure from a weather service as an estimate.
- Use a documented weather source for current/hourly observations and historical backfill where available. Open-Meteo provides hourly historical weather data; check its current service terms, attribution, coverage, and rate limits before implementation.
- Show change over the activity (for example, temperature and pressure trend) with clear source, time, and estimated-versus-device-measured labeling.
- Keep collection opt-in, minimize stored location precision, and clear the environmental samples when the user clears activity-tracking data.
- Investigate whether Garmin Connect exposes the user's Tempe sensor readings through an available supported integration. Do not treat ambient Tempe readings as skin or body temperature.

## Acceptance criteria

- Weather/context collection is optional and does not block activity tracking when network access or a provider is unavailable.
- Hourly samples are timestamped and associated with the relevant activity without retaining a route beyond existing tracking behavior.
- Device-measured pressure is distinguished from model/provider estimates; gaps and provider failures are represented honestly.
- Clearing tracking data also removes stored weather and pressure samples.
- No weather or pressure value is presented as a health measurement.

## References

- [Open-Meteo Historical Weather API](https://open-meteo.com/en/docs/historical-weather-api)
- [Garmin Tempe sensor placement guidance](https://static.garmincdn.com/pumac/Tempe_Instructions_WEB_ML14.pdf)
- [Health Connect data types](https://developer.android.com/health-and-fitness/health-connect/data-types)
