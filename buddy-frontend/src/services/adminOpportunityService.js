import { apiFetch } from './api'

const BASE_URL = '/api/admin/opportunities'


async function adminOpportunityRequest(path = '', options = {}) {

    const headers = {
                ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...options.headers,
    }

    const response = await apiFetch(`${BASE_URL}${path}`, {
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

export const getAdminOpportunities = (page = 0, size = 50, search = '') => {
    const params = new URLSearchParams({
        page: String(page),
        size: String(size),
    })

    if (search.trim()) {
        params.set('search', search.trim())
    }

    return adminOpportunityRequest(`?${params.toString()}`)
}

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

    const response = await apiFetch('/api/admin/skills', {
        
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
export const syncArbeitnow = () =>
    adminOpportunityRequest('/sync/arbeitnow', { method: 'POST' })

export const syncRemotive = () =>
    adminOpportunityRequest('/sync/remotive', { method: 'POST' })