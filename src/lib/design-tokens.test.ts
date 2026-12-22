import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { describe, it } from "node:test";

// Run from the repository root. The Android Palette is the source of truth; the web CSS must carry the same values.
const css = readFileSync("src/styles.css", "utf8");
const kotlin = readFileSync("android/app/src/main/java/app/lumen/ui/Theme.kt", "utf8");

type Colors = Record<string, string>;

function slice(text: string, start: string, end: string) {
  const from = text.indexOf(start);
  assert.ok(from >= 0, `missing: ${start}`);
  return text.slice(from, text.indexOf(end, from));
}

function palette(name: string): Colors {
  const body = slice(kotlin, `internal val ${name} = Palette(`, "\n)");
  return Object.fromEntries([...body.matchAll(/(\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)/g)].map((m) => [m[1], `#${m[2].toLowerCase()}`]));
}

function cssVars(body: string): Colors {
  return Object.fromEntries([...body.matchAll(/--([a-z0-9-]+):\s*(#[0-9a-fA-F]{6})\s*;/g)].map((m) => [m[1], m[2].toLowerCase()]));
}

const DARK = palette("DarkPalette");
const LIGHT = palette("LightPalette");
const WEB_DARK = cssVars(slice(css, "@theme {", "\n}"));
// The light block overrides the dark one, so a light value is the dark value unless the block says otherwise.
const WEB_LIGHT = { ...WEB_DARK, ...cssVars(slice(css, ':root[data-theme="light"] {', "\n}")) };

// Palette field -> CSS variable (without the leading --).
const SHARED: Record<string, string> = {
  bg: "color-bg",
  ink: "color-fg",
  muted: "color-muted",
  accent: "color-cyan",
  accentFrom: "color-accent-from",
  accentTo: "color-accent-to",
  onAccent: "color-on-accent",
  good: "color-good",
  danger: "color-danger",
  savings: "color-savings",
  surface: "color-surface",
  raised: "color-raised",
  interactive: "color-interactive",
  selected: "color-selected",
  divider: "color-divider",
  controlOutline: "color-control-outline",
  track: "color-ring-track",
};

function luminance(hex: string) {
  const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255).map((c) => (c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4));
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

function contrast(a: string, b: string) {
  const [hi, lo] = [luminance(a), luminance(b)].sort((x, y) => y - x);
  return (hi + 0.05) / (lo + 0.05);
}

describe("design tokens", () => {
  for (const [theme, android, web] of [
    ["dark", DARK, WEB_DARK],
    ["light", LIGHT, WEB_LIGHT],
  ] as const) {
    it(`${theme}: the web carries every Android palette value`, () => {
      const drift: string[] = [];
      for (const [field, variable] of Object.entries(SHARED)) {
        assert.ok(android[field], `Palette.${field} is missing`);
        if (web[variable] !== android[field]) drift.push(`${field}: android ${android[field]}, web --${variable} ${web[variable]}`);
      }
      if (web["color-white"] !== android.ink) drift.push(`ink: android ${android.ink}, web --color-white ${web["color-white"]}`);
      if (web["color-chart-grid"] !== android.divider) drift.push(`chart grid: ${web["color-chart-grid"]}, divider ${android.divider}`);
      assert.deepEqual(drift, []);
    });

    it(`${theme}: text and graphics keep their contrast`, () => {
      const low: string[] = [];
      const need = (fg: string, bg: string, min: number) => {
        const ratio = contrast(android[fg], android[bg]);
        if (ratio < min) low.push(`${fg} on ${bg}: ${ratio.toFixed(2)} < ${min}`);
      };
      for (const bg of ["bg", "surface", "raised", "interactive"]) for (const fg of ["ink", "muted"]) need(fg, bg, 4.5);
      for (const bg of ["bg", "surface", "raised"]) need("accent", bg, 4.5);
      for (const bg of ["bg", "surface"]) for (const fg of ["good", "danger", "savings"]) need(fg, bg, 4.5);
      need("onAccent", "accent", 4.5);
      need("onAccent", "accentTo", 4.5);
      need("onAccent", "accentFrom", 3);
      for (const bg of ["bg", "surface"]) need("controlOutline", bg, 3);
      const faint = contrast(web["color-faint"], web["color-bg"]);
      if (faint < 4.5) low.push(`faint on bg: ${faint.toFixed(2)} < 4.5`);
      assert.deepEqual(low, []);
    });
  }
});
