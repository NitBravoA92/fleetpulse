import { NavLink, Navigate, Outlet } from 'react-router-dom'
import { useFleet } from './fleet-context'

const links = [
  { to: '/dashboard', label: 'Dashboard', viewer: true },
  { to: '/map', label: 'Map', viewer: true },
  { to: '/vehicles', label: 'Vehicles', viewer: true },
  { to: '/pings', label: 'Pings', viewer: false },
  { to: '/fences', label: 'Fences', viewer: false },
  { to: '/nearest', label: 'Nearest', viewer: true },
  { to: '/alerts', label: 'Alerts', viewer: true },
]

export function Shell() {
  const fleet = useFleet()
  if (!fleet.session) {
    return <Navigate to="/sign-in" replace />
  }
  const visible = links.filter((link) => fleet.session?.role === 'DISPATCHER' || link.viewer)
  return (
    <div className="app">
      <aside>
        <div className="brand">
          <p className="eyebrow">Live fleet</p>
          <strong>FleetPulse</strong>
          <span>{fleet.session.username}</span>
          <span className="role">{fleet.session.roleLabel}</span>
        </div>
        <nav>
          {visible.map((link) => (
            <NavLink key={link.to} to={link.to} className={({ isActive }) => isActive ? 'active' : ''}>{link.label}</NavLink>
          ))}
        </nav>
        <button type="button" className="ghost" onClick={fleet.signOut}>Sign out</button>
      </aside>
      <main>
        <Outlet />
      </main>
    </div>
  )
}

export function ToastStack() {
  const fleet = useFleet()
  return (
    <div className="toasts" aria-live="polite">
      {fleet.toasts.map((toast) => (
        <button key={toast.id} type="button" className={`toast ${toast.tone}`} onClick={() => fleet.dismiss(toast.id)}>
          {toast.text}
        </button>
      ))}
    </div>
  )
}
