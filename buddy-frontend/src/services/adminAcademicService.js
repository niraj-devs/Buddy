const BASE_URL = '/api/admin/academic'

const getAccessToken = () =>
    localStorage.getItem('buddyAccessToken') ||
    sessionStorage.getItem('buddyAccessToken')

async function adminRequest(path, options = {}) {
    const token = getAccessToken()

    const headers = {
        Authorization: `Bearer ${token}`,
        ...options.headers,
    }

    if (options.body) {
        headers['Content-Type'] = 'application/json'
    }

    const response = await fetch(`${BASE_URL}${path}`, {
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
            `Admin request failed (${response.status})`
        )
    }

    return data
}

const get = (path) => adminRequest(path)

const post = (path, body) =>
    adminRequest(path, {
        method: 'POST',
        body: JSON.stringify(body),
    })

const put = (path, body) =>
    adminRequest(path, {
        method: 'PUT',
        body: JSON.stringify(body),
    })

const remove = (path) =>
    adminRequest(path, { method: 'DELETE' })

// Colleges
export const getAdminColleges = () => get('/colleges')
export const createAdminCollege = (data) => post('/colleges', data)
export const updateAdminCollege = (id, data) => put(`/colleges/${id}`, data)
export const deleteAdminCollege = (id) => remove(`/colleges/${id}`)

// Branches
export const getAdminBranches = (collegeId) =>
    get(`/colleges/${collegeId}/branches`)
export const createAdminBranch = (data) => post('/branches', data)
export const updateAdminBranch = (id, data) => put(`/branches/${id}`, data)
export const deleteAdminBranch = (id) => remove(`/branches/${id}`)

// Semesters
export const getAdminSemesters = (branchId) =>
    get(`/branches/${branchId}/semesters`)
export const createAdminSemester = (data) => post('/semesters', data)
export const updateAdminSemester = (id, data) => put(`/semesters/${id}`, data)
export const deleteAdminSemester = (id) => remove(`/semesters/${id}`)

// Subjects
export const getAdminSubjects = (semesterId) =>
    get(`/semesters/${semesterId}/subjects`)
export const createAdminSubject = (data) => post('/subjects', data)
export const updateAdminSubject = (id, data) => put(`/subjects/${id}`, data)
export const deleteAdminSubject = (id) => remove(`/subjects/${id}`)

// Sections
export const getAdminSections = (semesterId) =>
    get(`/semesters/${semesterId}/sections`)
export const createAdminSection = (data) => post('/sections', data)
export const updateAdminSection = (id, data) => put(`/sections/${id}`, data)
export const deleteAdminSection = (id) => remove(`/sections/${id}`)

// Units
export const getAdminUnits = (subjectId) =>
    get(`/subjects/${subjectId}/units`)
export const createAdminUnit = (data) => post('/units', data)
export const updateAdminUnit = (id, data) => put(`/units/${id}`, data)
export const deleteAdminUnit = (id) => remove(`/units/${id}`)

// Topics
export const getAdminTopics = (unitId) =>
    get(`/units/${unitId}/topics`)
export const createAdminTopic = (data) => post('/topics', data)
export const updateAdminTopic = (id, data) => put(`/topics/${id}`, data)
export const deleteAdminTopic = (id) => remove(`/topics/${id}`)

export const replaceTopicPrerequisites = (topicId, prerequisiteIds) =>
    put(`/topics/${topicId}/prerequisites`, prerequisiteIds)

// Resources
export const getAdminResources = (topicId) =>
    get(`/topics/${topicId}/resources`)
export const createAdminResource = (data) => post('/resources', data)
export const updateAdminResource = (id, data) => put(`/resources/${id}`, data)
export const deleteAdminResource = (id) => remove(`/resources/${id}`)

// Questions
export const getAdminQuestions = (topicId) =>
    get(`/topics/${topicId}/questions`)
export const createAdminQuestion = (data) => post('/questions', data)
export const updateAdminQuestion = (id, data) => put(`/questions/${id}`, data)
export const deleteAdminQuestion = (id) => remove(`/questions/${id}`)

// PYQ details
export const getAdminPyqDetails = (questionId) =>
    get(`/questions/${questionId}/pyq-details`)
export const saveAdminPyqDetails = (questionId, data) =>
    put(`/questions/${questionId}/pyq-details`, data)
export const deleteAdminPyqDetails = (questionId) =>
    remove(`/questions/${questionId}/pyq-details`)

// Section Question Bank Files
export const getAdminQuestionBankFiles = () =>
    get('/question-bank-files')

export const uploadAdminQuestionBankFile = async (file, sectionId) => {
    const token = getAccessToken()
    const formData = new FormData()
    formData.append('file', file)
    formData.append('sectionId', sectionId)

    const response = await fetch(`${BASE_URL}/question-bank-files`, {
        method: 'POST',
        headers: {
            'Authorization': `Bearer ${token}`,
        },
        body: formData,
    })

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        throw new Error(
            data?.message ||
            data?.detail ||
            data?.error ||
            `File upload failed (${response.status})`
        )
    }

    return data
}

export const allocateAdminQuestionBankFile = (fileId, sectionId) =>
    post(`/question-bank-files/${fileId}/allocations`, { sectionId })

export const deleteAdminQuestionBankFile = (fileId) =>
    remove(`/question-bank-files/${fileId}`)
