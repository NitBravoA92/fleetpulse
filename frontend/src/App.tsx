import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { FleetProvider } from './fleet-context'
import { AlertsPage, DashboardPage, FencesPage, MapPage, NearestPage, PingsPage, SignIn, VehiclesPage } from './pages'
import { Shell, ToastStack } from './shell'

export default function App() {
  return (
    <BrowserRouter>
      <FleetProvider>
        <Routes>
          <Route path="/sign-in" element={<SignIn />} />
          <Route element={<Shell />}>
            <Route index element={<Navigate to="/map" replace />} />
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/map" element={<MapPage />} />
            <Route path="/vehicles" element={<VehiclesPage />} />
            <Route path="/pings" element={<PingsPage />} />
            <Route path="/fences" element={<FencesPage />} />
            <Route path="/nearest" element={<NearestPage />} />
            <Route path="/alerts" element={<AlertsPage />} />
          </Route>
        </Routes>
        <ToastStack />
      </FleetProvider>
    </BrowserRouter>
  )
}
