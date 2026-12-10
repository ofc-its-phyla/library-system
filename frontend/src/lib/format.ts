// Dates in Addis Ababa time and money in ETB (CLAUDE.md section 13).
const dateTime = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'Africa/Addis_Ababa',
  dateStyle: 'medium',
  timeStyle: 'short',
});

const money = new Intl.NumberFormat('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export function formatDateTime(iso: string): string {
  return dateTime.format(new Date(iso));
}

/** "ETB 1,250.00" */
export function formatEtb(amount: number | string): string {
  return `ETB ${money.format(Number(amount))}`;
}
