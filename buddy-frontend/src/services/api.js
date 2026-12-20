import {
    getAccessToken,
    getRefreshToken,
    getRememberMe,
    setAccessToken,
    setRefreshToken,
    clearAuth,
    hasRole,
} from './authTokenService'

export const API_BASE_URL = (
    import.meta.env.VITE_API_BASE_URL || '/api'
).replace(/\/+$/, '')

const buildApiUrl = (path) => {
    const normalizedPath = path.startsWith('/') ? path : `/${path}`
    const baseHasApiPrefix = API_BASE_URL.endsWith('/api')
    const pathHasApiPrefix = normalizedPath === '/api' ||
        normalizedPath.startsWith('/api/')

    if (baseHasApiPrefix && pathHasApiPrefix) {
        return `${API_BASE_URL}${normalizedPath.slice(4)}`
    }

    return `${API_BASE_URL}${normalizedPath}`
}

export const getAuthToken = getAccessToken

let refreshPromise = null

const clearSession = () => {
    clearAuth()
    window.dispatchEvent(new Event('buddy-auth-changed'))
}

async function refreshAccessToken() {
    if (!refreshPromise) {
        refreshPromise = (async () => {
            const refreshToken = getRefreshToken()
            const rememberMe = getRememberMe()

            if (!refreshToken) {
                throw new Error('Refresh token is unavailable.')
            }

            const response = await fetch(buildApiUrl('/auth/refresh'), {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify({ refreshToken }),
            })

            const data = await response.json().catch(() => ({}))

            if (!response.ok || !data.accessToken || !data.refreshToken) {
                throw new Error(data.message || 'Session refresh failed.')
            }

            setAccessToken(data.accessToken, rememberMe)
            setRefreshToken(data.refreshToken, rememberMe)

            return data.accessToken
        })().finally(() => {
            refreshPromise = null
        })
    }

    return refreshPromise
}

const createHeaders = (suppliedHeaders, token, authRequired, body) => {
    const headers = new Headers(suppliedHeaders)

    if (authRequired && token) {
        headers.set('Authorization', `Bearer ${token}`)
    }

    if (body != null && !headers.has('Content-Type') &&
        !(body instanceof FormData)) {
        headers.set('Content-Type', 'application/json')
    }

    return headers
}

export async function apiFetch(path, options = {}) {
    const {
        authRequired = true,
        headers: suppliedHeaders = {},
        ...fetchOptions
    } = options

    const isRefreshRequest = path.replace(/\/+$/, '').endsWith('/auth/refresh')

    let token = getAccessToken()

    if (authRequired && !token) {
        try {
            token = await refreshAccessToken()
        } catch {
            clearSession()
            throw new Error('Your session has expired. Please log in again.')
        }
    }

    const request = (accessToken) => fetch(buildApiUrl(path), {
        ...fetchOptions,
        headers: createHeaders(
            suppliedHeaders,
            accessToken,
            authRequired,
            fetchOptions.body
        ),
    })

    let response = await request(token)

    if (response.status !== 401 || !authRequired || isRefreshRequest) {
        return response
    }

    try {
        const latestToken = getAccessToken()

        // Another request may already have refreshed the session.
        const retryToken = latestToken && latestToken !== token
            ? latestToken
            : await refreshAccessToken()

        response = await request(retryToken)

        if (response.status === 401) {
            throw new Error('Session expired after token refresh.')
        }

        return response
    } catch {
        clearSession()
        throw new Error('Your session has expired. Please log in again.')
    }
}

export async function handleApiResponse(response) {
    if (!response.ok) {
        const data = await response.json().catch(() => ({}))

        if (response.status === 401) {
            throw new Error(data.message || 'Session expired. Please log in again.')
        }

        if (response.status === 400) {
            const errorDetails = data.errors || data.message || 'Validation failed'
            throw new Error(
                typeof errorDetails === 'string'
                    ? errorDetails
                    : JSON.stringify(errorDetails)
            )
        }

        if (response.status === 403) {
            throw new Error(data.message || 'You do not have permission to perform this action.')
        }

        if (response.status === 404) {
            throw new Error(data.message || 'Resource not found')
        }

        throw new Error(data.message || `Request failed (${response.status})`)
    }

    if (response.status === 204) return null

    const contentType = response.headers.get('content-type') || ''
    if (!contentType.includes('application/json')) return null

    return response.json()
}

export { hasRole }

export default {
    apiFetch,
    handleApiResponse,
    getAuthToken,
    hasRole,
    API_BASE_URL,
}