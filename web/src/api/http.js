import { getToken, logout } from '@/utils/auth'

const API_BASE_URL = process.env.VUE_APP_API_BASE_URL || '/api'

async function request(path, options = {}) {
  const token = getToken()
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {})
  }

  if (token) {
    headers.Authorization = `Bearer ${token}`
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    headers,
    ...options
  })

  if (response.status === 401) {
    logout()
    if (typeof window !== 'undefined') {
      const currentPath = `${window.location.pathname}${window.location.search}`
      const loginPath = `/login?redirect=${encodeURIComponent(currentPath)}`
      if (!window.location.pathname.startsWith('/login')) {
        window.location.replace(loginPath)
      }
    }
    throw new Error('登录已失效，请重新登录')
  }

  if (!response.ok) {
    let message = `Request failed: ${response.status}`

    try {
      const raw = await response.text()
      if (raw) {
        try {
          const data = JSON.parse(raw)
          message = data.message || message
        } catch (e) {
          message = raw
        }
      }
    } catch (e) {
      // Keep the default status-based message when the body cannot be read.
    }

    throw new Error(message)
  }

  if (response.status === 204) {
    return null
  }

  return response.json()
}

export const http = {
  get: (path) => request(path),
  post: (path, data) => request(path, { method: 'POST', body: JSON.stringify(data) }),
  put: (path, data) => request(path, { method: 'PUT', body: JSON.stringify(data) }),
  patch: (path, data) => request(path, { method: 'PATCH', body: JSON.stringify(data) }),
  delete: (path) => request(path, { method: 'DELETE' })
}
