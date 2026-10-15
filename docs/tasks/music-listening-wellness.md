# Music listening in Wellness

Track listening duration from currently playing media metadata and show listening time plus a per-artist, podcast, or other available creator score in Wellness.

## Scope

- Use platform-provided active media metadata; do not collect audio or infer content from sound.
- Accumulate listening time and group it by available artist/show identity.
- Add a Wellness view for totals and creator-level scores, with clear coverage and missing-metadata behavior.
- Keep collection and retention transparent and user-controlled; follow existing local-data privacy practices.

## Acceptance criteria

- Playback start, pause, stop, and metadata changes do not double-count time.
- Missing or changing metadata is handled without attributing time to the wrong creator.
- Users can understand what is collected and clear the locally stored history.
- Tests cover duration accumulation and metadata transitions.

## Implementation status

Android Wellness can opt in to observing active media sessions after Notification access is granted. It stores daily duration totals and creator-attributed duration locally for 30 days, excludes the listening store from Android backup/device transfer, and exposes a clear-history action. Total playback includes missing-creator intervals; the displayed creator percentages are shares only of attributed time. Unit tests cover pause/resume and creator metadata changes. Device verification with real media sessions remains outstanding.
