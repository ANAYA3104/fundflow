// India writes 1,50,00,000 and says 1.5 crore: a comma after the first 3 digits, then after every 2
const moneyFormat = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });
const shortFormat = new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 });
const dateFormat = new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'UTC' });

const LAKH = 1_00_000;
const CRORE = 100 * LAKH;

/** 16640000 becomes "₹1,66,40,000.00". */
export const formatMoney = (amount) => moneyFormat.format(amount);

/** 85000000 becomes "₹8.5 Cr" and 250000 becomes "₹2.5 L". For big headline numbers only. */
export function formatCompact(amount) {
  if (Math.abs(amount) >= CRORE) return `₹${shortFormat.format(amount / CRORE)} Cr`;
  if (Math.abs(amount) >= LAKH) return `₹${shortFormat.format(amount / LAKH)} L`;
  return `₹${shortFormat.format(amount)}`;
}

/** 25000000 becomes "₹2,50,00,000 (2.5 crore)", to check a typed number for missing zeros. */
export function formatInWords(amount) {
  const digits = `₹${shortFormat.format(amount)}`;
  if (amount >= CRORE) return `${digits} (${shortFormat.format(amount / CRORE)} crore)`;
  if (amount >= LAKH) return `${digits} (${shortFormat.format(amount / LAKH)} lakh)`;
  return digits;
}

/** 2025-01-15 becomes "15 Jan 2025". */
export const formatDate = (isoDate) => dateFormat.format(new Date(isoDate));

export const formatPercent = (part, whole) => `${whole ? Math.round((part / whole) * 100) : 0}%`;

/** PARTIALLY_PAID becomes "Partially paid". */
export function formatLabel(code) {
  const words = code.toLowerCase().replaceAll('_', ' ');
  return (words.charAt(0).toUpperCase() + words.slice(1)).replace(/\bgp\b/, 'GP');
}

export const sum = (rows, field) => rows.reduce((total, row) => total + row[field], 0);

/** plural(1, 'investor') is "1 investor", plural(4, 'investor') is "4 investors". */
export const plural = (count, word) => `${count} ${word}${count === 1 ? '' : 's'}`;
