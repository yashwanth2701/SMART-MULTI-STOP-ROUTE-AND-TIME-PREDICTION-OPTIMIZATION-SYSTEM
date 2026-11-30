import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api'
})

export async function optimizeRoute(payload) {
  const { data } = await api.post('/routes/optimize', payload)
  return data
}

export async function saveRoute(payload) {
  const { data } = await api.post('/routes/save', payload)
  return data
}

export async function geocode(query) {
  const { data } = await api.post('/locations/geocode', null, { params: { query } })
  return data
}

export async function searchLocations(query, limit = 8) {
  const { data } = await api.get('/locations/search', { params: { query, limit } })
  return data
}

