import { useEffect, useMemo, useState } from 'react'
import { geocode, optimizeRoute, saveRoute, searchLocations } from './services/api'
import MapView from './components/MapView'

const defaultSource = { name: 'Hyderabad', latitude: 17.385044, longitude: 78.486671 }

function SuggestionList({ items, onSelect }) {
  return (
    <div className="suggestions">
      {items.map((item, index) => (
        <button className="suggestion" key={`${item.latitude}-${item.longitude}-${index}`} onMouseDown={e => e.preventDefault()} onClick={() => onSelect(item)}>
          <span className="suggestionPin">⌖</span>
          <span className="suggestionText">{item.name}</span>
        </button>
      ))}
    </div>
  )
}

export default function App() {
  const [source, setSource] = useState(defaultSource)
  const [sourceText, setSourceText] = useState('Hyderabad')
  const [destinations, setDestinations] = useState([
    { name: 'Charminar', latitude: 17.3616, longitude: 78.4747, priority: 5 },
    { name: 'Golconda Fort', latitude: 17.3833, longitude: 78.4011, priority: 3 },
    { name: 'Hussain Sagar', latitude: 17.4239, longitude: 78.4738, priority: 2 }
  ])
  const [destinationText, setDestinationText] = useState('')
  const [priority, setPriority] = useState(3)
  const [traffic, setTraffic] = useState('AUTO')
  const [result, setResult] = useState(null)
  const [loading, setLoading] = useState(false)
  const [message, setMessage] = useState('')
  const [locationLoading, setLocationLoading] = useState(false)
  const [sourceSuggestions, setSourceSuggestions] = useState([])
  const [destinationSuggestions, setDestinationSuggestions] = useState([])
  const [activeSearch, setActiveSearch] = useState(null)
  const [searching, setSearching] = useState(false)

  useEffect(() => {
    const query = sourceText.trim()
    if (activeSearch !== 'source' || query.length < 2) {
      setSourceSuggestions([])
      return
    }
    const timer = setTimeout(async () => {
      try {
        setSearching(true)
        setSourceSuggestions(await searchLocations(query, 10))
      } catch {
        setSourceSuggestions([])
      } finally {
        setSearching(false)
      }
    }, 300)
    return () => clearTimeout(timer)
  }, [sourceText, activeSearch])

  useEffect(() => {
    const query = destinationText.trim()
    if (activeSearch !== 'destination' || query.length < 2) {
      setDestinationSuggestions([])
      return
    }
    const timer = setTimeout(async () => {
      try {
        setSearching(true)
        setDestinationSuggestions(await searchLocations(query, 10))
      } catch {
        setDestinationSuggestions([])
      } finally {
        setSearching(false)
      }
    }, 300)
    return () => clearTimeout(timer)
  }, [destinationText, activeSearch])

  function chooseSource(location) {
    setSource({ name: location.name, latitude: location.latitude, longitude: location.longitude })
    setSourceText(location.name)
    setSourceSuggestions([])
    setActiveSearch(null)
    setMessage('Starting location selected.')
  }

  function chooseDestination(location) {
    setDestinations(ds => [...ds, { name: location.name, latitude: location.latitude, longitude: location.longitude, priority: Number(priority) }])
    setDestinationText('')
    setDestinationSuggestions([])
    setActiveSearch(null)
    setMessage('Destination added.')
  }

  function useMyLocation() {
    if (!navigator.geolocation) {
      setMessage('Your browser does not support device location.')
      return
    }
    setLocationLoading(true)
    navigator.geolocation.getCurrentPosition(
      async (position) => {
        const { latitude, longitude } = position.coords
        try {
          const x = await geocode(`${latitude}, ${longitude}`)
          setSource({ ...x, name: 'My Current Location' })
          setSourceText('My Current Location')
          setMessage('Starting location updated from your device.')
        } catch {
          setSource({ name: 'My Current Location', latitude, longitude })
          setSourceText('My Current Location')
          setMessage('Device location obtained.')
        } finally {
          setLocationLoading(false)
        }
      },
      (error) => {
        setLocationLoading(false)
        setMessage(`Could not get device location: ${error.message}`)
      },
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 60000 }
    )
  }


  async function findSource() {
    try {
      const x = await geocode(sourceText)
      setSource(x)
      setSourceText(x.name)
      setSourceSuggestions([])
      setActiveSearch(null)
      setMessage('Source location found.')
    } catch (e) { setMessage(e.response?.data?.message || e.message) }
  }

  async function addDestination() {
    if (!destinationText.trim()) return
    try {
      const x = await geocode(destinationText)
      setDestinations([...destinations, { ...x, priority: Number(priority) }])
      setDestinationText('')
      setDestinationSuggestions([])
      setActiveSearch(null)
      setMessage('Destination added.')
    } catch (e) { setMessage(e.response?.data?.message || e.message) }
  }

  function updatePriority(index, value) {
    setDestinations(ds => ds.map((d, i) => i === index ? { ...d, priority: Number(value) } : d))
  }

  function removeDestination(index) {
    setDestinations(ds => ds.filter((_, i) => i !== index))
  }

  async function optimize() {
    if (destinations.length < 2) {
      setMessage('Add at least two destinations.')
      return
    }
    setLoading(true)
    setMessage('')
    try {
      const data = await optimizeRoute({ source, destinations })
      setResult(data)
      setMessage('Route optimized successfully.')
    } catch (e) {
      setMessage(e.response?.data?.message || 'Optimization failed. Is the backend running?')
    } finally { setLoading(false) }
  }

  async function save() {
    try {
      await saveRoute({ source, destinations })
      setMessage('Route saved to MongoDB.')
    } catch (e) { setMessage(e.response?.data?.message || e.message) }
  }


  const shownRoute = result?.priorityAwareOrder || destinations
  const routeGeometry = result?.priorityAwareGeometry || []

  const stats = useMemo(() => result ? [
    ['Distance', `${result.priorityAwareDistanceKm} km`],
    ['Estimated time', `${result.priorityAwareTravelMinutes} min`],
    //['Estimated time', `NA`],
    ['Priority violations', result.priorityAwareViolations],
  ] : [], [result])

  return (
    <div className="app">
      <header>
        <div>
          <span className="eyebrow">BTECH CAPSTONE</span>
          <h1>Smart Route Optimizer</h1>
          <p>Priority-aware multi-stop routing with TomTom traffic-aware travel-time estimates.</p>
        </div>
        <div className="badge">React + Spring Boot + MongoDB</div>
      </header>

      <main className="grid">
        <section className="panel controls">
          <h2>Plan your trip</h2>

          <label>Starting location</label>
          <div className={`searchBox ${activeSearch === 'source' ? 'searchBoxActive' : ''}`}>
            <div className="row">
              <input value={sourceText}
                onFocus={() => setActiveSearch('source')}
                onChange={e => { setSourceText(e.target.value); setActiveSearch('source') }}
                onKeyDown={e => e.key === 'Enter' && findSource()}
                placeholder="Starting location"/>
              <button onClick={findSource}>Find</button>
            </div>
            {activeSearch === 'source' && sourceSuggestions.length > 0 && (
              <SuggestionList items={sourceSuggestions} onSelect={chooseSource} />
            )}
          </div>
          <button className="locationButton" onClick={useMyLocation} disabled={locationLoading}>
            {locationLoading ? 'Locating…' : 'Use My Location'}
          </button>

          <label>Add destination</label>
          <div className={`searchBox ${activeSearch === 'destination' ? 'searchBoxActive' : ''}`}>
            <div className="row">
              <input value={destinationText}
                onFocus={() => setActiveSearch('destination')}
                onChange={e => { setDestinationText(e.target.value); setActiveSearch('destination') }}
                onKeyDown={e => e.key === 'Enter' && addDestination()}
                placeholder="e.g. Secunderabad"/>
              <button onClick={addDestination}>Add</button>
            </div>
            {activeSearch === 'destination' && destinationSuggestions.length > 0 && (
              <SuggestionList items={destinationSuggestions} onSelect={chooseDestination} />
            )}
          </div>

          <div className="priorityTip">
            <b>Automatic context</b>
            <span>Current weather and predicted traffic are fetched automatically when you optimize the route.</span>
          </div>

          <div className="stops">
            {destinations.map((d, i) => (
              <div className="stop" key={`${d.name}-${i}`}>
                <div className="stopnum">{i + 1}</div>
                <div className="stopinfo"><b>{d.name}</b><small>{d.latitude.toFixed(4)}, {d.longitude.toFixed(4)}</small></div>
                <select value={d.priority} onChange={e => updatePriority(i, e.target.value)}>
                  {[5,4,3,2,1].map(v => <option key={v} value={v}>P{v}</option>)}
                </select>
                <button className="danger" onClick={() => removeDestination(i)}>×</button>
              </div>
            ))}
          </div>

          <div className="actions">
            <button className="primary" disabled={loading} onClick={optimize}>
              {loading ? 'Optimizing…' : 'Optimize Route'}
            </button>
            <button disabled={!result} onClick={save}>Save to MongoDB</button>
            <a className="buttonLink" href={result?.googleMapsUrl || '#'} target="_blank" rel="noopener noreferrer" aria-disabled={!result?.googleMapsUrl} onClick={e => { if (!result?.googleMapsUrl) e.preventDefault() }}>Open in Google Maps</a>
          </div>
          {message && <div className="message">{message}</div>}
        </section>

        <section className="mapPanel">
          <div className="mapNote">Road-following route · OSRM + OpenStreetMap</div>
          <MapView source={source} destinations={destinations} routeGeometry={routeGeometry} routeOrder={shownRoute}/>
        </section>

        {result && <section className="panel results">
          <div className="resultsHead">
            <div><span className="eyebrow">OPTIMIZATION RESULT</span><h2>Priority-aware route</h2></div>
            <span className="traffic">{result.trafficLevel} TRAFFIC</span>
          </div>
          <div className="stats">
            {stats.map(([a,b]) => <div className="stat" key={a}><small>{a}</small><strong>{b}</strong></div>)}
          </div>
          <div className="contextGrid">
            <div className="contextCard">
              <small>Predicted traffic</small>
              <strong>{result.trafficLevel}</strong>
              <span>Score {result.trafficScore} · Confidence {result.trafficConfidence}%</span>
            </div>
            <div className="contextCard">
              <small>Current weather</small>
              <strong>{result.weatherTemperatureC}°C</strong>
              <span>{result.weatherPrecipitationProbability}% rain · {result.weatherWindKmh} km/h wind</span>
            </div>
            <div className="contextCard">
              <small>Weather factor</small>
              <strong>{result.weatherFactor}×</strong>
              <span>Automatically used in prediction</span>
            </div>
          </div>

          <div className="conditions">
            <div className="condition"><small>Predicted traffic</small><b>{result.predictedTraffic}</b><span>{Math.round(result.trafficConfidence * 100)}% model confidence</span></div>
            <div className="condition"><small>Weather</small><b>{result.weather?.condition || 'Unavailable'}</b><span>{result.weather ? `${result.weather.temperatureC}°C · ${result.weather.precipitationProbability}% rain chance · ${result.weather.windSpeedKmh} km/h wind` : ''}</span></div>
          </div>

          <div className="columns">
            <div>
              <h3>Priority-aware order</h3>
              <ol>{result.priorityAwareOrder.map((d, i) => <li key={i}><b>{d.name}</b><span>Priority {d.priority}</span></li>)}</ol>
            </div>
            <div>
              <h3>Distance-based order</h3>
              <ol>{result.distanceBasedOrder.map((d, i) => <li key={i}><b>{d.name}</b><span>Priority {d.priority}</span></li>)}</ol>
            </div>
          </div>

          <div className="comparison">
            <div><small>Distance-based</small><b>{result.distanceBasedDistanceKm} km · {result.distanceBasedTravelMinutes} min</b></div>
            <div><small>Priority-aware</small><b>{result.priorityAwareDistanceKm} km · {result.priorityAwareTravelMinutes} min</b></div>
            <div><small>Prediction</small><b>{result.predictedPriorityAwareMinutes} min</b></div>
          </div>
          <div className="mlStatus">
            <b>Travel-time prediction: {result.mlPredictionStatus || 'OSRM_BASELINE'}</b>
            <span>{result.mlPredictionMessage || 'Start and train the local ML service to enable model predictions.'}</span>
            {result.osrmBaseDurationMinutes != null && <small>OSRM base duration: {result.osrmBaseDurationMinutes} min</small>}
          </div>

          <div className="tomtomEtaPanel">
            <div className="tomtomEtaHeader">
              <div><small>TOMTOM TRAFFIC-AWARE ETA</small>
                <h3>{result.tomtomDurationMinutes != null ? `${result.tomtomDurationMinutes} min` : 'Not available'}</h3>
              </div>
              <span className={`tomtomStatus ${result.tomtomStatus === 'AVAILABLE' ? 'available' : ''}`}>
                {result.tomtomStatus || 'NOT_CONFIGURED'}
              </span>
            </div>
            {result.tomtomDistanceKm != null && <div className="tomtomMeta">
              <span>TomTom distance: {result.tomtomDistanceKm} km</span>
              {result.tomtomNoTrafficDurationMinutes != null && <span>Without traffic: {result.tomtomNoTrafficDurationMinutes} min</span>}
              {result.tomtomTrafficDelayMinutes != null && <span>Traffic delay: {result.tomtomTrafficDelayMinutes} min</span>}
            </div>}
            <p>{result.tomtomMessage || 'Configure TOMTOM_API_KEY in the backend environment to enable TomTom ETA.'}</p>
            <small>TomTom uses the exact priority-aware stop order selected by your optimizer.</small>
          </div>
          <p className="explain">{result.explanation}</p>
        </section>}
      </main>

      <footer>Smart Multi-Stop Route and Time Prediction Optimization System · Capstone MVP</footer>
    </div>
  )
}
