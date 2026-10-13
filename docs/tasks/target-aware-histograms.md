# Add target-aware histogram colors

## Goal

Visually distinguish values that meet a widget target from values that exceed it in charts such as daily steps.

## Scope

- Keep the below-target portion of each bar gold and render only the over-target portion green.
- Apply this to target-bearing histograms while preserving the existing scale, average line, zero values, and no-data distinction.
- Keep charts without a target unchanged.

## Acceptance criteria

- Bars below target are entirely gold; bars above target have a gold segment up to the target and a green segment above it.
- Target and chart use compatible units and scales; zero targets and values beyond the chart maximum are handled without invalid drawing.
- The legend or surrounding UI explains the color meaning and is accessible without color alone.
