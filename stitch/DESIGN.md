---
name: Heritage Lineage Mini Program
colors:
  surface: '#fdf9f0'
  surface-dim: '#dddad1'
  surface-bright: '#fdf9f0'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f7f3ea'
  surface-container: '#f1eee5'
  surface-container-high: '#ece8df'
  surface-container-highest: '#e6e2d9'
  on-surface: '#1c1c16'
  on-surface-variant: '#57423e'
  inverse-surface: '#31302b'
  inverse-on-surface: '#f4f0e7'
  outline: '#8a716d'
  outline-variant: '#dec0bb'
  surface-tint: '#a33c2d'
  primary: '#822417'
  on-primary: '#ffffff'
  primary-container: '#a23b2c'
  on-primary-container: '#ffcbc2'
  inverse-primary: '#ffb4a7'
  secondary: '#785926'
  on-secondary: '#ffffff'
  secondary-container: '#fed394'
  on-secondary-container: '#795a26'
  tertiary: '#4b4630'
  on-tertiary: '#ffffff'
  tertiary-container: '#645d46'
  on-tertiary-container: '#e0d6ba'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#ffdad4'
  primary-fixed-dim: '#ffb4a7'
  on-primary-fixed: '#400100'
  on-primary-fixed-variant: '#832518'
  secondary-fixed: '#ffddae'
  secondary-fixed-dim: '#e9c083'
  on-secondary-fixed: '#281800'
  on-secondary-fixed-variant: '#5d4210'
  tertiary-fixed: '#ece2c5'
  tertiary-fixed-dim: '#d0c6aa'
  on-tertiary-fixed: '#201b09'
  on-tertiary-fixed-variant: '#4d4731'
  background: '#fdf9f0'
  on-background: '#1c1c16'
  surface-variant: '#e6e2d9'
typography:
  headline-display:
    fontFamily: Noto Serif
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 38px
  headline-lg:
    fontFamily: Noto Serif
    fontSize: 22px
    fontWeight: '700'
    lineHeight: 32px
  headline-md:
    fontFamily: Noto Serif
    fontSize: 19px
    fontWeight: '600'
    lineHeight: 28px
  headline-sm:
    fontFamily: Noto Serif
    fontSize: 17px
    fontWeight: '600'
    lineHeight: 26px
  body-lg:
    fontFamily: Source Sans 3
    fontSize: 18px
    fontWeight: '400'
    lineHeight: 28px
  body-md:
    fontFamily: Source Sans 3
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 26px
  label-lg:
    fontFamily: Source Sans 3
    fontSize: 16px
    fontWeight: '600'
    lineHeight: 22px
  label-md:
    fontFamily: Source Sans 3
    fontSize: 14px
    fontWeight: '500'
    lineHeight: 20px
  label-sm:
    fontFamily: Source Sans 3
    fontSize: 13px
    fontWeight: '500'
    lineHeight: 18px
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  margin: 1.25rem
  space-xs: 0.375rem
  space-sm: 0.625rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2.25rem
---

## Brand & Style

### Brand Identity & Philosophy
This design system embodies a modern neo-Chinese aesthetic tailored for private family genealogy records, ancestral lineage archives, and multigenerational communication. The design bridges classical ritual gravitas with approachable elderly ergonomics. It rejects ornate, overwhelming decorative clutter in favor of restraint, warmth, and enduring permanence—reminiscent of tactile handmade Xuan paper, cinnabar seals, and carved cedar tablets.

### Target Audience & Age-Friendly Focus
- **Primary Audience:** Elders aged 50–70 managing family registers, recording oral lineage histories, and navigating ancestral trees.
- **Secondary Audience:** Younger family members exploring generational branches and lineage events.
- **Cognitive & Accessibility Priorities:** High visual legibility, non-fatiguing contrast, expansive touch targets (minimum 48px tappable zones), deliberate layout hierarchy, and clear spatial orientation across lineage generations.

### Visual Style
- **Neo-Chinese Classical Restraint:** Traditional architectural proportioning combined with clean digital surface organization.
- **Tactile Paper Surfaces:** Warm, unbleached Xuan paper tones replace sterile digital whites; low-saturation golden rules define structural grids.
- **Ritual Accents:** Traditional cinnabar seal badges (`#A23B2C`), subtle ancestral hall cartouche plaques, and understated golden filigree markers (`#B8935A`).

## Colors

### Palette System
- **Primary (朱砂 Cinnabar Red - `#A23B2C`):** Denotes ancestral lineage authority, active states, key generation tags, ceremonial callouts, primary action buttons, and traditional signature seal stamps.
- **Secondary (点缀金 Muted Gold - `#B8935A`):** Applied to badges, lineage honors, generational tier indicators, iconography, and ceremonial trim.
- **Tertiary (淡金细边 Pale Gilded Border - `#E6DCBF`):** Structural borders, card boundaries, timeline conduits, and subtle separators.
- **Neutral Canvas (宣纸米白 Xuan Paper Beige - `#F7F3EA`):** The default screen background, offering a soft, warm foundation that eliminates glare for mature eyes.
- **Surface Elevation (纯净米白 Pure Rice White - `#FFFCF7`):** Elevated card containers, modal dialogue panels, and floating navigation bars.
- **Ink Typography Levels:**
  - **Primary Ink (`#2B2B2B`):** Deep charcoal ink for high-contrast, non-glare headline and body text readability.
  - **Secondary Ink (`#666055`):** Warm mineral gray for secondary annotations, generation metadata, birth/death dates, and branch notes.
  - **Muted Ink (`#8F887C`):** Tertiary captions, auxiliary timestamps, and inactive iconography.

### Contrast & Usability Guidelines
Avoid pure `#000000` text to prevent harsh eye strain against paper-toned backgrounds. Always pair `#A23B2C` buttons with `#FFFCF7` text to ensure accessibility standards are met for mature users.

## Typography

### Font Pairing Strategy
- **Titles & Formal Identity:** Noto Serif (Source Han Serif / Songti SC) delivers ancestral gravitas and classical dignity for generation names, hall plaques, branch titles, and generational honorifics.
- **Body & Controls:** Source Sans 3 (PingFang SC / Clean Sans System UI) ensures uncompromised legibility, balanced counterforms, and comfortable scanning for elders across varying device display settings.

### Elder-Centric Typography Rules
- **Minimum Base Size:** No functional body copy or interactive label may drop below `16px`. Secondary auxiliary notes must not fall below `13px`.
- **Generous Line Height:** Set to 1.5–1.6× font size to support elder tracking without line-jumping.
- **Generational Tracking:** Heading elements use slightly expanded letter tracking (+0.02em to +0.05em) to honor traditional engraved stone and woodblock print aesthetics.

## Layout & Spacing

### Layout Philosophy
The canvas adopts a fixed-fluid hybrid grid tailored specifically for WeChat Mini Program screen containers. Horizontal content adheres to a clean single-column or symmetrical double-column structure, avoiding narrow multi-column partitions that cause visual fatigue or mis-taps.

### Mini Program Canvas Architecture
- **Top WeChat Capsule Area:** Top navigation bar reserves a dynamic safe area (typically `44px` to `48px` plus `env(safe-area-inset-top)`) with right-side clearance for the native WeChat capsule buttons (`87px` width buffer).
- **Page Margin:** Standardized outer canvas margins of `1.25rem` (20px) keep card edges comfortably off phone bezels.
- **Bottom Tab Bar Safe Area:** Permanent clearance of `64px` height plus `env(safe-area-inset-bottom)` to accommodate the fixed 4-item bottom navigation.

### Touch Hotspot & Rhythmic Scale
All touchpoints strictly enforce minimum dimension bounds of 48×48px. Inter-card vertical rhythm is governed by `space-md` (16px) and `space-lg` (24px) to present clear spatial breaks between generational records.

## Elevation & Depth

### Depth Model
The system rejects aggressive drop shadows, neon glows, and heavy dark scrims. Depth is articulated through delicate paper layering, subtle golden borders, and gentle ambient occlusion.

- **Base Canvas (Level 0):** `#F7F3EA` (Xuan paper beige tone) representing the raw scrolls and ancestral book backing.
- **Raised Surfaces (Level 1):** `#FFFCF7` (Pure rice white cards) framed with a single `1px` structural hairline border of `#E6DCBF`.
- **Ambient Diffusion Shadow:** When surface separation is critical (e.g., floating action menus or member detail sheets), use a diffused warm-tinted shadow: `box-shadow: 0 4px 16px rgba(184, 147, 90, 0.08)`.
- **Modals & Overlays (Level 2):** `#FFFCF7` container with a warm translucent backdrop overlay: `rgba(43, 43, 43, 0.45)` with `backdrop-filter: blur(4px)`.

## Shapes

### Shape Semantics
The shape language draws inspiration from rounded classical jade pendants, smoothed inkstones, and wooden genealogies. Standard cards and modal dialogs use balanced `12px` (`0.75rem` to `1rem`) corner radii, avoiding sharp aggressive points while maintaining formal structure.

- **Standard Cards & Modals:** `rounded-lg` (12px to 16px) for an organic, tactile paper-plaque silhouette.
- **Chips, Seals & Action Buttons:** Full pill borders (`rounded-full`) or formal squared seals with `4px` subtle inner rounding.
- **Hall Plaque Headers (堂号匾额):** Rectangular geometric profiles featuring `1px` inner inset borders (`#E6DCBF`) and trimmed corner brackets.

## Components

### 1. WeChat Mini Program Top Header & Bottom Tab Bar
- **Top Navigation Bar:** Custom navigation bar using `#F7F3EA` background. Title rendered in `headline-sm` Noto Serif centered on screen, leaving `96px` safe margin on the right to preserve native WeChat capsule buttons.
- **Bottom Tab Bar (4 Items):**
  - **Tabs:** 首页 (Home), 族谱 (Family Tree), 通知 (Announcements), 我的 (Profile).
  - **Height:** 56px + `env(safe-area-inset-bottom)`.
  - **Appearance:** Rice-white background (`#FFFCF7`) with a `1px` top stroke of `#E6DCBF`.
  - **States:** Active tab highlighted with `#A23B2C` icon and label; inactive tabs set to `#666055`.

### 2. Buttons
- **Primary Button (朱砂红主按钮):**
  - Height: Minimum `50px` (exceeding standard 48px for elder ergonomics).
  - Background: `#A23B2C`; Text: `#FFFCF7` in `label-lg` (16px bold).
  - Radius: `8px` or full pill (`9999px`).
  - Active State: Background scales down slightly to `#8A2E20`.
- **Secondary Button (淡金雅致按钮):**
  - Height: Minimum `50px`.
  - Background: `#FFFCF7`; Border: `1px solid #B8935A`; Text: `#B8935A`.
- **Tertiary/Ghost Action:**
  - Background: Transparent; Text: `#666055`; Underline indicator for accessibility.

### 3. Generation Cards & Member Profiles (世系与族人卡片)
- **Container:** `#FFFCF7` background, `1px solid #E6DCBF`, border-radius `12px`.
- **Card Header:** Displays member generation number (e.g., "第二十三世") styled inside a small cinnabar badge or gold-embossed label, paired with ancestral generation name (字辈).
- **Layout:** Generous line separation; avatar size at least `56×56px` with circular or softly rounded border.

### 4. Traditional Seal Badge (朱红印章标)
- **Purpose:** Used for lineage verification, branch head designations, and official announcements.
- **Style:** Square or vertical cartouche bounded by a `1.5px solid #A23B2C` border with `3px` corner radius. Deep cinnabar red text (`#A23B2C`) in Noto Serif, compact and centered.

### 5. Input Fields & Search Bars
- **Height:** `52px` to accommodate larger finger taps and clear focus states.
- **Styling:** `#FFFCF7` background, `1.5px solid #E6DCBF` border, default font `16px` `#2B2B2B`.
- **Focus State:** Border shifts to `#B8935A` with subtle gold ambient glow. Clear icon buttons (minimum 36px hotspot) provide easy clearing for seniors.

### 6. Lineage Branch Connector (族谱连接线)
- **Visuals:** Vertical and horizontal branching lines rendered in `#B8935A` with a `1.5px` stroke width, terminating in golden circular nodes (`8px` diameter) indicating living and historic generational records.