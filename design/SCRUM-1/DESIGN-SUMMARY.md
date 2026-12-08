# SCRUM-1 — Login screen design summary

> **Source note:** Stitch was not accessible when this ticket was implemented. Everything below
> was **estimated from the ticket's screenshot** (`signin-screenshot.png` in this folder), not
> exported from Stitch. Values are approximations; verify against Stitch when it becomes available.

![Sign-in screenshot](signin-screenshot.png)

## Colors (dark)

| Token | Value | Notes |
|---|---|---|
| Background | `#12141C` | faint indigo glow (~`#1A1B2E`) behind the logo |
| Input fill | `#262832` | |
| Disabled "Log in" fill | `#22242C` | |
| Social buttons & passkey pill | `#1C1E26` | |
| Logo tile | `#2A2B35` | violet glow (`#6366F1`–`#7C6CF0`, low alpha) |
| Accent | `#C4B5FD` | shield icon, "Forgot password?", "Sign up" |
| Brand primary | violet (`#8B7CF6` / `#A78BFA`, likely) | enabled "Log in" button |
| Title | `#E6E7EE` | |
| Subtitle | `#C5C7D0` | |
| Labels | `#D0D2DA` | |
| Placeholder | `#5E616C` | **raise for WCAG AA** |
| Field icons | `#8A8D98` | |
| Disabled button text | `#6B6E78` | **raise for WCAG AA** |
| "Or continue with" | `#8A8D98` | |
| Dividers | `#2E3039` | |
| Unchecked checkbox | fill `#2E3039`, no border | |

## Typography

Geometric sans (system default acceptable).

| Element | Style |
|---|---|
| Title | ~28sp Bold, centered |
| Subtitle | ~15–16sp Regular, centered |
| Labels | 14sp Medium |
| Inputs | 16sp |
| Remember me | 15–16sp |
| Forgot password | 14sp SemiBold, accent |
| Log in | 16sp SemiBold, trailing arrow |
| Passkey pill | 14sp Medium |
| Divider text | 14sp, muted |
| Social labels | 15sp Medium |
| Footer | 15sp; "Sign up" SemiBold accent + open_in_new icon |

## Spacing

- Horizontal padding 24dp
- Logo tile 52dp, radius 12; logo → title 20; title → subtitle 8; subtitle → first label 28
- Label → field 8; field → next label 16; fields 48dp tall (ensure ≥ 48); leading icon 20dp
- Password → remember row 20; checkbox 18dp + 10dp gap; row → Log in 32
- Log in 48dp, full width; → passkey pill 12 (pill ~28dp visual but 48dp touch target, wraps
  content, centered, fully rounded); → divider 24; → social row 30
- Social buttons: 2 equal columns, 8dp gap, ~44dp (use 48); → footer ~50

## Radii

Fields & Log in 12dp; social 10–12dp; logo 12dp; checkbox 4–6dp; pill fully rounded.

## Component order

1. Logo tile with shield-lock icon
2. "Welcome back"
3. "Enter your credentials to access your secure account"
4. "Email address" + field
5. "Password" + field with eye
6. Remember me / Forgot password? row
7. "Log in →"
8. "Quick log in with Passkey" (fingerprint)
9. "Or continue with" divider
10. Google | Apple
11. "Don't have an account? Sign up ↗"

## Icons

Material: shield/lock, mail, lock, visibility / visibility_off, arrow_forward, fingerprint,
open_in_new. Google "G" and Apple logos as vector drawables.

## Implementation deviations (for accessibility)

- Placeholder raised from `#5E616C` to `#9A9DA8` (5.4:1 on `#262832`).
- Disabled "Log in" text raised from `#6B6E78` to `#9A9DA8` (5.7:1 on `#22242C`).
- Enabled "Log in" uses `#6D5DE7` with white text (4.8:1) — white on `#8B7CF6`/`#A78BFA` fails AA.
- Unchecked checkbox gets a 1.5dp `#8A8D98` outline (WCAG 1.4.11 non-text contrast, 3:1).
- Fields are 52dp tall; all interactive elements have ≥ 48dp touch targets.
