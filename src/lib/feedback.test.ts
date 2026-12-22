import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { WINDOW_MS, amountChanged, changed, fresh, isNewRow, ringFrom, showAmount, showRing } from "./feedback.ts";

describe("financial feedback", () => {
  it("nothing is fresh before the person does something", () => {
    assert.equal(fresh(0), false);
    assert.equal(isNewRow("tx-1", 0), false);
    showAmount("start", "1");
    assert.equal(amountChanged("start", "2", 0), false);
  });

  it("only the created entry is new, and only for a moment", () => {
    changed("tx-1", 1000);
    assert.equal(isNewRow("tx-1", 1001), true);
    assert.equal(isNewRow("tx-2", 1001), false);
    assert.equal(isNewRow("tx-1", 1000 + WINDOW_MS), false);
  });

  it("an amount moves only when it differs after a change", () => {
    showAmount("home", "10");
    changed(null, 5000);
    assert.equal(amountChanged("home", "10", 5001), false);
    assert.equal(amountChanged("home", "12", 5001), true);
    assert.equal(amountChanged("other", "12", 5001), false);
    assert.equal(amountChanged("home", "12", 5000 + WINDOW_MS), false);
  });

  it("a ring starts where it was after a change, and at its value otherwise", () => {
    showRing("2026-12", 0.25);
    changed(null, 9000);
    assert.equal(ringFrom("2026-12", 0.5, 9001), 0.25);
    assert.equal(ringFrom("2026-11", 0.5, 9001), 0.5);
    assert.equal(ringFrom("2026-12", 0.5, 9000 + WINDOW_MS), 0.5);
  });
});
