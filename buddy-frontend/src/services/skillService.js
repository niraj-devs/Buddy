import { apiFetch } from './api'

const API_URL = '/api/development/skills/me'


export async function getMySkills(signal) {
    const response = await apiFetch(API_URL, {
        method: 'GET',
        headers: {
                    },
        signal,
    })

    if (!response.ok) {
        throw new Error('Failed to load student skills')
    }

    return response.json()
}

export async function updateSkillProgress(skillId, progressPercentage) {
    const response = await apiFetch(
        `/api/development/skills/${skillId}/progress`,
        {
            method: 'PUT',
            headers: {
                                'Content-Type': 'application/json',
            },
            body: JSON.stringify({ progressPercentage }),
        }
    )

    if (!response.ok) {
        const error = await response.text()
        throw new Error(error || 'Failed to update skill progress')
    }

    return response.json()
}

export async function getSkillUnlockStatus(skillId, signal) {
    const response = await apiFetch(
        `/api/development/skills/${skillId}/unlock-status`,
        {
            method: 'GET',
            headers: {
                            },
            signal,
        }
    )

    if (!response.ok) {
        throw new Error('Failed to check skill prerequisites')
    }

    return response.json()
}
