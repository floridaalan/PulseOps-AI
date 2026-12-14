---
name: "PulseOps AI"
description: "Dark-first enterprise observability and AI incident management design system with deep navy surfaces, crisp borders, and high-contrast telemetry semantics."
---

## Overview

PulseOps AI is an enterprise application monitoring and AI incident management platform built for software engineering, SRE, and DevOps teams. The design system embodies precision, clarity, and calm authority under pressure—inspired by the dense information hierarchy of Datadog, Grafana, and Linear.

The aesthetic is **Dark-First Technical Minimalism**: deep navy surfaces eliminate pure-black halation, subtle 1px hairline borders define structural boundaries without heavy shadows, and semantic status hues (`error`, `warning`, `success`) are reserved strictly for live telemetry and incident severity.

## Colors

Deep navy surfaces step outward from `surface-container-lowest` (recessed chart tracks, code/log wells) through `surface` (main canvas) and `surface-container-low` (persistent sidebar) to `surface-container` and `surface-container-high` (cards, tables, elevated panels). Electric blue (`primary` / `primary-container`) anchors primary actions and active navigation, while cyan (`secondary`) and violet (`tertiary`) support secondary telemetry series and AI insight indicators.

- **Primary:** Electric blue for primary CTAs, active navigation indicators, and primary chart series.
- **Secondary:** Cyan for secondary request volume series and network telemetry.
- **Tertiary:** Soft violet for AI root-cause analysis badges and confidence indicators.
- **Semantic Status:** `error` (Critical/ERROR), `warning` (High/WARN), `success` (Healthy/Resolved), and `outline` (Medium/Low/INFO). Never use status hues decoratively.

```yaml
colors:
  primary: "#ADC6FF"
  on-primary: "#002E6A"
  primary-container: "#4D8EFF"
  on-primary-container: "#001C46"
  secondary: "#4CD7F6"
  on-secondary: "#003640"
  secondary-container: "#03B5D3"
  on-secondary-container: "#00424E"
  tertiary: "#D0BCFF"
  on-tertiary: "#3C0091"
  tertiary-container: "#A078FF"
  on-tertiary-container: "#260062"
  error: "#FFB3AD"
  on-error: "#68000A"
  error-container: "#930013"
  on-error-container: "#FFDAD7"
  warning: "#FFB95F"
  on-warning: "#472A00"
  warning-container: "#653E00"
  on-warning-container: "#FFDDB8"
  success: "#4EDEA3"
  on-success: "#003824"
  success-container: "#005236"
  on-success-container: "#6FFBBE"
  background: "#081425"
  on-background: "#D8E3FB"
  surface: "#081425"
  surface-dim: "#081425"
  surface-bright: "#2F3A4C"
  surface-container-lowest: "#040E1F"
  surface-container-low: "#111C2D"
  surface-container: "#152031"
  surface-container-high: "#1F2A3C"
  surface-container-highest: "#2A3548"
  on-surface: "#D8E3FB"
  surface-variant: "#424754"
  on-surface-variant: "#C2C6D6"
  outline: "#8C909F"
  outline-variant: "#424754"
  inverse-surface: "#D8E3FB"
  inverse-on-surface: "#263143"
  inverse-primary: "#005AC2"
  shadow: "#000000"
  scrim: "#000000"
```

## Typography

PulseOps AI pairs **Wix Madefor Display** for crisp geometric page titles and KPI numerals with **Instrument Sans** for high-legibility UI labels, tables, and dense operational copy, and **Spline Sans Mono** for timestamps, log payloads, stack traces, and metric figures (`tabular-nums`).

```yaml
typography:
  display-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 36px
    fontWeight: 600
    lineHeight: 42px
    letterSpacing: -0.75px
  display-lg-mobile:
    fontFamily: "Wix Madefor Display"
    fontSize: 28px
    fontWeight: 600
    lineHeight: 34px
    letterSpacing: -0.5px
  headline-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 24px
    fontWeight: 600
    lineHeight: 30px
    letterSpacing: -0.35px
  headline-md:
    fontFamily: "Wix Madefor Display"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.2px
  title-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 11px
    fontWeight: 600
    lineHeight: 14px
    letterSpacing: 0.4px
  mono-md:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0px
  mono-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 11px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

PulseOps AI uses a **Desktop-First App Shell** with a fixed `240px` persistent left sidebar (`surface-container-low`) and a fluid main content area (`surface`) bounded to `max-w-7xl` with a 12-column CSS Grid (`gap-4` / `16px` gutters). On tablet and mobile breakpoints (`< lg`), the sidebar collapses behind a top header drawer toggle and multi-column grids stack cleanly to single-column.

A strict `4px` base unit drives all spacing (`4px`, `8px`, `12px`, `16px`, `24px`, `32px`). Component internals use `8px`–`16px` padding; page sections use `24px`–`32px` gaps.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 24px
```

## Elevation & Depth

PulseOps AI uses **Tonal Layers + Low-Contrast Outlines** rather than drop shadows or glassmorphism. Cards, tables, and sidebars sit on stepped navy surface tokens (`surface-container-low` / `surface-container`) bounded by crisp `1px` `outline-variant` borders. Interactive hover states step one surface tier upward (`surface-container-high`). No `backdrop-blur`, no neon glow blobs, and no decorative gradients.

## Shapes

Corner radii are tight and engineered: `6px` (`DEFAULT`) for buttons, inputs, and log rows; `8px` (`md`) for metric cards, tables, and panels; `12px` (`lg`) for modals and auth cards; and `9999px` (`full`) for status pills and severity badges.

```yaml
rounded:
  sm: 4px
  DEFAULT: 6px
  md: 8px
  lg: 12px
  xl: 16px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp, fast, and strictly functional. State changes on buttons, table rows, and tabs complete in `100ms` so the console feels instantaneous during incident triage. Drawers and detail panels enter in `180ms` with a sharp decelerating curve. Nothing loops or pulses decoratively.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 180ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 120ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Direct, factual, and engineering-grade. State exact metrics, service names, error codes, and timestamps. Avoid marketing fluff or conversational filler.
- **Capitalisation:** Sentence case for headings, buttons, and table headers (`Active incidents`, `Acknowledge incident`, `Response time`); uppercase only for log levels (`ERROR`, `WARN`, `INFO`) and abbreviations (`API`, `SLA`, `P95`).
- **Terminology:** Use `Service` (not "App" or "Microservice"), `Incident` (not "Alert" or "Ticket"), `Trace ID` and `Span` for distributed tracing, and `Root cause` for AI-assisted diagnostics.
- **Numbers & timestamps:** All numeric metrics, percentages, latencies, and timestamps use `tabular-nums`. Latencies in `ms`, error rates to two decimal places (`0.42%`), availability to three decimal places (`99.982%`), and timestamps in ISO-like UTC (`12:04:18.412 UTC`) or concise relative time (`4m ago`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Table** → `@components/table.html` — `table-standard`, `table-interactive`, `table-selectable`
