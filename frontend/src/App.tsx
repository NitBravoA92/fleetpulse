import { useEffect, useState } from 'react'
import { Client } from '@stomp/stompjs'
import {
  createGeofence,
  findNearest,
  ingestPing,
  listAlerts,
  listVehicles,
  registerVehicle,
  type Alert,
  type DeskSession,
  type PingBroadcast,
  type Vehicle,
} from './api'
import { FleetMap, type FenceRing } from './FleetMap'

const accounts = [
  { username: 'dispatcher', password: 'dispatcher-secret', role: 'DISPATCHER' as const },
  { username: 'viewer', password: 'viewer-secret', role: 'VIEWER' as const },
]

export default function App() {
  const [username, setUsername] = useState('dispatcher')
  const [password, setPassword] = useState('dispatcher-secret')
  const [session, setSession] = useState<DeskSession | null>(null)
  const [notice, setNotice] = useState('')
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [alerts, setAlerts] = useState<Alert[]>([])
  const [fences, setFences] = useState<FenceRing[]>([])
  const [nearest, setNearest] = useState<Vehicle[]>([])
  const [vehicleCode, setVehicleCode] = useState('VAN-1')
  const [displayName, setDisplayName] = useState('North van')
  const [driverName, setDriverName] = useState('L. Perez')
  const [pingCode, setPingCode] = useState('VAN-1')
  const [latitude, setLatitude] = useState('40.71')
  const [longitude, setLongitude] = useState('-74.00')
  const [speedKph, setSpeedKph] = useState('42')
  const [headingDegrees, setHeadingDegrees] = useState('90')
  const [fenceName, setFenceName] = useState('Depot')
  const [fenceLatitude, setFenceLatitude] = useState('40.71')
  const [fenceLongitude, setFenceLongitude] = useState('-74.00')
  const [radiusMeters, setRadiusMeters] = useState('800')
  const [searchLatitude, setSearchLatitude] = useState('40.72')
  const [searchLongitude, setSearchLongitude] = useState('-74.01')

  useEffect(() => {
    if (!session) {
      return
    }
    const client = new Client({
      brokerURL: `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws`,
      reconnectDelay: 4000,
      onConnect: () => {
        client.subscribe('/topic/fleet', (message) => {
          const ping = JSON.parse(message.body) as PingBroadcast
          setVehicles((current) => current.map((vehicle) => vehicle.vehicleCode === ping.vehicleCode
            ? { ...vehicle, latitude: ping.latitude, longitude: ping.longitude, status: ping.status, lastPingAt: ping.recordedAt }
            : vehicle))
          void refreshAlerts(session)
        })
      },
    })
    client.activate()
    return () => {
      void client.deactivate()
    }
  }, [session])

  async function refreshVehicles(current: DeskSession) {
    setVehicles(await listVehicles(current))
  }

  async function refreshAlerts(current: DeskSession) {
    setAlerts(await listAlerts(current))
  }

  async function signIn() {
    const account = accounts.find((candidate) => candidate.username === username.trim())
    const nextSession: DeskSession = {
      username: username.trim(),
      password,
      role: account?.role ?? 'VIEWER',
    }
    try {
      await listVehicles(nextSession)
      setSession(nextSession)
      setNotice('')
      await refreshVehicles(nextSession)
      await refreshAlerts(nextSession)
    } catch (error) {
      setNotice(error instanceof Error ? error.message : 'Sign-in failed.')
    }
  }

  async function run(action: () => Promise<void>) {
    if (!session) {
      return
    }
    try {
      await action()
      await refreshVehicles(session)
      await refreshAlerts(session)
    } catch (error) {
      setNotice(error instanceof Error ? error.message : 'The fleet desk could not complete that.')
    }
  }

  const canWrite = session?.role === 'DISPATCHER'

  return (
    <div className="shell">
      <header className="top">
        <div>
          <p className="eyebrow">Live fleet</p>
          <h1>FleetPulse</h1>
        </div>
        {session && (
          <div className="who">
            <span>{session.username} · {session.role}</span>
            <button type="button" className="ghost" onClick={() => setSession(null)}>Sign out</button>
          </div>
        )}
      </header>
      {notice && <p className="notice">{notice}</p>}
      {!session && (
        <section className="card sign-in">
          <h2>Sign in</h2>
          <div className="row">
            {accounts.map((account) => (
              <button key={account.username} type="button" className="ghost" onClick={() => { setUsername(account.username); setPassword(account.password) }}>
                {account.username}
              </button>
            ))}
          </div>
          <label>Username <input value={username} onChange={(event) => setUsername(event.target.value)} /></label>
          <label>Password <input type="password" value={password} onChange={(event) => setPassword(event.target.value)} /></label>
          <button type="button" onClick={() => void signIn()}>Open the map</button>
        </section>
      )}
      {session && (
        <div className="layout">
          <FleetMap vehicles={vehicles} fences={fences} />
          <div className="stack">
            <section className="card">
              <h2>Vehicle</h2>
              <label>Code <input value={vehicleCode} onChange={(event) => setVehicleCode(event.target.value)} disabled={!canWrite} /></label>
              <label>Name <input value={displayName} onChange={(event) => setDisplayName(event.target.value)} disabled={!canWrite} /></label>
              <label>Driver <input value={driverName} onChange={(event) => setDriverName(event.target.value)} disabled={!canWrite} /></label>
              <button type="button" disabled={!canWrite} onClick={() => void run(() => registerVehicle(session, vehicleCode, displayName, driverName))}>Register</button>
              <ul>
                {vehicles.map((vehicle) => (
                  <li key={vehicle.vehicleCode}>{vehicle.vehicleCode} · {vehicle.status} · {vehicle.driverName}</li>
                ))}
              </ul>
            </section>
            <section className="card">
              <h2>Ping</h2>
              <label>Vehicle <input value={pingCode} onChange={(event) => setPingCode(event.target.value)} disabled={!canWrite} /></label>
              <label>Latitude <input value={latitude} onChange={(event) => setLatitude(event.target.value)} disabled={!canWrite} /></label>
              <label>Longitude <input value={longitude} onChange={(event) => setLongitude(event.target.value)} disabled={!canWrite} /></label>
              <label>Speed km/h <input value={speedKph} onChange={(event) => setSpeedKph(event.target.value)} disabled={!canWrite} /></label>
              <label>Heading <input value={headingDegrees} onChange={(event) => setHeadingDegrees(event.target.value)} disabled={!canWrite} /></label>
              <button type="button" disabled={!canWrite} onClick={() => void run(() => ingestPing(session, pingCode, Number(latitude), Number(longitude), Number(speedKph), Number(headingDegrees)))}>Send ping</button>
            </section>
            <section className="card">
              <h2>Geofence</h2>
              <label>Name <input value={fenceName} onChange={(event) => setFenceName(event.target.value)} disabled={!canWrite} /></label>
              <label>Latitude <input value={fenceLatitude} onChange={(event) => setFenceLatitude(event.target.value)} disabled={!canWrite} /></label>
              <label>Longitude <input value={fenceLongitude} onChange={(event) => setFenceLongitude(event.target.value)} disabled={!canWrite} /></label>
              <label>Radius meters <input value={radiusMeters} onChange={(event) => setRadiusMeters(event.target.value)} disabled={!canWrite} /></label>
              <button type="button" disabled={!canWrite} onClick={() => void run(async () => {
                await createGeofence(session, fenceName, Number(fenceLatitude), Number(fenceLongitude), Number(radiusMeters))
                setFences((current) => [...current.filter((fence) => fence.fenceName !== fenceName), {
                  fenceName,
                  latitude: Number(fenceLatitude),
                  longitude: Number(fenceLongitude),
                  radiusMeters: Number(radiusMeters),
                }])
              })}>Draw fence</button>
            </section>
            <section className="card">
              <h2>Nearest</h2>
              <label>Latitude <input value={searchLatitude} onChange={(event) => setSearchLatitude(event.target.value)} /></label>
              <label>Longitude <input value={searchLongitude} onChange={(event) => setSearchLongitude(event.target.value)} /></label>
              <button type="button" onClick={() => void findNearest(session, Number(searchLatitude), Number(searchLongitude), 5).then(setNearest).catch((error: unknown) => setNotice(error instanceof Error ? error.message : 'Search failed.'))}>Search</button>
              <ul>
                {nearest.map((vehicle) => <li key={vehicle.vehicleCode}>{vehicle.vehicleCode} · {vehicle.driverName}</li>)}
              </ul>
            </section>
            <section className="card">
              <h2>Alerts</h2>
              <ul>
                {alerts.map((alert) => (
                  <li key={`${alert.vehicleCode}-${alert.fenceName}-${alert.raisedAt}`}>{alert.vehicleCode} left {alert.fenceName}</li>
                ))}
              </ul>
            </section>
          </div>
        </div>
      )}
    </div>
  )
}
