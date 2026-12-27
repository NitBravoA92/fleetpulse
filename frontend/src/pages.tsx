import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Navigate } from 'react-router-dom'
import { loadDashboard, type FleetSummary } from './api'
import { Badge } from './badge'
import { useFleet } from './fleet-context'
import { FleetMap } from './FleetMap'

export function SignIn() {
  const fleet = useFleet()
  const [username, setUsername] = useState('dispatcher')
  const [password, setPassword] = useState('dispatcher-secret')
  const accounts = [
    { username: 'dispatcher', password: 'dispatcher-secret' },
    { username: 'viewer', password: 'viewer-secret' },
  ]

  async function submit() {
    await fleet.signIn(username, password)
  }

  if (fleet.session) {
    return <Navigate to="/map" replace />
  }

  return (
    <section className="sign-in-screen">
      <form className="card sign-in" onSubmit={(event) => { event.preventDefault(); void submit() }}>
        <p className="eyebrow">Live fleet</p>
        <h1>FleetPulse</h1>
        <div className="account-grid">
          {accounts.map((account) => (
            <button key={account.username} type="button" className="ghost" onClick={() => { setUsername(account.username); setPassword(account.password) }}>
              {account.username}
            </button>
          ))}
        </div>
        <label>Username <input value={username} onChange={(event) => setUsername(event.target.value)} /></label>
        <label>Password <input type="password" value={password} onChange={(event) => setPassword(event.target.value)} /></label>
        <button type="submit">Open the map</button>
      </form>
    </section>
  )
}

export function MapPage() {
  const fleet = useFleet()
  return (
    <div className="map-layout">
      <FleetMap vehicles={fleet.vehicles} fences={fleet.fences} />
      <aside className="stack">
        <h2>On the map</h2>
        {fleet.vehicles.map((vehicle) => (
          <div key={vehicle.vehicleCode} className="legend-item">
            <div>
              <strong>{vehicle.displayName}</strong>
              <p className="muted">{vehicle.driverName}</p>
            </div>
            <Badge code={vehicle.status} label={vehicle.statusLabel} />
          </div>
        ))}
        {fleet.vehicles.length === 0 && <p className="empty">No vehicles yet.</p>}
      </aside>
    </div>
  )
}

export function DashboardPage() {
  const fleet = useFleet()
  const [summary, setSummary] = useState<FleetSummary | null>(null)
  useEffect(() => {
    if (!fleet.session) {
      return
    }
    void loadDashboard(fleet.session).then(setSummary).catch((error: unknown) => {
      fleet.notify('error', error instanceof Error ? error.message : 'The dashboard is not available.')
    })
  }, [fleet.session, fleet.vehicles, fleet.alerts])
  const buckets = summary?.vehiclesByStatus ?? []
  const largest = Math.max(...buckets.map((bucket) => bucket.count), 1)
  return (
    <>
      <header className="page-head"><div><p className="eyebrow">Fleet</p><h1>Dashboard</h1></div></header>
      <section className="metrics">
        <article className="card metric"><p className="eyebrow">Vehicles</p><strong>{fleet.vehicles.length}</strong></article>
        <article className="card metric"><p className="eyebrow">Open alerts</p><strong>{summary?.openAlerts ?? 0}</strong></article>
      </section>
      <article className="card">
        <h2>Vehicles by status</h2>
        {buckets.map((bucket) => (
          <div className="bar-row" key={bucket.code}>
            <span>{bucket.label}</span>
            <div className="bar-track"><div className="bar" style={{ width: `${bucket.count === 0 ? 0 : Math.max(6, (bucket.count / largest) * 100)}%` }} /></div>
            <span>{bucket.count}</span>
          </div>
        ))}
      </article>
    </>
  )
}

export function VehiclesPage() {
  const fleet = useFleet()
  const canWrite = fleet.session?.role === 'DISPATCHER'
  const dialog = useRef<HTMLDialogElement>(null)
  const [mode, setMode] = useState<'register' | 'edit'>('register')
  const [vehicleCode, setVehicleCode] = useState('VAN-1')
  const [displayName, setDisplayName] = useState('North van')
  const [driverName, setDriverName] = useState('L. Perez')

  function openRegister() {
    setMode('register')
    setVehicleCode('VAN-1')
    setDisplayName('North van')
    setDriverName('L. Perez')
    dialog.current?.showModal()
  }

  function openEdit(code: string, name: string, driver: string) {
    setMode('edit')
    setVehicleCode(code)
    setDisplayName(name)
    setDriverName(driver)
    dialog.current?.showModal()
  }

  async function save(event: FormEvent) {
    event.preventDefault()
    if (mode === 'register') {
      await fleet.register(vehicleCode, displayName, driverName)
    } else {
      await fleet.rename(vehicleCode, displayName, driverName)
    }
    dialog.current?.close()
  }

  return (
    <>
      <header className="page-head">
        <div><p className="eyebrow">Fleet</p><h1>Vehicles</h1></div>
        {canWrite && <button type="button" onClick={openRegister}>Register vehicle</button>}
      </header>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Code</th><th>Name</th><th>Driver</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {fleet.vehicles.map((vehicle) => (
              <tr key={vehicle.vehicleCode}>
                <td>{vehicle.vehicleCode}</td>
                <td>{vehicle.displayName}</td>
                <td>{vehicle.driverName}</td>
                <td><Badge code={vehicle.status} label={vehicle.statusLabel} /></td>
                <td className="actions">
                  {canWrite && (
                    <>
                      <button type="button" className="ghost small" onClick={() => openEdit(vehicle.vehicleCode, vehicle.displayName, vehicle.driverName)}>Edit</button>
                      {vehicle.status !== 'OFFLINE' && <button type="button" className="ghost small" onClick={() => void fleet.setAvailability(vehicle.vehicleCode, false)}>Offline</button>}
                      {vehicle.status !== 'AVAILABLE' && <button type="button" className="ghost small" onClick={() => void fleet.setAvailability(vehicle.vehicleCode, true)}>Available</button>}
                    </>
                  )}
                </td>
              </tr>
            ))}
            {fleet.vehicles.length === 0 && <tr><td colSpan={5} className="empty">No vehicles on the fleet yet.</td></tr>}
          </tbody>
        </table>
      </div>
      <dialog ref={dialog}>
        <form onSubmit={(event) => void save(event)}>
          <h2>{mode === 'register' ? 'Register vehicle' : 'Edit vehicle'}</h2>
          <label>Code <input value={vehicleCode} disabled={mode === 'edit'} onChange={(event) => setVehicleCode(event.target.value)} /></label>
          <label>Name <input value={displayName} onChange={(event) => setDisplayName(event.target.value)} /></label>
          <label>Driver <input value={driverName} onChange={(event) => setDriverName(event.target.value)} /></label>
          <div className="actions">
            <button type="submit">Save</button>
            <button type="button" className="ghost" onClick={() => dialog.current?.close()}>Cancel</button>
          </div>
        </form>
      </dialog>
    </>
  )
}

export function PingsPage() {
  const fleet = useFleet()
  const [vehicleCode, setVehicleCode] = useState(fleet.vehicles[0]?.vehicleCode ?? 'VAN-1')
  const [latitude, setLatitude] = useState('40.71')
  const [longitude, setLongitude] = useState('-74.00')
  const [speedKph, setSpeedKph] = useState('42')
  const [headingDegrees, setHeadingDegrees] = useState('90')
  return (
    <>
      <header className="page-head"><div><p className="eyebrow">Tracking</p><h1>Send a ping</h1></div></header>
      <form className="card" onSubmit={(event) => {
        event.preventDefault()
        void fleet.sendPing(vehicleCode, Number(latitude), Number(longitude), Number(speedKph), Number(headingDegrees))
      }}>
        <div className="form-grid">
          <label>Vehicle
            <select value={vehicleCode} onChange={(event) => setVehicleCode(event.target.value)}>
              {fleet.vehicles.map((vehicle) => (
                <option key={vehicle.vehicleCode} value={vehicle.vehicleCode}>{vehicle.displayName}</option>
              ))}
              {fleet.vehicles.length === 0 && <option value={vehicleCode}>{vehicleCode}</option>}
            </select>
          </label>
          <label>Speed km/h <input value={speedKph} onChange={(event) => setSpeedKph(event.target.value)} /></label>
          <label>Latitude <input value={latitude} onChange={(event) => setLatitude(event.target.value)} /></label>
          <label>Longitude <input value={longitude} onChange={(event) => setLongitude(event.target.value)} /></label>
          <label>Heading <input value={headingDegrees} onChange={(event) => setHeadingDegrees(event.target.value)} /></label>
        </div>
        <button type="submit">Send ping</button>
      </form>
    </>
  )
}

export function FencesPage() {
  const fleet = useFleet()
  const dialog = useRef<HTMLDialogElement>(null)
  const [fenceName, setFenceName] = useState('Depot')
  const [latitude, setLatitude] = useState('40.71')
  const [longitude, setLongitude] = useState('-74.00')
  const [radiusMeters, setRadiusMeters] = useState('800')
  return (
    <>
      <header className="page-head">
        <div><p className="eyebrow">Geofences</p><h1>Fences</h1></div>
        <button type="button" onClick={() => dialog.current?.showModal()}>Draw fence</button>
      </header>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Name</th><th>Radius</th><th>Latitude</th><th>Longitude</th></tr></thead>
          <tbody>
            {fleet.fences.map((fence) => (
              <tr key={fence.fenceName}>
                <td>{fence.fenceName}</td>
                <td>{fence.radiusMeters} m</td>
                <td>{fence.latitude}</td>
                <td>{fence.longitude}</td>
              </tr>
            ))}
            {fleet.fences.length === 0 && <tr><td colSpan={4} className="empty">Fences drawn in this session appear here and on the map.</td></tr>}
          </tbody>
        </table>
      </div>
      <dialog ref={dialog}>
        <form onSubmit={(event) => {
          event.preventDefault()
          void fleet.drawFence(fenceName, Number(latitude), Number(longitude), Number(radiusMeters))
          dialog.current?.close()
        }}>
          <h2>Draw fence</h2>
          <label>Name <input value={fenceName} onChange={(event) => setFenceName(event.target.value)} /></label>
          <label>Radius meters <input value={radiusMeters} onChange={(event) => setRadiusMeters(event.target.value)} /></label>
          <label>Latitude <input value={latitude} onChange={(event) => setLatitude(event.target.value)} /></label>
          <label>Longitude <input value={longitude} onChange={(event) => setLongitude(event.target.value)} /></label>
          <div className="actions">
            <button type="submit">Save</button>
            <button type="button" className="ghost" onClick={() => dialog.current?.close()}>Cancel</button>
          </div>
        </form>
      </dialog>
    </>
  )
}

export function NearestPage() {
  const fleet = useFleet()
  const [latitude, setLatitude] = useState('40.72')
  const [longitude, setLongitude] = useState('-74.01')
  return (
    <>
      <header className="page-head"><div><p className="eyebrow">Dispatch</p><h1>Nearest vehicles</h1></div></header>
      <form className="card" onSubmit={(event) => { event.preventDefault(); void fleet.search(Number(latitude), Number(longitude)) }}>
        <div className="form-grid">
          <label>Latitude <input value={latitude} onChange={(event) => setLatitude(event.target.value)} /></label>
          <label>Longitude <input value={longitude} onChange={(event) => setLongitude(event.target.value)} /></label>
        </div>
        <button type="submit">Search</button>
      </form>
      <div className="table-wrap" style={{ marginTop: 16 }}>
        <table>
          <thead><tr><th>Vehicle</th><th>Driver</th><th>Status</th></tr></thead>
          <tbody>
            {fleet.nearest.map((vehicle) => (
              <tr key={vehicle.vehicleCode}>
                <td>{vehicle.displayName}</td>
                <td>{vehicle.driverName}</td>
                <td><Badge code={vehicle.status} label={vehicle.statusLabel} /></td>
              </tr>
            ))}
            {fleet.nearest.length === 0 && <tr><td colSpan={3} className="empty">Search to list the nearest vehicles.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  )
}

export function AlertsPage() {
  const fleet = useFleet()
  return (
    <>
      <header className="page-head"><div><p className="eyebrow">Watch</p><h1>Alerts</h1></div></header>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Vehicle</th><th>Fence</th><th>Distance</th><th>Message</th></tr></thead>
          <tbody>
            {fleet.alerts.map((alert) => (
              <tr key={`${alert.vehicleCode}-${alert.fenceName}-${alert.raisedAt}`}>
                <td>{alert.vehicleCode}</td>
                <td>{alert.fenceName}</td>
                <td>{Math.round(alert.distanceMeters)} m</td>
                <td>{alert.message}</td>
              </tr>
            ))}
            {fleet.alerts.length === 0 && <tr><td colSpan={4} className="empty">No open alerts.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  )
}
