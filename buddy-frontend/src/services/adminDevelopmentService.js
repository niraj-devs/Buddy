const token = () =>
    localStorage.getItem('buddyAccessToken') ||
    sessionStorage.getItem('buddyAccessToken')

async function request(base, path = '', options = {}) {
    const accessToken = token()
    if (!accessToken) throw new Error('Your session has expired. Please log in again.')

    const response = await fetch(`${base}${path}`, {
        ...options,
        headers: {
            Authorization: `Bearer ${accessToken}`,
            ...(options.body ? { 'Content-Type': 'application/json' } : {}),
            ...options.headers,
        },
    })

    if (response.status === 204) return null
    const data = await response.json().catch(() => null)

    if (!response.ok) {
        throw new Error(data?.message || data?.detail || data?.error || `Request failed (${response.status})`)
    }
    return data
}

const skills = '/api/admin/skills'
const roadmaps = '/api/admin/roadmaps'
const json = data => JSON.stringify(data)

export const getAdminSkills = () => request(skills)
export const createAdminSkill = data => request(skills, '', { method: 'POST', body: json(data) })
export const updateAdminSkill = (id, data) => request(skills, `/${id}`, { method: 'PUT', body: json(data) })

export const getCareerPaths = () => request(roadmaps, '/career-paths')
export const createCareerPath = data => request(roadmaps, '/career-paths', { method: 'POST', body: json(data) })
export const updateCareerPath = (id, data) => request(roadmaps, `/career-paths/${id}`, { method: 'PUT', body: json(data) })
export const setCareerPathStatus = (id, active) => request(roadmaps, `/career-paths/${id}/status?active=${active}`, { method: 'PATCH' })

export const getRoadmaps = id => request(roadmaps, `/career-paths/${id}/roadmaps`)
export const createRoadmap = (id, data) => request(roadmaps, `/career-paths/${id}/roadmaps`, { method: 'POST', body: json(data) })
export const updateRoadmap = (id, data) => request(roadmaps, `/${id}`, { method: 'PUT', body: json(data) })
export const setRoadmapStatus = (id, active) => request(roadmaps, `/${id}/status?active=${active}`, { method: 'PATCH' })

export const getRoadmapSkills = id => request(roadmaps, `/${id}/skills`)
export const addRoadmapSkill = (id, data) => request(roadmaps, `/${id}/skills`, { method: 'POST', body: json(data) })
export const removeRoadmapSkill = (roadmapId, skillId) => request(roadmaps, `/${roadmapId}/skills/${skillId}`, { method: 'DELETE' })
export const reorderRoadmapSkills = (id, items) => request(roadmaps, `/${id}/skills/order`, { method: 'PUT', body: json(items) })

export const getSkillPrerequisites = id => request(roadmaps, `/skills/${id}/prerequisites`)
export const addSkillPrerequisite = (id, prerequisiteSkillId) => request(roadmaps, `/skills/${id}/prerequisites`, { method: 'POST', body: json({ prerequisiteSkillId }) })
export const removeSkillPrerequisite = id => request(roadmaps, `/prerequisites/${id}`, { method: 'DELETE' })
const evidence = '/api/admin/development/evidence'

export const getAdminEvidence = status =>
    request(evidence, `?status=${encodeURIComponent(status || 'PENDING')}`)

export const reviewAdminEvidence = (id, status, note) =>
    request(evidence, `/${id}/review`, {
        method: 'PATCH',
        body: json({ status, note }),
    })