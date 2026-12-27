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
        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
      />
      {fences.map((fence) => (
        <Circle
          key={fence.fenceName}
          center={[fence.latitude, fence.longitude]}
          radius={fence.radiusMeters}
          pathOptions={{ color: '#e3a008', weight: 1, fillColor: '#e3a008', fillOpacity: 0.12 }}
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
            {vehicle.vehicleCode} · {vehicle.driverName} · {vehicle.statusLabel}
          </Popup>
        </CircleMarker>
      ))}
    </MapContainer>
  )
}
