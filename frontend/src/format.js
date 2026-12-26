const moneyFormat = new Intl.NumberFormat('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const compactFormat = new Intl.NumberFormat('en-US', { notation: 'compact', maximumFractionDigits: 1 });

export const formatMoney = (amount) => moneyFormat.format(amount);

/** 85000000 becomes "85M". For big headline numbers only. */
export const formatCompact = (amount) => compactFormat.format(amount);

export const formatPercent = (part, whole) => `${whole ? Math.round((part / whole) * 100) : 0}%`;

/** PARTIALLY_PAID becomes "Partially paid". */
export function formatLabel(code) {
  const words = code.toLowerCase().replaceAll('_', ' ');
  return (words.charAt(0).toUpperCase() + words.slice(1)).replace(/\bgp\b/, 'GP');
}

export const sum = (rows, field) => rows.reduce((total, row) => total + row[field], 0);

/** plural(1, 'investor') is "1 investor", plural(4, 'investor') is "4 investors". */
export const plural = (count, word) => `${count} ${word}${count === 1 ? '' : 's'}`;
