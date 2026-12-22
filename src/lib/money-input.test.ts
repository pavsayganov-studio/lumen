import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { MESSAGES } from "./i18n.ts";
import { MONEY_ERROR_KEY, amountInput, parseAmount, sameAmount } from "./money-input.ts";

// The same cases run on Android in MoneyTest.kt; change them only together.
// [typed text, currency, decimal places, a number (the amount) or the reason it is rejected]
const CASES: [string, string | null, number | null, number | string][] = [
  ["1,234.56", null, null, 1234.56],
  ["1.234,56", null, null, 1234.56],
  ["12 345,67", null, null, 12345.67],
  ["12\u00a0345,67", null, null, 12345.67],
  ["12\u202f345,67", null, null, 12345.67],
  ["12\u2009345,67", null, null, 12345.67],
  ["1,234,567.89", null, null, 1234567.89],
  ["1.234.567,89", null, null, 1234567.89],
  ["1,234,567", null, null, 1234567],
  ["1.234.567", null, null, 1234567],
  ["1 234", null, null, 1234],
  ["1 000 000", null, null, 1000000],
  ["12,5", null, null, 12.5],
  ["12.5", null, null, 12.5],
  ["0,5", null, null, 0.5],
  [".5", null, null, 0.5],
  [",5", null, null, 0.5],
  ["0", null, null, 0],
  ["-0", null, null, 0],
  ["1234", null, null, 1234],
  ["007", null, null, 7],
  ["  42  ", null, null, 42],
  ["999999999999.99", null, null, 999999999999.99],
  ["-500", null, null, -500],
  ["\u2212500", null, null, -500],
  ["-12,50", null, null, -12.5],
  ["-$12.50", "USD", null, -12.5],
  ["$-12.50", "USD", null, -12.5],
  ["- 5", null, null, -5],
  ["$1,250.00", null, null, 1250],
  ["$1,250.00", "USD", null, 1250],
  ["1.250,00 \u20ac", "EUR", null, 1250],
  ["1 250,75 \u20bd", "RUB", null, 1250.75],
  ["1 250,75 Br", "BYN", null, 1250.75],
  ["Br 1 250,75", "BYN", null, 1250.75],
  ["1 250,75 br", "BYN", null, 1250.75],
  ["1 250,75 BYN", "BYN", null, 1250.75],
  ["1 250,75 \u20b8", "KZT", null, 1250.75],
  ["1 250,75 so\u02bbm", "UZS", null, 1250.75],
  ["1 250,75 \u20bc", "AZN", null, 1250.75],
  ["1 250,75 \u058f", "AMD", null, 1250.75],
  ["1 250,75 \u20c0", "KGS", null, 1250.75],
  ["1 250,75 KGS", "KGS", null, 1250.75],
  ["1 250,75 SM", "TJS", null, 1250.75],
  ["1 250,75 TJS", "TJS", null, 1250.75],
  ["5 Br", null, null, 5],
  ["1,234", "USD", null, 1234],
  ["1.234", "EUR", null, 1234],
  ["1,234", "BYN", null, "precision"],
  ["1.234", "BYN", null, "precision"],
  ["1.234", "USD", null, "precision"],
  ["1,234", "EUR", null, "precision"],
  ["12,345", "BYN", null, "precision"],
  ["1234,567", "BYN", null, "precision"],
  ["0.123", "EUR", null, "precision"],
  ["0,125", "BYN", null, "precision"],
  ["1,234", null, null, "ambiguous"],
  ["1.234", null, null, "ambiguous"],
  ["12,345", null, null, "ambiguous"],
  ["1 234,567", "BYN", null, "precision"],
  ["1234,5678", null, 4, 1234.5678],
  ["12,5", null, 0, "precision"],
  ["12", null, 0, 12],
  ["", null, null, "empty"],
  ["   ", null, null, "empty"],
  ["12abc34", null, null, "invalid"],
  ["abc", null, null, "invalid"],
  ["1,2,3", null, null, "invalid"],
  ["1.2.3", null, null, "invalid"],
  ["1 2345", null, null, "invalid"],
  ["1 23", null, null, "invalid"],
  ["12 345 67", null, null, "invalid"],
  ["5-", null, null, "invalid"],
  ["--5", null, null, "invalid"],
  ["+5", null, null, "invalid"],
  ["5.", null, null, "invalid"],
  [",", null, null, "invalid"],
  ["$", null, null, "invalid"],
  ["Br", null, null, "invalid"],
  ["1,234.567,89", null, null, "invalid"],
  ["1.234,56.7", null, null, "invalid"],
  ["1,23.456", null, null, "invalid"],
  ["1 234.567,89", null, null, "invalid"],
  ["1 234,567,89", null, null, "invalid"],
  ["\u0663\u0664\u0665", null, null, "invalid"],
  ["1e5", null, null, "invalid"],
  ["Infinity", null, null, "invalid"],
  ["NaN", null, null, "invalid"],
  ["\t5", null, null, "invalid"],
  ["5\n", null, null, "invalid"],
  ["$5 \u20ac", null, null, "invalid"],
  ["-$-5", "USD", null, "invalid"],
  ["12 .5", null, null, "invalid"],
  ["1,000.5.0", null, null, "invalid"],
  ["$5", "BYN", null, "currency"],
  ["5 \u20ac", "USD", null, "currency"],
  ["5 Br", "RUB", null, "currency"],
  ["5 KGS", "TJS", null, "currency"],
  ["1000000000000", null, null, "large"],
  ["1,000,000,000,000.00", null, null, "large"],
  ["123456789012345", null, null, "large"],
  ["0.001", null, null, "precision"],
  ["0,005", "BYN", null, "precision"],
];

describe("money input", () => {
  it("reads every case", () => {
    const failures: string[] = [];
    for (const [raw, currency, digits, expected] of CASES) {
      const got = parseAmount(raw, { currency: currency ?? undefined, digits: digits ?? undefined });
      const same = typeof expected === "number" ? got.ok && got.value === expected : !got.ok && got.error === expected;
      if (!same) failures.push(`${JSON.stringify(raw)} ${currency}: expected ${expected}, got ${JSON.stringify(got)}`);
    }
    assert.deepEqual(failures, []);
  });

  it("has a message in every language for every reason", () => {
    for (const key of Object.values(MONEY_ERROR_KEY)) {
      for (const locale of ["en", "ru", "be"] as const) assert.ok(MESSAGES[locale][key], `${locale}: ${key}`);
    }
    for (const locale of ["en", "ru", "be"] as const) assert.ok(MESSAGES[locale].amountNegative, `${locale}: amountNegative`);
  });

  it("puts an amount back into an edit field the parser reads again", () => {
    assert.equal(amountInput(1250.5), "1250,5");
    assert.equal(amountInput(1000 / 3), "333,33");
    assert.equal(amountInput(100), "100");
    for (const n of [0, 0.5, 1250.75, 333.33, 999999999999.99]) {
      const back = parseAmount(amountInput(n), { currency: "EUR" });
      assert.ok(back.ok && back.value === n, String(n));
    }
  });

  it("recognises a field that still shows the stored value", () => {
    const older = 1000 / 3;
    assert.ok(sameAmount(amountInput(older), older));
    assert.ok(sameAmount(` ${amountInput(1250.5)} `, 1250.5));
    assert.ok(!sameAmount("333,34", older));
    assert.ok(!sameAmount("333,33", undefined));
    assert.ok(!sameAmount("", Number.NaN));
  });
});
