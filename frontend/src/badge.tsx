const tones: Record<string, string> = {
  AVAILABLE: 'good',
  ON_ROUTE: 'progress',
  OFFLINE: 'muted',
}

export function Badge({ code, label }: { code: string; label: string }) {
  return <span className="badge" data-tone={tones[code] ?? 'muted'}>{label}</span>
}
