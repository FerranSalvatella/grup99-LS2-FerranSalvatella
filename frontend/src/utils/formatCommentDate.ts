// Shows a date and time from the API ("2026-11-28T20:05:00") as "28/11/2026 20:05"
function twoDigits(value: number): string {
  return value.toString().padStart(2, '0');
}

export function formatCommentDate(isoDate: string): string {
  const date = new Date(isoDate);
  const day = twoDigits(date.getDate());
  const month = twoDigits(date.getMonth() + 1);
  const hours = twoDigits(date.getHours());
  const minutes = twoDigits(date.getMinutes());
  return day + '/' + month + '/' + date.getFullYear() + ' ' + hours + ':' + minutes;
}
