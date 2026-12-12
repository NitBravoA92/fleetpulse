import { Circle, CircleMarker, MapContainer, Popup, TileLayer } from 'react-leaflet'
import type { Vehicle } from './api'

export interface FenceRing {
  fenceName: string
  latitude: number
  longitude: number
  radiusMeters: number
}

interface FleetMapProps {
  vehicles: Vehicle[]
  fences: FenceRing[]
}

export function FleetMap({ vehicles, fences }: FleetMapProps) {
  const located = vehicles.filter((vehicle) => vehicle.latitude != null && vehicle.longitude != null)
  return (
    <MapContainer center={[40.71, -74]} zoom={11} className="map">
      <TileLayer
        attribution='&copy; OpenStreetMap'
        url="https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png"
      />
      {fences.map((fence) => (
        <Circle
          key={fence.fenceName}
          center={[fence.latitude, fence.longitude]}
          radius={fence.radiusMeters}
          pathOptions={{ color: '#7dcea0', weight: 1 }}
        />
      ))}
      {located.map((vehicle) => (
        <CircleMarker
          key={vehicle.vehicleCode}
          center={[vehicle.latitude as number, vehicle.longitude as number]}
          radius={9}
          pathOptions={{ color: '#f0c14a', fillColor: '#f0c14a', fillOpacity: 0.9 }}
        >
          <Popup>
            {vehicle.vehicleCode} · {vehicle.driverName} · {vehicle.status}
          </Popup>
        </CircleMarker>
      ))}
    </MapContainer>
  )
}
