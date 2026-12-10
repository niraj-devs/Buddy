const BASE_URL = '/api/opportunities'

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

        if (
            response.status === 404 &&
            message?.toLowerCase().includes('student profile has not been created')
        ) {
            throw new Error(
                'Create your student profile to receive personalized opportunity recommendations.'
            )
        }

        throw new Error(message || `Request failed (${response.status})`)
    }

    return data
}

export function getOpportunities(type, signal) {
    const params = new URLSearchParams()

    if (type && type !== 'ALL') {
        params.set('type', type)
    }

    const query = params.toString()

    return apiRequest(
        `${BASE_URL}${query ? `?${query}` : ''}`,
        { signal }
    )
}

export function getOpportunityRecommendations(signal) {
    return apiRequest(`${BASE_URL}/recommendations`, { signal })
}

export function getOpportunityById(id, signal) {
    return apiRequest(`${BASE_URL}/${id}`, { signal })
}

export function getOpportunityEligibility(id, signal) {
    return apiRequest(`${BASE_URL}/${id}/eligibility`, { signal })
}

export function getOpportunitySkillMatch(id, signal) {
    return apiRequest(`${BASE_URL}/${id}/skill-match`, { signal })
}