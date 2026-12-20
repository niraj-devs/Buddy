import { apiFetch, handleApiResponse } from './api'

const DASHBOARD_API = '/dashboard/me'

export async function getMyDashboardSummary(signal) {
    try {
        const response = await apiFetch(DASHBOARD_API, {
            method: 'GET',
            signal,
        })

        return await handleApiResponse(response)
    } catch (error) {
        if (error.name === 'AbortError' || error.message.includes('Session expired')) {
            throw error
        }

        throw new Error(`Failed to load dashboard summary: ${error.message}`)
    }
}