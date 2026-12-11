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

export function getOpportunities(filters = {}, signal) {
    // Preserve compatibility with the previous getOpportunities(type, signal) call.
    if (typeof filters === 'string') {
        filters = { type: filters }
    }

    const params = new URLSearchParams()

    const supportedFilters = [
        'type',
        'location',
        'workMode',
        'deadlineFrom',
        'deadlineTo',
        'skillId',
    ]

    supportedFilters.forEach((key) => {
        const value = filters[key]

        if (
            value !== undefined &&
            value !== null &&
            value !== '' &&
            value !== 'ALL'
        ) {
            params.set(key, value)
        }
    })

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