/**
 * "The person just saved or deleted something": the only thing that lets money on screen move. Presentation state only, never
 * stored or backed up. It expires quickly, so opening the app, restoring a backup, or switching month or currency never
 * animates. The Android twin is FinancialFeedback in Feedback.kt.
 */
export const WINDOW_MS = 1500;

let entity: string | null = null;
let at = -Infinity;
const amounts = new Map<string, string>();
const rings = new Map<string, number>();

/** Call right when the data changes; `entityId` is the entry the action created, if it created one. */
export function changed(entityId: string | null = null, now = performance.now()) {
  entity = entityId;
  at = now;
}

export const fresh = (now = performance.now()) => now - at < WINDOW_MS;

export const isNewRow = (id: string, now = performance.now()) => id === entity && fresh(now);

/** True when `slot` last showed something else than `value` and a change has just happened. */
export function amountChanged(slot: string, value: string, now = performance.now()) {
  const before = amounts.get(slot);
  return fresh(now) && before !== undefined && before !== value;
}

export function showAmount(slot: string, value: string) {
  amounts.set(slot, value);
}

/** Where a ring starts: at what it showed before if a change has just happened, otherwise already at `target`. */
export const ringFrom = (slot: string, target: number, now = performance.now()) => (fresh(now) ? (rings.get(slot) ?? target) : target);

export function showRing(slot: string, value: number) {
  rings.set(slot, value);
}
