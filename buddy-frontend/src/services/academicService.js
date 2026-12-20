import { apiFetch } from './api'

const API_URL = '/api/progress/me/summary'


export async function getAcademicProgressSummary(signal) {

    const response = await apiFetch(API_URL, {
        method: 'GET',
        signal,
    })

    if (!response.ok) {
        throw new Error('Failed to load academic progress')
    }

    return response.json()
}

async function academicRequest(path, options = {}) {

    const response = await apiFetch(path, {
        ...options,
        headers: {
            'Content-Type': 'application/json',
                        ...options.headers,
        },
    })

    if (!response.ok) {
        throw new Error(`Academic request failed: ${response.status}`)
    }

    return response.json()
}

export const getCareerPaths = () =>
    academicRequest('/api/development/career-paths')

export const getColleges = () =>
    academicRequest('/api/academic/colleges')

export const getBranches = (collegeId) =>
    academicRequest(`/api/academic/colleges/${collegeId}/branches`)

export const getSemesters = (branchId) =>
    academicRequest(`/api/academic/branches/${branchId}/semesters`)

export const getSubjects = (semesterId) =>
    academicRequest(`/api/academic/semesters/${semesterId}/subjects`)

export const getUnits = (subjectId) =>
    academicRequest(`/api/academic/subjects/${subjectId}/units`)

export const getTopics = (unitId) =>
    academicRequest(`/api/academic/units/${unitId}/topics`)

export const getMyTopicProgress = () =>
    academicRequest('/api/progress/me')

export const getUnlockedTopics = () =>
    academicRequest('/api/progress/topics/unlocked')

export const startTopic = (topicId) =>
    academicRequest(`/api/progress/topics/${topicId}/start`, {
        method: 'POST',
    })

export const updateTopicProgress = (topicId, percentage) =>
    academicRequest(`/api/progress/topics/${topicId}`, {
        method: 'PATCH',
        body: JSON.stringify({ progressPercentage: percentage }),
    })

export const completeTopic = (topicId) =>
    academicRequest(`/api/progress/topics/${topicId}/complete`, {
        method: 'POST',
    })

// Section Question Bank Files
export const getStudentQuestionBankFiles = () =>
    academicRequest('/api/academic/question-bank-files')

export const getStudentQuestionBankFileContent = async (fileId) => {

    const response = await apiFetch(
        `/api/academic/question-bank-files/${fileId}/content`,
        {
            method: 'GET',
        }
    )

    if (!response.ok) {
        const data = await response.json().catch(() => null)
        throw new Error(
            data?.message ||
            data?.detail ||
            `Unable to open file (${response.status})`
        )
    }

    return response.blob()
}
