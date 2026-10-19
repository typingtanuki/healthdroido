# Apply the requested UI palette

Replace the current gold-and-black treatment with the supplied colors across the shared app UI and Android QR scanner:

- `#8ecae6` — light blue
- `#219ebc` — cyan
- `#023047` — deep navy
- `#ffb703` — amber
- `#fb8500` — orange

Keep text/background pairings readable, use the strongest contrast combinations for controls and labels, and retain visually distinguishable loading, selected, and error states. Do not change behavior or add a light theme.

## Implementation status

Applied a shared dark palette to the Android and desktop app surfaces and the Android QR scanner. Navy remains the base and is now also the widget-card background; cyan provides surfaces and widget outlines, sky blue is text, amber is the main accent, and orange is used for filled actions/errors. The launcher background now matches the navy. No light theme or interaction changes were added.
