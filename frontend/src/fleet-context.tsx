import { Client } from '@stomp/stompjs'
import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import {
  createGeofence,
  currentProfile,
  findNearest,
  ingestPing,
  listAlerts,
  listVehicles,
  markVehicle,
  registerVehicle,
  renameVehicle,
  type Alert,
  type DeskSession,
  type PingBroadcast,
  type Vehicle,
} from './api'
import type { FenceRing } from './FleetMap'

interface Toast {
  id: number
  tone: 'success' | 'error' | 'info'
  text: string
}

interface FleetState {
  session: DeskSession | null
  vehicles: Vehicle[]
  alerts: Alert[]
  fences: FenceRing[]
  nearest: Vehicle[]
  toasts: Toast[]
  signIn: (username: string, password: string) => Promise<void>
  signOut: () => void
  dismiss: (id: number) => void
  notify: (tone: Toast['tone'], text: string) => void
  register: (vehicleCode: string, displayName: string, driverName: string) => Promise<void>
  rename: (vehicleCode: string, displayName: string, driverName: string) => Promise<void>
  setAvailability: (vehicleCode: string, available: boolean) => Promise<void>
  sendPing: (vehicleCode: string, latitude: number, longitude: number, speedKph: number, headingDegrees: number) => Promise<void>
  drawFence: (fenceName: string, latitude: number, longitude: number, radiusMeters: number) => Promise<void>
  search: (latitude: number, longitude: number) => Promise<void>
}

const FleetContext = createContext<FleetState | null>(null)

export function useFleet(): FleetState {
  const value = useContext(FleetContext)
  if (!value) {
    throw new Error('Fleet desk is missing')
  }
  return value
}

export function FleetProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<DeskSession | null>(null)
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [alerts, setAlerts] = useState<Alert[]>([])
  const [fences, setFences] = useState<FenceRing[]>([])
  const [nearest, setNearest] = useState<Vehicle[]>([])
  const [toasts, setToasts] = useState<Toast[]>([])

  function notify(tone: Toast['tone'], text: string) {
    const id = Date.now() + Math.random()
    setToasts((current) => [...current, { id, tone, text }])
    window.setTimeout(() => dismiss(id), 4600)
  }

  function dismiss(id: number) {
    setToasts((current) => current.filter((toast) => toast.id !== id))
  }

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
            ? {
                ...vehicle,
                latitude: ping.latitude,
                longitude: ping.longitude,
                status: ping.status,
                statusLabel: ping.statusLabel,
                lastPingAt: ping.recordedAt,
              }
            : vehicle))
          void listAlerts(session).then(setAlerts).catch(() => undefined)
        })
      },
    })
    client.activate()
    return () => {
      void client.deactivate()
    }
  }, [session])

  async function refresh(current: DeskSession) {
    const [nextVehicles, nextAlerts] = await Promise.all([listVehicles(current), listAlerts(current)])
    setVehicles(nextVehicles)
    setAlerts(nextAlerts)
  }

  async function signIn(username: string, password: string) {
    try {
      const nextSession = await currentProfile({ username: username.trim(), password })
      await listVehicles(nextSession)
      setSession(nextSession)
      await refresh(nextSession)
    } catch (error) {
      notify('error', error instanceof Error ? error.message : 'Sign-in failed.')
    }
  }

  function signOut() {
    setSession(null)
    setVehicles([])
    setAlerts([])
    setFences([])
    setNearest([])
  }

  async function run(action: () => Promise<void>, done: string) {
    if (!session) {
      return
    }
    try {
      await action()
      await refresh(session)
      notify('success', done)
    } catch (error) {
      notify('error', error instanceof Error ? error.message : 'The fleet desk could not complete that.')
    }
  }

  const value: FleetState = {
    session,
    vehicles,
    alerts,
    fences,
    nearest,
    toasts,
    signIn,
    signOut,
    dismiss,
    notify,
    register: (vehicleCode, displayName, driverName) => run(
      () => registerVehicle(session!, vehicleCode, displayName, driverName),
      `${vehicleCode} is on the fleet.`,
    ),
    rename: (vehicleCode, displayName, driverName) => run(
      () => renameVehicle(session!, vehicleCode, displayName, driverName),
      `${vehicleCode} was updated.`,
    ),
    setAvailability: (vehicleCode, available) => run(
      () => markVehicle(session!, vehicleCode, available),
      available ? `${vehicleCode} is available.` : `${vehicleCode} is offline.`,
    ),
    sendPing: (vehicleCode, latitude, longitude, speedKph, headingDegrees) => run(
      () => ingestPing(session!, vehicleCode, latitude, longitude, speedKph, headingDegrees),
      `Ping accepted for ${vehicleCode}.`,
    ),
    drawFence: async (fenceName, latitude, longitude, radiusMeters) => {
      await run(async () => {
        await createGeofence(session!, fenceName, latitude, longitude, radiusMeters)
        setFences((current) => [...current.filter((fence) => fence.fenceName !== fenceName), {
          fenceName, latitude, longitude, radiusMeters,
        }])
      }, `${fenceName} is drawn.`)
    },
    search: async (latitude, longitude) => {
      if (!session) {
        return
      }
      try {
        setNearest(await findNearest(session, latitude, longitude, 5))
      } catch (error) {
        notify('error', error instanceof Error ? error.message : 'The search could not be completed.')
      }
    },
  }

  return <FleetContext.Provider value={value}>{children}</FleetContext.Provider>
}
