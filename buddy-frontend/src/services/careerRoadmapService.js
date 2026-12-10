const BASE_URL = '/api/development'

const getAccessToken = () =>
    localStorage.getItem('buddyAccessToken') ||
    sessionStorage.getItem('buddyAccessToken')

async function apiRequest(url, options = {}) {
    const token = getAccessToken()

    if (!token) {
        throw new Error('Your session has expired. Please log in again.')
    }

    const response = await fetch(url, {
        ...options,
        headers: {
            Authorization: `Bearer ${token}`,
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

export function getCareerPaths(signal) {
    return apiRequest(`${BASE_URL}/career-paths`, { signal })
}

export function getRoadmaps(careerPathId, signal) {
    return apiRequest(
        `${BASE_URL}/career-paths/${careerPathId}/roadmaps`,
        { signal }
    )
}

export function getRoadmapSkills(roadmapId, signal) {
    return apiRequest(
        `${BASE_URL}/roadmaps/${roadmapId}/skills/me`,
        { signal }
    )
}

export function getRoadmapProgress(roadmapId, signal) {
    return apiRequest(
        `${BASE_URL}/roadmaps/${roadmapId}/progress`,
        { signal }
    )
}

export function submitSkillEvidence(skillId, evidence) {
    return apiRequest(`${BASE_URL}/skills/${skillId}/evidence`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify(evidence),
    })
}

export function getSkillEvidence(skillId, signal) {
    return apiRequest(
        `${BASE_URL}/skills/${skillId}/evidence`,
        { signal }
    )
}

export function getMyEvidence(signal) {
    return apiRequest(`${BASE_URL}/evidence/me`, { signal })
}
export function updateSkillProgress(skillId, progressPercentage) {
    return apiRequest(`${BASE_URL}/skills/${skillId}/progress`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ progressPercentage }),
    })
}
