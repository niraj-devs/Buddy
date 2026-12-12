const BASE_URL = '/api/admin/opportunities'

const getAccessToken = () =>
    localStorage.getItem('buddyAccessToken') ||
    sessionStorage.getItem('buddyAccessToken')

async function adminOpportunityRequest(path = '', options = {}) {
    const token = getAccessToken()

    if (!token) {
        throw new Error('Your session has expired. Please log in again.')
    }

    const headers = {
        Authorization: `Bearer ${token}`,
        ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...options.headers,
    }

    const response = await fetch(`${BASE_URL}${path}`, {
        ...options,
        headers,
    })

    if (response.status === 204) return null

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        throw new Error(
            data?.message ||
            data?.detail ||
            data?.error ||
            `Admin opportunity request failed (${response.status})`
        )
    }

    return data
}

export const getAdminOpportunities = () =>
    adminOpportunityRequest()

export const createAdminOpportunity = (data) =>
    adminOpportunityRequest('', {
        method: 'POST',
        body: JSON.stringify(data),
    })

export const updateAdminOpportunity = (id, data) =>
    adminOpportunityRequest(`/${id}`, {
        method: 'PUT',
        body: JSON.stringify(data),
    })

export const updateAdminOpportunityStatus = (id, active) =>
    adminOpportunityRequest(`/${id}/status?active=${active}`, {
        method: 'PATCH',
    })

export const replaceAdminOpportunitySkills = (id, skills) =>
    adminOpportunityRequest(`/${id}/skills`, {
        method: 'PUT',
        body: JSON.stringify({ skills }),
    })


export const getAdminOpportunitySkills = (id) =>
    adminOpportunityRequest(`/${id}/skills`)

export const getAdminSkills = async () => {
    const token = getAccessToken()

    if (!token) {
        throw new Error('Your session has expired. Please log in again.')
    }

    const response = await fetch('/api/admin/skills', {
        headers: { Authorization: `Bearer ${token}` },
    })

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        throw new Error(
            data?.message ||
            data?.detail ||
            data?.error ||
            `Admin skill request failed (${response.status})`
        )
    }

    return data
}