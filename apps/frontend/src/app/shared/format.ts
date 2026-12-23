const euro = new Intl.NumberFormat('es-ES', {
  style: 'currency',
  currency: 'EUR',
});

export function money(value: number | string | null | undefined): string {
  return euro.format(Number(value ?? 0));
}

export function shortDate(value: string | null | undefined): string {
  if (!value) {
    return '';
  }
  return new Intl.DateTimeFormat('es-ES', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(value));
}
