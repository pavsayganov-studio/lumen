import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { describe, it } from "node:test";

// Run from the repository root. The Android LumenMotion object is the source of truth; the web CSS must carry the same values.
const css = readFileSync("src/styles.css", "utf8");
const kotlin = readFileSync("android/app/src/main/java/app/lumen/ui/Motion.kt", "utf8");

const DURATIONS: Record<string, string> = {
  Press: "motion-press",
  Release: "motion-release",
  Selection: "motion-selection",
  Color: "motion-color",
  Focus: "motion-focus",
  Tab: "motion-tab",
  Content: "motion-content",
  Screen: "motion-screen",
  Insert: "motion-insert",
  Amount: "motion-amount",
  SheetEnter: "motion-sheet-enter",
  SheetExit: "motion-sheet-exit",
  Progress: "motion-progress",
};

const CURVES: Record<string, string> = { Standard: "ease-standard", Enter: "ease-enter", Exit: "ease-exit", Emphasized: "ease-emphasized" };

describe("motion tokens", () => {
  it("the web carries every Android duration", () => {
    const drift: string[] = [];
    for (const [name, variable] of Object.entries(DURATIONS)) {
      const android = kotlin.match(new RegExp(`const val ${name} = (\\d+)\\b`))?.[1];
      const web = css.match(new RegExp(`--${variable}:\\s*(\\d+)ms;`))?.[1];
      assert.ok(android, `LumenMotion.${name} is missing`);
      if (android !== web) drift.push(`${name}: android ${android}ms, web --${variable} ${web}ms`);
    }
    assert.deepEqual(drift, []);
  });

  it("the web carries every Android curve", () => {
    const drift: string[] = [];
    for (const [name, variable] of Object.entries(CURVES)) {
      const android = kotlin.match(new RegExp(`val ${name} = CubicBezierEasing\\(([^)]*)\\)`))?.[1];
      const web = css.match(new RegExp(`--${variable}:\\s*cubic-bezier\\(([^)]*)\\);`))?.[1];
      assert.ok(android && web, `${name}: missing on one side`);
      const numbers = (s: string) => s.split(",").map((n) => parseFloat(n));
      if (numbers(android).join() !== numbers(web).join()) drift.push(`${name}: android ${android}, web ${web}`);
    }
    assert.deepEqual(drift, []);
  });

  it("presses and moves stop under reduced motion", () => {
    const block = css.slice(css.indexOf("@media (prefers-reduced-motion: reduce)"));
    assert.match(block, /transform: none !important/);
    assert.match(block, /transition: none/);
  });

  it("no control moves while disabled", () => {
    for (const cls of ["lumen-action", "lumen-icon-action", "lumen-fab"]) assert.match(css, new RegExp(`\\.${cls}:not\\(:disabled\\):active`));
  });
});
