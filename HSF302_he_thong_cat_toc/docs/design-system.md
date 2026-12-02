---
name: "4M1W Barbershop Classic Gentleman"
description: "Warm, tactile, classic barbershop design system pairing matte black, warm off-white surfaces, muted gold accents, and deep red badges for Customer, Barber, and Admin workflows."
---

## Overview

4M1W Barbershop embodies the craft and warmth of a classic Vietnamese gentleman's barbershop—measured, tactile, and effortlessly trustworthy. Built for mobile-first booking while scaling cleanly to desktop management views across Customer, Barber, and Admin roles, the interface balances editorial serif authority with crisp geometric legibility.

- **Brand personality:** Classic, refined, hospitable, grounded.
- **Target audience:** Urban Vietnamese men booking haircuts and grooming on mobile phones, alongside barbers managing daily chair schedules and shop admins overseeing operations.
- **Design style:** Classic Editorial Minimalism — generous warm off-white breathing room, matte black structural anchors, restrained muted gold calls-to-action, and authentic barbershop photography without heavy gradients or decorative clutter.

## Colors

The palette anchors on **Matte Black** (`#1C1C1E`) for primary typography, headers, and dark editorial bands, paired with a **Warm Off-White** (`#FFF8F2`) canvas and **Muted Gold** (`#C9A227`) reserved for primary booking actions and active highlights. **Deep Red** (`#7A1F1F`) appears sparingly for status badges, popular combo tags, and urgent alerts.

- **Matte Black (`matte-black` / `primary`):** Structural brand anchor, primary navigation, and dark editorial sections.
- **Muted Gold (`muted-gold` / `accent`):** Highlighted primary booking CTAs ("Đặt lịch", "Đặt lịch ngay") and star ratings, always paired with dark matte-black text (`on-accent: #1C1C1E`) for crisp legibility.
- **Deep Red (`deep-red`):** Small status and promotional badges (e.g., "Phổ biến", "Mới", "Đang cắt").
- **Warm Off-White Surfaces:** Layered cream and parchment tones (`surface`, `surface-container-low`, `surface-container`) separate sections through subtle tonal shifts rather than heavy shadows.

```yaml
colors:
  matte-black: "#1C1C1E"
  on-matte-black: "#FFFFFF"
  muted-gold: "#C9A227"
  on-muted-gold: "#1C1C1E"
  muted-gold-soft: "#FFEFCE"
  on-muted-gold-soft: "#3D2E00"
  deep-red: "#7A1F1F"
  on-deep-red: "#FFFFFF"
  deep-red-soft: "#FFEDEB"
  on-deep-red-soft: "#630D11"
  primary: "#1C1C1E"
  on-primary: "#FFFFFF"
  primary-container: "#303032"
  on-primary-container: "#E4E2E4"
  secondary: "#755B00"
  on-secondary: "#FFFFFF"
  secondary-container: "#FFEFCE"
  on-secondary-container: "#3D2E00"
  accent: "#C9A227"
  on-accent: "#1C1C1E"
  surface: "#FFF8F2"
  surface-dim: "#E1D9CE"
  surface-bright: "#FFF8F2"
  surface-container-lowest: "#FFFFFF"
  surface-container-low: "#FBF2E7"
  surface-container: "#F5EDE1"
  surface-container-high: "#F0E7DC"
  surface-container-highest: "#EAE1D6"
  on-surface: "#1F1B15"
  on-surface-variant: "#46464A"
  outline: "#77767B"
  outline-variant: "#C7C6CA"
  inverse-surface: "#1C1C1E"
  inverse-on-surface: "#F8EFE4"
  success: "#2E6B40"
  on-success: "#FFFFFF"
  warning: "#9A6700"
  on-warning: "#FFFFFF"
  error: "#A23C39"
  on-error: "#FFFFFF"
```

## Typography

**Playfair Display** brings classic barbershop heritage and editorial poise to display headlines and section titles. **Montserrat** handles all navigation, service descriptions, pricing, and interactive controls with clean geometric clarity and full Vietnamese diacritic support.

- Use `-mobile` tokens (`display-lg-mobile`, `headline-lg-mobile`) on mobile viewports (`390px`) and base tokens (`display-lg`, `headline-lg`) on `md:`/`lg:` desktop viewports.
- Apply `tabular-nums` on all VND prices, durations, ratings, and opening hours.

```yaml
typography:
  display-lg:
    fontFamily: "Playfair Display"
    fontSize: 44px
    fontWeight: 700
    lineHeight: 52px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Playfair Display"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 38px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Playfair Display"
    fontSize: 34px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.25px
  headline-lg-mobile:
    fontFamily: "Playfair Display"
    fontSize: 26px
    fontWeight: 700
    lineHeight: 32px
    letterSpacing: -0.2px
  headline-md:
    fontFamily: "Playfair Display"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Montserrat"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "Montserrat"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Montserrat"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Montserrat"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 21px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Montserrat"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Montserrat"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.3px
```

## Layout & Spacing

The layout is **mobile-first** (`390px` fluid single-column with `16px`–`20px` horizontal page padding) and expands gracefully on tablet and desktop (`max-w-6xl`, `1200px`) into balanced 2-, 3-, and 4-column CSS grids. Generous vertical section spacing (`48px` on mobile, `64px` on desktop) gives photography and typography room to breathe.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 48px
  page-margin: 16px
```

## Elevation & Depth

Hierarchy relies on **tonal surface layering** (`surface` → `surface-container-low` → `surface-container-lowest`) and subtle `1px` `outline-variant` borders rather than heavy drop shadows or glassmorphic blurs. No heavy gradients are used; photography overlays use clean solid or minimal dark scrims only where white text sits over imagery.

## Shapes

All cards, buttons, photo frames, and input containers share a consistent **12px** (`rounded-DEFAULT` / `rounded-md`) corner radius for a tailored, approachable classic look. Pill badges and small tags use `rounded-full`.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 12px
  lg: 16px
  full: 9999px
```

## Motion & Micro-interaction

Interactions feel crisp and deliberate, like a well-oiled straight razor. Button presses and hover states respond immediately (`120ms`), while drawers and modals enter smoothly (`220ms`) with deceleration. No decorative looping animations.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Warm, respectful, confident, and straightforward in natural Vietnamese. Avoid robotic translations or overly slangy copy.
- **Capitalisation:** Sentence case for headings, buttons, and navigation links (e.g., "Đặt lịch ngay", "Dịch vụ nổi bật", "Thợ cắt tóc hàng đầu").
- **Terminology:** Use consistent Vietnamese barbershop terms: "Đặt lịch", "Thợ cắt tóc", "Dịch vụ", "Combo", "Lịch hẹn của tôi".
- **Numbers, dates, and units:** Prices in VND with dot thousands separators and `đ` suffix (e.g., `120.000đ`, `350.000đ`), durations in minutes (`30 phút`, `60 phút`), 24-hour time (`8:00 - 20:00`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`

## Do's and Don'ts

- **Do:** Use real-looking barbershop photography for the hero, barber portraits, and haircut gallery.
- **Do:** Keep the highlighted gold "Đặt lịch" button always visible in the sticky top navbar.
- **Do:** Use `12px` rounded corners (`rounded-DEFAULT` or `rounded-md`) on cards, buttons, and photos.
- **Don't:** Use heavy gradients, neon glows, glassmorphism (`backdrop-blur`), or stock-looking illustrations.
- **Don't:** Use generic Tailwind colors (`bg-amber-500`, `bg-gray-900`) or arbitrary hex values in HTML; use only tokens from `tailwind.config.js`.
