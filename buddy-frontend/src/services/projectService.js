import { apiFetch } from './api'

const BASE_URL = '/api/projects'


async function apiRequest(url, options = {}) {

    const response = await apiFetch(url, {
        ...options,
        headers: {
                        ...(options.headers || {}),
        },
    })

    if (response.status === 204) return null

    const responseText = await response.text()
    let data = null

    if (responseText) {
        try {
            data = JSON.parse(responseText)
        } catch {
            data = responseText
        }
    }

    if (!response.ok) {
        const message =
            typeof data === 'string'
                ? data
                : data?.message || data?.error

        throw new Error(message || `Request failed (${response.status})`)
    }

    return data
}

export function getProjects(signal) {
    return apiRequest(BASE_URL, { signal })
}

export function getProjectById(id, signal) {
    return apiRequest(`${BASE_URL}/${id}`, { signal })
}

export function createProject(project) {
    return apiRequest(BASE_URL, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify(project),
    })
}

export function updateProject(id, project) {
    return apiRequest(`${BASE_URL}/${id}`, {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify(project),
    })
}

export function deleteProject(id) {
    return apiRequest(`${BASE_URL}/${id}`, {
        method: 'DELETE',
    })
}