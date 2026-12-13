const API_URL = '/api/dashboard/me'

const getAccessToken = () =>
    localStorage.getItem('buddyAccessToken') ||
    sessionStorage.getItem('buddyAccessToken')

export async function getMyDashboardSummary(signal) {
    const token = getAccessToken()

    if (!token) {
        throw new Error('Authentication token is unavailable.')
    }

    const response = await fetch(API_URL, {
        method: 'GET',
        headers: {
            Authorization: `Bearer ${token}`,
        },
        signal,
    })

    if (!response.ok) {
        throw new Error(`Failed to load dashboard summary: ${response.status}`)
    }

    return response.json()
}