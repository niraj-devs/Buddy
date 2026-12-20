import { apiFetch, handleApiResponse } from './api'
import {
    clearAuth,
    getRefreshToken,
    hasRole,
} from './authTokenService'

export { hasRole }

export async function login(email, password) {
    const response = await apiFetch('/auth/login', {
        method: 'POST',
        authRequired: false,
        body: JSON.stringify({ email, password }),
    })

    const data = await handleApiResponse(response)

    return {
        accessToken: data.accessToken,
        refreshToken: data.refreshToken,
        tokenType: data.tokenType,
        expiresIn: data.expiresIn,
        email: data.email,
        firstName: data.firstName,
        lastName: data.lastName,
        roles: data.roles || [],
    }
}

export async function register(registerData) {
    const response = await apiFetch('/auth/register', {
        method: 'POST',
        authRequired: false,
        body: JSON.stringify(registerData),
    })

    const data = await handleApiResponse(response)

    return {
        userId: data.userId,
        firstName: data.firstName,
        lastName: data.lastName,
        email: data.email,
        message: data.message,
    }
}

export async function refreshToken(refreshTokenValue) {
    const response = await apiFetch('/auth/refresh', {
        method: 'POST',
        authRequired: false,
        body: JSON.stringify({ refreshToken: refreshTokenValue }),
    })

    const data = await handleApiResponse(response)

    return {
        accessToken: data.accessToken,
        refreshToken: data.refreshToken,
        tokenType: data.tokenType,
        expiresIn: data.expiresIn,
    }
}

export async function logout() {
    const refreshTokenValue = getRefreshToken()

    try {
        if (refreshTokenValue) {
            const response = await apiFetch('/auth/logout', {
                method: 'POST',
                body: JSON.stringify({ refreshToken: refreshTokenValue }),
            })

            if (!response.ok && response.status !== 401) {
                console.error('Logout request failed:', response.status)
            }
        }
    } finally {
        clearAuth()
        window.dispatchEvent(new Event('buddy-auth-changed'))
    }
}

export async function getMyProfile() {
    const response = await apiFetch('/students/me', {
        method: 'GET',
    })

    return handleApiResponse(response)
}

export default {
    login,
    register,
    refreshToken,
    logout,
    getMyProfile,
}