const STORAGE_KEYS = [
    'buddyAccessToken',
    'buddyRefreshToken',
    'buddyEmail',
    'buddyFirstName',
    'buddyLastName',
    'buddyRoles',
]

const getStoredValue = (key) =>
    localStorage.getItem(key) || sessionStorage.getItem(key)

const getStorage = (rememberMe = true) =>
    rememberMe ? localStorage : sessionStorage

export const getAccessToken = () => getStoredValue('buddyAccessToken')
export const getAuthToken = getAccessToken
export const getRefreshToken = () => getStoredValue('buddyRefreshToken')
export const getRememberMe = () =>
    localStorage.getItem('buddyRefreshToken') !== null

export const setAccessToken = (token, rememberMe = true) => {
    removeAccessToken()

    if (token) {
        getStorage(rememberMe).setItem('buddyAccessToken', token)
    }
}

export const setRefreshToken = (token, rememberMe = true) => {
    localStorage.removeItem('buddyRefreshToken')
    sessionStorage.removeItem('buddyRefreshToken')

    if (token) {
        getStorage(rememberMe).setItem('buddyRefreshToken', token)
    }
}

export const setUserDetails = (
    { email, firstName, lastName, roles = [] },
    rememberMe = true
) => {
    const storage = getStorage(rememberMe)

    for (const key of STORAGE_KEYS.slice(2)) {
        localStorage.removeItem(key)
        sessionStorage.removeItem(key)
    }

    if (email != null) storage.setItem('buddyEmail', email)
    if (firstName != null) storage.setItem('buddyFirstName', firstName)
    if (lastName != null) storage.setItem('buddyLastName', lastName)

    storage.setItem('buddyRoles', JSON.stringify(roles))
}

export const removeAccessToken = () => {
    localStorage.removeItem('buddyAccessToken')
    sessionStorage.removeItem('buddyAccessToken')
}

export const clearAuth = () => {
    STORAGE_KEYS.forEach((key) => {
        localStorage.removeItem(key)
        sessionStorage.removeItem(key)
    })
}

const decodePayload = () => {
    const token = getAccessToken()
    if (!token) return null

    try {
        const encoded = token.split('.')[1]
        if (!encoded) return null

        const base64 = encoded.replace(/-/g, '+').replace(/_/g, '/')
        const binary = atob(base64.padEnd(Math.ceil(base64.length / 4) * 4, '='))
        const bytes = Uint8Array.from(binary, (char) => char.charCodeAt(0))
        return JSON.parse(new TextDecoder().decode(bytes))
    } catch {
        return null
    }
}

export const isAuthenticated = () => !!getAccessToken()

export const getUserRole = () => {
    const roles = decodePayload()?.roles
    return Array.isArray(roles) ? roles[0] || null : null
}

export const hasRole = (requiredRole) => {
    const roles = decodePayload()?.roles
    return Array.isArray(roles) && roles.includes(requiredRole)
}

export const getUserId = () => {
    const payload = decodePayload()
    return payload?.sub || payload?.user_id || null
}

export const getUserEmail = () => decodePayload()?.email || null