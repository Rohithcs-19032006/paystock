---
name: PayStock Design System
colors:
  surface: '#0d1322'
  surface-dim: '#0d1322'
  surface-bright: '#33394a'
  surface-container-lowest: '#080e1d'
  surface-container-low: '#151b2b'
  surface-container: '#191f2f'
  surface-container-high: '#242a3a'
  surface-container-highest: '#2f3445'
  on-surface: '#dde2f8'
  on-surface-variant: '#c2c6d6'
  inverse-surface: '#dde2f8'
  inverse-on-surface: '#2a3040'
  outline: '#8c909f'
  outline-variant: '#424754'
  surface-tint: '#adc6ff'
  primary: '#adc6ff'
  on-primary: '#002e6a'
  primary-container: '#4d8eff'
  on-primary-container: '#00285d'
  inverse-primary: '#005ac2'
  secondary: '#5de6ff'
  on-secondary: '#00363e'
  secondary-container: '#00cbe6'
  on-secondary-container: '#00515d'
  tertiary: '#bdc6e0'
  on-tertiary: '#273044'
  tertiary-container: '#8890a8'
  on-tertiary-container: '#212a3d'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#d8e2ff'
  primary-fixed-dim: '#adc6ff'
  on-primary-fixed: '#001a42'
  on-primary-fixed-variant: '#004395'
  secondary-fixed: '#a2eeff'
  secondary-fixed-dim: '#2fd9f4'
  on-secondary-fixed: '#001f25'
  on-secondary-fixed-variant: '#004e5a'
  tertiary-fixed: '#d9e2fc'
  tertiary-fixed-dim: '#bdc6e0'
  on-tertiary-fixed: '#121b2e'
  on-tertiary-fixed-variant: '#3e475b'
  background: '#0d1322'
  on-background: '#dde2f8'
  surface-variant: '#2f3445'
typography:
  headline-xl:
    fontFamily: Inter
    fontSize: 36px
    fontWeight: '700'
    lineHeight: 44px
    letterSpacing: -0.02em
  headline-lg:
    fontFamily: Inter
    fontSize: 28px
    fontWeight: '600'
    lineHeight: 36px
    letterSpacing: -0.01em
  headline-md:
    fontFamily: Inter
    fontSize: 22px
    fontWeight: '600'
    lineHeight: 28px
  headline-sm:
    fontFamily: Inter
    fontSize: 18px
    fontWeight: '600'
    lineHeight: 24px
  body-lg:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  body-sm:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '400'
    lineHeight: 18px
  label-md:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '500'
    lineHeight: 16px
    letterSpacing: 0.01em
  label-sm:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: '500'
    lineHeight: 14px
    letterSpacing: 0.02em
rounded:
  sm: 0.125rem
  DEFAULT: 0.25rem
  md: 0.375rem
  lg: 0.5rem
  xl: 0.75rem
  full: 9999px
spacing:
  gutter: 1.5rem
  margin: 2rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2.5rem
---

## Brand & Style

This design system establishes a professional, high-performance visual standard for an enterprise multi-runtime microservices e-commerce platform. The brand personality is authoritative, precise, and engineered for high-stakes financial and transactional management. 

We employ a **Dark SaaS / Modern Minimalist** style. The UI evokes a sense of deep technological competence through immersive dark surfaces, razor-sharp hierarchy, electric highlights, and subtle atmospheric depth. Every component is tuned for dense data legibility and rapid situational awareness.

## Colors

The color palette is built on a foundation of deep navy environments paired with electric blue and cyan functional accents. 

- **Primary (`#3B82F6`):** Electric blue dedicated to primary actions, active states, and dominant visual anchors.
- **Secondary (`#22D3EE`):** Cyan used for high-value highlights, live telemetry, and secondary focus states.
- **Tertiary (`#172033`):** Elevated surface color for cards, panels, and contained modules.
- **Neutral (`#0B1120`):** Base canvas background creating immersive dark-mode depth.
- **Status Colors:** Success (`#22C55E`), Warning (`#F59E0B`), and Error (`#EF4444`) provide uncompromising clarity for system logs, transaction states, and alerts.

## Typography

Inter serves as the singular, highly optimized font family across all weights and scales. The typographic hierarchy prioritizes density and readability for complex dashboards, microservice telemetry, and transactional ledgers. 

For viewports under 768px, scale down headers proportionally: `headline-xl` collapses to 28px, and `headline-lg` adapts to 22px to prevent text wrapping on critical metrics. Monospaced numeric figures should be enforced within financial tables to maintain vertical alignment.

## Layout & Spacing

This design system uses a **Fluid Grid** model paired with an 8px baseline spacing rhythm. The layout scales smoothly across viewports, adapting from a single-column mobile view to a 12-column desktop workspace optimized for multi-runtime cluster monitoring and real-time inventory tracking.

- **Gutters:** Standardized at `1.5rem` (`24px`) on desktop, reducing to `1rem` on mobile to maximize data density.
- **Margins:** Outer canvas margins scale from `1rem` on mobile to `2rem` on desktop.
- **Component Spacing:** Use `space-sm` for tight internal element groupings, `space-md` for standard component padding, and `space-lg` to `space-xl` for section separation.

## Elevation & Depth

Depth in this dark SaaS environment is achieved through a hybrid approach combining **tonal surface layering** and **subtle glowing shadows**. 

- **Surfaces:** Use flat tonal steps moving upward from the base canvas (`#0B1120`) to elevated card containers (`#172033`).
- **Borders:** Sleek, low-contrast modern borders (`rgba(255, 255, 255, 0.08)`) define boundaries without visual noise.
- **Glow Effects:** Interactive states and focused containers feature diffused, low-opacity electric blue (`#3B82F6`) and cyan (`#22D3EE`) shadow glows to indicate active telemetry or primary focus. Avoid heavy drop shadows in favor of ambient light emissions.

## Shapes

The shape language employs a precise, understated **Soft** geometric profile. 

- **Base Radius:** UI elements use a default `0.25rem` (`4px`) corner radius to maintain a sharp, engineered aesthetic.
- **Containers:** Large cards and structural modals use `rounded-lg` (`0.5rem`) to soften structural boundaries.
- **Pills & Badges:** Status indicators and tags utilize full capsule (pill) rounding to clearly distinguish metadata from core actionable components.

## Components

All components must adhere strictly to the dark SaaS token structure, utilizing clean borders, explicit state changes, and high-contrast typography.

- **Buttons:** Primary buttons feature an electric blue (`#3B82F6`) background with white text, a subtle hover glow, and `0.25rem` rounding. Secondary buttons utilize transparent fills with subtle modern borders.
- **Chips & Badges:** Pill-shaped elements featuring semi-transparent background fills paired with crisp status colors (success, warning, error) for microservice health and stock levels.
- **Lists:** High-density list rows separated by subtle 1px dividers, optimized for tabular transaction logs and API route monitoring.
- **Checkboxes & Radio Buttons:** Custom-styled with deep navy backgrounds, thin borders, and electric blue active states with crisp check/dot indicators.
- **Input Fields:** Rendered on the elevated card background (`#172033`) with subtle borders that transition to cyan (`#22D3EE`) on focus, paired with clear placeholder text and integrated validation icons.
- **Cards:** The foundational container (`#172033`) featuring precise padding (`space-lg`), modern borders, and optional top-accent glow borders for critical metrics.
- **Additional Components:** Implement telemetry status lights, latency sparkline graphs, runtime toggle switches, and code-snippet payload viewers tailored for developer-centric e-commerce workflows.