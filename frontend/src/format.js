const moneyFormat = new Intl.NumberFormat('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export const formatMoney = (amount) => moneyFormat.format(amount);

/** PARTIALLY_PAID becomes "Partially paid". */
export function formatLabel(code) {
  const words = code.toLowerCase().replaceAll('_', ' ');
  return (words.charAt(0).toUpperCase() + words.slice(1)).replace(/\bgp\b/, 'GP');
}
