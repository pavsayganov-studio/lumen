/**
 * The one reader of typed amounts. The Android twin is `parseMoney` in Money.kt; both pass the same cases
 * (lumen.test.ts and MoneyTest.kt), so change one only together with the other.
 *
 * Accepted: an optional minus (- or U+2212), one currency sign or ISO code before or after the number, spaces
 * (regular, no-break, thin, narrow no-break) between digit groups, and "." or "," as the decimal mark.
 * Everything else is rejected with a reason, never turned into some other amount.
 */

/** Decimal places every supported currency has. More are rejected, never rounded away. */
export const MONEY_DIGITS = 2;

/** Whole-unit digits allowed. 12 keeps every amount in cents inside an exact number. */
const MAX_WHOLE_DIGITS = 12;

export type MoneyError = "empty" | "invalid" | "ambiguous" | "precision" | "large" | "currency";
export type MoneyParse = { ok: true; value: number } | { ok: false; error: MoneyError };

/** Currency sign or ISO code as typed, and the currency it means. Longest first, so "soʻm" is tried before "SM". */
const TOKENS: [string, string][] = (
  [
    ["USD", "USD"],
    ["EUR", "EUR"],
    ["RUB", "RUB"],
    ["BYN", "BYN"],
    ["KZT", "KZT"],
    ["UZS", "UZS"],
    ["AZN", "AZN"],
    ["AMD", "AMD"],
    ["KGS", "KGS"],
    ["TJS", "TJS"],
    ["$", "USD"],
    ["\u20AC", "EUR"],
    ["\u20BD", "RUB"],
    ["Br", "BYN"],
    ["\u20B8", "KZT"],
    ["so\u02BBm", "UZS"],
    ["\u20BC", "AZN"],
    ["\u058F", "AMD"],
    ["\u20C0", "KGS"],
    ["SM", "TJS"],
  ] as [string, string][]
).sort((a, b) => b[0].length - a[0].length);

/** The grouping mark a currency is written with, so a lone "1,234" or "1.234" can be read without guessing. */
const GROUP: Record<string, string> = { USD: ",", EUR: "." };
const SPACE_GROUP = "\u00A0";

const SPACES = " \u00A0\u2009\u202F";
const NUMBER = /^[0-9.,\u0020\u00A0\u2009\u202F]*[0-9]$/;
const FIRST_GROUP = /^[1-9][0-9]{0,2}$/;
const SPACE_CLASS = "[\\u0020\\u00A0\\u2009\\u202F]";

function trimSpaces(s: string) {
  let a = 0;
  let b = s.length;
  while (a < b && SPACES.includes(s[a])) a++;
  while (b > a && SPACES.includes(s[b - 1])) b--;
  return s.slice(a, b);
}

const bad = (error: MoneyError): MoneyParse => ({ ok: false, error });
const count = (s: string, c: string) => s.split(c).length - 1;
const matchStart = (s: string, t: string) => s.length >= t.length && s.slice(0, t.length).toLowerCase() === t.toLowerCase();
const matchEnd = (s: string, t: string) => s.length >= t.length && s.slice(s.length - t.length).toLowerCase() === t.toLowerCase();

/**
 * Reads a typed amount. `currency` (an ISO code) makes a typed sign for another currency an error and settles a lone
 * "1,234": it is a thousand-and-more only when the comma or point is that currency's grouping mark. Without a
 * currency such a number is "ambiguous". `digits` is the decimal places allowed.
 */
export function parseAmount(raw: string, options: { currency?: string; digits?: number } = {}): MoneyParse {
  const { currency, digits = MONEY_DIGITS } = options;
  let s = trimSpaces(raw);
  if (!s) return bad("empty");
  let negative = false;
  let signs = 0;
  const eatSign = () => {
    if (s[0] === "-" || s[0] === "\u2212") {
      signs++;
      negative = true;
      s = trimSpaces(s.slice(1));
    }
  };
  eatSign();
  let token: string | null = null;
  const before = TOKENS.find(([t]) => matchStart(s, t));
  if (before) {
    token = before[1];
    s = trimSpaces(s.slice(before[0].length));
    if (signs === 0) eatSign();
  }
  const after = TOKENS.find(([t]) => matchEnd(s, t));
  if (after) {
    if (token) return bad("invalid");
    token = after[1];
    s = trimSpaces(s.slice(0, s.length - after[0].length));
  }
  if (!s || !NUMBER.test(s)) return bad("invalid");

  const hasSpace = [...s].some((c) => SPACES.includes(c));
  const dots = count(s, ".");
  const commas = count(s, ",");
  let decimal: string | null = null;
  let group: string | null = null;
  if (dots > 0 && commas > 0) {
    if (hasSpace) return bad("invalid");
    decimal = s.lastIndexOf(".") > s.lastIndexOf(",") ? "." : ",";
    group = decimal === "." ? "," : ".";
    if (count(s, decimal) !== 1) return bad("invalid");
  } else if (dots + commas > 1) {
    if (hasSpace) return bad("invalid");
    group = dots > 0 ? "." : ",";
  } else if (dots + commas === 1) {
    const c = dots > 0 ? "." : ",";
    const i = s.indexOf(c);
    decimal = c;
    if (s.length - i - 1 === 3 && !hasSpace && FIRST_GROUP.test(s.slice(0, i))) {
      if (!currency || !TOKENS.some(([, iso]) => iso === currency)) return bad("ambiguous");
      if (c === (GROUP[currency] ?? SPACE_GROUP)) {
        decimal = null;
        group = c;
      }
    }
  }

  let whole = s;
  let fraction = "";
  if (decimal !== null) {
    const i = s.lastIndexOf(decimal);
    whole = s.slice(0, i);
    fraction = s.slice(i + 1);
    if (!/^[0-9]+$/.test(fraction)) return bad("invalid");
  }
  let wholeDigits = "0";
  if (whole !== "") {
    if (group !== null || hasSpace) {
      const mark = hasSpace ? SPACE_CLASS : group === "." ? "\\." : ",";
      if (!new RegExp(`^[1-9][0-9]{0,2}(${mark}[0-9]{3})+$`).test(whole)) return bad("invalid");
      wholeDigits = whole.replace(/[^0-9]/g, "");
    } else {
      wholeDigits = whole;
    }
  }

  if (fraction.length > digits) return bad("precision");
  const trimmed = wholeDigits.replace(/^0+/, "");
  if (trimmed.length > MAX_WHOLE_DIGITS) return bad("large");
  if (token && currency && token !== currency) return bad("currency");
  const value = Number(`${trimmed || "0"}.${fraction || "0"}`);
  return { ok: true, value: negative && value !== 0 ? -value : value };
}

/** The i18n key of the message for a rejected amount. */
export const MONEY_ERROR_KEY: Record<MoneyError, string> = {
  empty: "enterAmount",
  invalid: "amountInvalid",
  ambiguous: "amountAmbiguous",
  precision: "amountPrecision",
  large: "amountLarge",
  currency: "amountCurrency",
};

/** An amount as it is put back into an edit field: at most two decimals, no exponent, decimal comma. */
export function amountInput(n: number) {
  return String(Math.round(n * 100) / 100).replace(".", ",");
}

/**
 * True while a field still shows exactly what `amountInput` wrote for the stored value `original`. Then the stored value
 * is kept as it is, so opening a record and saving it never rounds an older value away.
 */
export function sameAmount(raw: string, original: number | undefined): original is number {
  return original !== undefined && Number.isFinite(original) && raw.trim() === amountInput(original);
}
