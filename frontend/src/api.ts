export interface DeskSession {
  username: string
  password: string
  role: 'DISPATCHER' | 'VIEWER'
  roleLabel: string
}

export interface Vehicle {
  vehicleCode: string
  displayName: string
  driverName: string
  status: string
  statusLabel: string
  latitude: number | null
  longitude: number | null
  lastPingAt: string | null
}

export interface Alert {
  vehicleCode: string
  fenceName: string
  raisedAt: string
  distanceMeters: number
  message: string
}

export interface PingBroadcast {
  vehicleCode: string
  latitude: number
  longitude: number
  speedKph: number
  headingDegrees: number
  recordedAt: string
  status: string
  statusLabel: string
}

function authorizationHeader(session: Pick<DeskSession, 'username' | 'password'>): HeadersInit {
  return { Authorization: `Basic ${btoa(`${session.username}:${session.password}`)}` }
}

async function readFailure(response: Response): Promise<string> {
  const body = await response.json().catch(() => null) as { detail?: string; code?: string } | null
  if (body?.detail) {
    return body.detail
  }
  if (response.status === 403) {
    return 'A viewer can watch the map, not change it.'
  }
  return 'The fleet desk could not complete that.'
}

export async function currentProfile(session: Pick<DeskSession, 'username' | 'password'>): Promise<DeskSession> {
  const response = await fetch('/api/v1/me', { headers: authorizationHeader(session) })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  const profile = await response.json() as { username: string; role: DeskSession['role']; roleLabel: string }
  return { username: session.username, password: session.password, role: profile.role, roleLabel: profile.roleLabel }
}

export async function listVehicles(session: DeskSession): Promise<Vehicle[]> {
  const response = await fetch('/api/v1/vehicles', { headers: authorizationHeader(session) })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  return response.json() as Promise<Vehicle[]>
}

export interface CountBucket {
  code: string
  label: string
  count: number
}

export interface FleetSummary {
  vehiclesByStatus: CountBucket[]
  openAlerts: number
}

export async function loadDashboard(session: DeskSession): Promise<FleetSummary> {
  const response = await fetch('/api/v1/dashboard', { headers: authorizationHeader(session) })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  return response.json() as Promise<FleetSummary>
}

export async function renameVehicle(session: DeskSession, vehicleCode: string, displayName: string, driverName: string): Promise<void> {
  const response = await fetch(`/api/v1/vehicles/${encodeURIComponent(vehicleCode)}`, {
    method: 'PUT',
    headers: { ...authorizationHeader(session), 'Content-Type': 'application/json' },
    body: JSON.stringify({ displayName, driverName }),
  })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
}

export async function markVehicle(session: DeskSession, vehicleCode: string, available: boolean): Promise<void> {
  const response = await fetch(`/api/v1/vehicles/${encodeURIComponent(vehicleCode)}/${available ? 'availability' : 'offline'}`, {
    method: 'POST',
    headers: authorizationHeader(session),
  })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
}

export async function registerVehicle(session: DeskSession, vehicleCode: string, displayName: string, driverName: string): Promise<void> {
  const response = await fetch('/api/v1/vehicles', {
    method: 'POST',
    headers: { ...authorizationHeader(session), 'Content-Type': 'application/json' },
    body: JSON.stringify({ vehicleCode, displayName, driverName }),
  })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
}

export async function ingestPing(session: DeskSession, vehicleCode: string, latitude: number, longitude: number, speedKph: number, headingDegrees: number): Promise<void> {
  const response = await fetch(`/api/v1/vehicles/${encodeURIComponent(vehicleCode)}/pings`, {
    method: 'POST',
    headers: { ...authorizationHeader(session), 'Content-Type': 'application/json' },
    body: JSON.stringify({ latitude, longitude, speedKph, headingDegrees }),
  })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
}

export async function findNearest(session: DeskSession, latitude: number, longitude: number, limit: number): Promise<Vehicle[]> {
  const params = new URLSearchParams({ latitude: String(latitude), longitude: String(longitude), limit: String(limit) })
  const response = await fetch(`/api/v1/vehicles/nearest?${params}`, { headers: authorizationHeader(session) })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  return response.json() as Promise<Vehicle[]>
}

export async function createGeofence(session: DeskSession, fenceName: string, latitude: number, longitude: number, radiusMeters: number): Promise<void> {
  const response = await fetch('/api/v1/geofences', {
    method: 'POST',
    headers: { ...authorizationHeader(session), 'Content-Type': 'application/json' },
    body: JSON.stringify({ fenceName, latitude, longitude, radiusMeters }),
  })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
}

export async function listAlerts(session: DeskSession): Promise<Alert[]> {
  const response = await fetch('/api/v1/alerts', { headers: authorizationHeader(session) })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  return response.json() as Promise<Alert[]>
}
