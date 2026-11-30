import { MapContainer, TileLayer, Marker, Popup, Polyline, useMap } from 'react-leaflet'
import L from 'leaflet'
import { useEffect, useMemo } from 'react'

function makeNumberIcon(number) {
  return L.divIcon({
    className: 'routeMarkerWrap',
    html: `<div class="routeNumberMarker">${number}</div>`,
    iconSize: [34, 34],
    iconAnchor: [17, 17],
    popupAnchor: [0, -18]
  })
}

const startIcon = L.divIcon({
  className: 'routeMarkerWrap',
  html: '<div class="routeStartMarker"></div>',
  iconSize: [20, 20],
  iconAnchor: [10, 10],
  popupAnchor: [0, -10]
})

function FitBounds({ points }) {
  const map = useMap()
  useEffect(() => {
    if (points.length > 1) map.fitBounds(points, { padding: [45, 45] })
  }, [points, map])
  return null
}

function pointKey(point) {
  return `${point.name}|${point.latitude}|${point.longitude}`
}

export default function MapView({ source, destinations, routeGeometry, routeOrder }) {
  const markerPoints = [[source.latitude, source.longitude], ...destinations.map(d => [d.latitude, d.longitude])]
  const routePoints = (routeGeometry || []).map(p => [p[0], p[1]])
  const boundsPoints = routePoints.length ? routePoints : markerPoints

  const displayOrder = useMemo(() => {
    if (routeOrder?.length) return routeOrder
    return [...destinations].sort((a, b) => Number(b.priority) - Number(a.priority))
  }, [routeOrder, destinations])

  const sequenceMap = useMemo(() => {
    const map = new Map()
    displayOrder.forEach((d, index) => map.set(pointKey(d), index + 1))
    return map
  }, [displayOrder])

  return (
    <MapContainer center={[source.latitude, source.longitude]} zoom={12} className="map">
      <TileLayer attribution='&copy; OpenStreetMap contributors' url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
      <FitBounds points={boundsPoints} />

      <Marker position={[source.latitude, source.longitude]} icon={startIcon}>
        <Popup><b>START</b><br/>{source.name}</Popup>
      </Marker>

      {destinations.map((d, i) => {
        const sequence = sequenceMap.get(pointKey(d)) ?? i + 1
        return (
          <Marker key={`${d.name}-${i}`} position={[d.latitude, d.longitude]} icon={makeNumberIcon(sequence)}>
            <Popup>
              <b>STOP {sequence}</b><br/>{d.name}<br/>Priority: {d.priority}
            </Popup>
          </Marker>
        )
      })}

      {routePoints.length > 1 && <Polyline positions={routePoints} pathOptions={{ weight: 6, opacity: 0.85 }} />}
    </MapContainer>
  )
}
