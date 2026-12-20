import { useCallback, useEffect, useState } from 'react'
import {
    getAdminColleges, getAdminBranches, getAdminSemesters,
    getAdminSubjects, getAdminSections, getAdminUnits, getAdminTopics,
    createAdminCollege, updateAdminCollege, deleteAdminCollege,
    createAdminBranch, updateAdminBranch, deleteAdminBranch,
    createAdminSemester, updateAdminSemester, deleteAdminSemester,
    createAdminSubject, updateAdminSubject, deleteAdminSubject,
    createAdminSection, updateAdminSection, deleteAdminSection,
    createAdminUnit, updateAdminUnit, deleteAdminUnit,
    createAdminTopic, updateAdminTopic, replaceTopicPrerequisites,
    getAdminResources, createAdminResource, updateAdminResource, deleteAdminResource,
    getAdminQuestions, createAdminQuestion, updateAdminQuestion, deleteAdminQuestion,
    getAdminPyqDetails, saveAdminPyqDetails, deleteAdminPyqDetails,
    getAdminQuestionBankFiles, uploadAdminQuestionBankFile,
    allocateAdminQuestionBankFile, deleteAdminQuestionBankFile,
} from '../services/adminAcademicService'
import './AdminAcademicManagement.css'

const emptySelection = {
    college: null, branch: null, semester: null,
    subject: null, unit: null, topic: null,
}

const entityConfig = {
    college: {
        label: 'College',
        fields: [
            { name: 'name', label: 'College name', required: true },
            { name: 'city', label: 'City' },
            { name: 'state', label: 'State' },
        ],
        create: createAdminCollege,
        update: updateAdminCollege,
        remove: deleteAdminCollege,
    },
    branch: {
        label: 'Branch',
        fields: [
            { name: 'name', label: 'Branch name', required: true },
            { name: 'code', label: 'Branch code', required: true },
        ],
        create: (data, parent) => createAdminBranch({ ...data, collegeId: parent.id }),
        update: (id, data, parent) => updateAdminBranch(id, { ...data, collegeId: parent.id }),
        remove: deleteAdminBranch,
    },
    semester: {
        label: 'Semester',
        fields: [
            { name: 'semesterNumber', label: 'Semester number', type: 'number', required: true },
        ],
        create: (data, parent) => createAdminSemester({
            branchId: parent.id, semesterNumber: Number(data.semesterNumber),
        }),
        update: (id, data, parent) => updateAdminSemester(id, {
            branchId: parent.id, semesterNumber: Number(data.semesterNumber),
        }),
        remove: deleteAdminSemester,
    },
    subject: {
        label: 'Subject',
        fields: [
            { name: 'name', label: 'Subject name', required: true },
            { name: 'code', label: 'Subject code', required: true },
            { name: 'credits', label: 'Credits', type: 'number', required: true },
        ],
        create: (data, parent) => createAdminSubject({
            ...data, semesterId: parent.id, credits: Number(data.credits),
        }),
        update: (id, data, parent) => updateAdminSubject(id, {
            ...data, semesterId: parent.id, credits: Number(data.credits),
        }),
        remove: deleteAdminSubject,
    },
    section: {
        label: 'Section',
        fields: [
            { name: 'name', label: 'Section name', required: true },
        ],
        create: (data, parent) => createAdminSection({ ...data, semesterId: parent.id }),
        update: (id, data, parent) => updateAdminSection(id, { ...data, semesterId: parent.id }),
        remove: deleteAdminSection,
    },
    unit: {
        label: 'Unit',
        fields: [
            { name: 'unitNumber', label: 'Unit number', type: 'number', required: true },
            { name: 'title', label: 'Unit title', required: true },
        ],
        create: (data, parent) => createAdminUnit({
            ...data, subjectId: parent.id, unitNumber: Number(data.unitNumber),
        }),
        update: (id, data, parent) => updateAdminUnit(id, {
            ...data, subjectId: parent.id, unitNumber: Number(data.unitNumber),
        }),
        remove: deleteAdminUnit,
    },
    topic: {
        label: 'Topic',
        fields: [
            { name: 'title', label: 'Topic title', required: true },
            { name: 'sequenceNumber', label: 'Sequence number', type: 'number', required: true },
            { name: 'description', label: 'Description', type: 'textarea' },
        ],
        create: (data, parent) => createAdminTopic({
            ...data, unitId: parent.id, sequenceNumber: Number(data.sequenceNumber),
        }),
        update: (id, data, parent) => updateAdminTopic(id, {
            ...data, unitId: parent.id, sequenceNumber: Number(data.sequenceNumber),
        }),
    },
}

const contentFormConfig = {
    resource: {
        label: 'Resource',
        fields: [
            { name: 'resourceType', label: 'Resource type', type: 'select', options: ['VIDEO', 'ARTICLE', 'DOCUMENT', 'NOTES', 'OTHER'], required: true },
            { name: 'title', label: 'Title', required: true },
            { name: 'url', label: 'Resource URL', required: true },
            { name: 'description', label: 'Description', type: 'textarea' },
        ],
    },
    question: {
        label: 'Question',
        fields: [
            { name: 'questionText', label: 'Question text', type: 'textarea', required: true },
            { name: 'questionType', label: 'Question type', type: 'select', options: ['MCQ', 'SHORT_ANSWER', 'LONG_ANSWER', 'CODING', 'DESCRIPTIVE'], required: true },
            { name: 'difficulty', label: 'Difficulty', type: 'select', options: ['EASY', 'MEDIUM', 'HARD'], required: true },
            { name: 'marks', label: 'Marks', type: 'number', required: true },
            { name: 'sourceType', label: 'Source', type: 'select', options: ['QUESTION_BANK', 'PYQ'], required: true },
            { name: 'answer', label: 'Answer', type: 'textarea' },
            { name: 'explanation', label: 'Explanation', type: 'textarea' },
        ],
    },
}

function AdminAcademicManagement() {
    const [selection, setSelection] = useState(emptySelection)
    const [data, setData] = useState({
        colleges: [], branches: [], semesters: [], subjects: [],
        sections: [], units: [], topics: [],
    })
    const [loading, setLoading] = useState(true)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState('')
    const [notice, setNotice] = useState('')
    const [activeEntity, setActiveEntity] = useState('college')
    const [editing, setEditing] = useState(null)
    const [form, setForm] = useState({})
    const [prerequisites, setPrerequisites] = useState([])
    const [resources, setResources] = useState([])
    const [questions, setQuestions] = useState([])
    const [selectedQuestion, setSelectedQuestion] = useState(null)
    const [pyqDetails, setPyqDetails] = useState(null)
    const [contentLoading, setContentLoading] = useState(false)
    const [contentEditing, setContentEditing] = useState(null)
    const [contentForm, setContentForm] = useState({})
    const [questionBankFiles, setQuestionBankFiles] = useState([])
    const [questionBankFilesLoading, setQuestionBankFilesLoading] = useState(false)
    const [questionBankFileSaving, setQuestionBankFileSaving] = useState(false)
    const [selectedQuestionBankFile, setSelectedQuestionBankFile] = useState(null)
    const [questionBankTargetSectionIds, setQuestionBankTargetSectionIds] = useState([])

    const loadTopicContent = async (topicId) => {
        setContentLoading(true)
        setError('')
        setSelectedQuestion(null)
        setPyqDetails(null)

        try {
            const [resourceData, questionData] = await Promise.all([
                getAdminResources(topicId),
                getAdminQuestions(topicId),
            ])

            setResources(resourceData || [])
            setQuestions(questionData || [])
        } catch (e) {
            setError(e.message)
            setResources([])
            setQuestions([])
        } finally {
            setContentLoading(false)
        }
    }

    const startContentCreate = (type) => {
        setContentEditing({ type, id: null })
        setContentForm(type === 'resource'
            ? { resourceType: 'ARTICLE' }
            : {
                questionType: 'SHORT_ANSWER',
                difficulty: 'MEDIUM',
                sourceType: 'QUESTION_BANK',
                marks: 1,
            })
        setError('')
        setNotice('')
    }

    const startContentEdit = (type, item) => {
        setContentEditing({ type, id: item.id })
        const fields = contentFormConfig[type].fields
        const values = {}
        fields.forEach(field => {
            values[field.name] = item[field.name] ?? ''
        })
        setContentForm(values)
        setError('')
        setNotice('')
    }

    const saveContent = async (event) => {
        event.preventDefault()
        if (!contentEditing || !selection.topic) return

        const { type, id } = contentEditing
        const payload = {
            ...contentForm,
            topicId: selection.topic.id,
        }

        if (type === 'question') {
            payload.marks = Number(payload.marks)
        }

        setSaving(true)
        setError('')

        try {
            if (type === 'resource') {
                if (id) await updateAdminResource(id, payload)
                else await createAdminResource(payload)
            } else {
                if (id) await updateAdminQuestion(id, payload)
                else await createAdminQuestion(payload)
            }

            await loadTopicContent(selection.topic.id)
            setContentEditing(null)
            setNotice(`${contentFormConfig[type].label} ${id ? 'updated' : 'created'} successfully.`)
        } catch (e) {
            setError(e.message)
        } finally {
            setSaving(false)
        }
    }

    const removeContent = async (type, item) => {
        const label = contentFormConfig[type].label.toLowerCase()
        if (!window.confirm(`Delete this ${label}? This action cannot be undone.`)) return

        setError('')
        try {
            if (type === 'resource') {
                await deleteAdminResource(item.id)
            } else {
                await deleteAdminQuestion(item.id)
                if (selectedQuestion?.id === item.id) {
                    setSelectedQuestion(null)
                    setPyqDetails(null)
                }
            }

            await loadTopicContent(selection.topic.id)
            setNotice(`${contentFormConfig[type].label} deleted successfully.`)
        } catch (e) {
            setError(e.message)
        }
    }
    const chooseQuestion = async (question) => {
        setSelectedQuestion(question)
        setPyqDetails(null)
        setError('')
        setNotice('')

        if (question.sourceType !== 'PYQ') return

        try {
            const details = await getAdminPyqDetails(question.id)
            setPyqDetails(details)
        } catch (e) {
            if (e.message.includes('404')) {
                setPyqDetails({
                    examYear: '',
                    examSession: '',
                    university: '',
                    paperCode: '',
                })
            } else {
                setError(e.message)
            }
        }
    }

    const savePyq = async (event) => {
        event.preventDefault()
        if (!selectedQuestion || selectedQuestion.sourceType !== 'PYQ') return

        setSaving(true)
        setError('')

        try {
            const payload = {
                ...pyqDetails,
                examYear: Number(pyqDetails.examYear),
            }

            await saveAdminPyqDetails(selectedQuestion.id, payload)
            const updated = await getAdminPyqDetails(selectedQuestion.id)
            setPyqDetails(updated)
            setNotice('PYQ details saved successfully.')
        } catch (e) {
            setError(e.message)
        } finally {
            setSaving(false)
        }
    }

    const removePyqDetails = async () => {
        if (!selectedQuestion) return
        if (!window.confirm('Delete the PYQ details for this question?')) return

        setError('')
        try {
            await deleteAdminPyqDetails(selectedQuestion.id)
            setPyqDetails({
                examYear: '',
                examSession: '',
                university: '',
                paperCode: '',
            })
            setNotice('PYQ details deleted.')
        } catch (e) {
            setError(e.message)
        }
    }
    const loadColleges = useCallback(async () => {
        setLoading(true)
        try {
            const colleges = await getAdminColleges()
            setData({
                colleges, branches: [], semesters: [], subjects: [],
                sections: [], units: [], topics: [],
            })
            setSelection(emptySelection)
            setError('')
        } catch (e) {
            setError(e.message)
        } finally {
            setLoading(false)
        }
    }, [])

    useEffect(() => { loadColleges() }, [loadColleges])

    const loadQuestionBankFiles = useCallback(async () => {
        setQuestionBankFilesLoading(true)
        try {
            const files = await getAdminQuestionBankFiles()
            setQuestionBankFiles(files || [])
        } catch (e) {
            setError(e.message)
        } finally {
            setQuestionBankFilesLoading(false)
        }
    }, [])

    useEffect(() => {
        loadQuestionBankFiles()
    }, [loadQuestionBankFiles])

    const uploadQuestionBankFile = async (event) => {
        event.preventDefault()

        if (!selectedQuestionBankFile || questionBankTargetSectionIds.length === 0) {
            setError('Choose a file and at least one target section.')
            return
        }

        setQuestionBankFileSaving(true)
        setError('')
        setNotice('')

        let uploadedFile = null
        let successfulAllocations = 0
        const sectionIds = questionBankTargetSectionIds.map(Number)

        try {
            uploadedFile = await uploadAdminQuestionBankFile(
                selectedQuestionBankFile,
                sectionIds[0]
            )

            if (!uploadedFile?.id) {
                throw new Error('Upload succeeded, but the server did not return the file ID.')
            }

            successfulAllocations = 1

            for (const sectionId of sectionIds.slice(1)) {
                await allocateAdminQuestionBankFile(uploadedFile.id, sectionId)
                successfulAllocations++
            }

            setSelectedQuestionBankFile(null)
            event.target.reset()
            await loadQuestionBankFiles()
            setNotice(`File uploaded and allocated to all ${successfulAllocations} selected sections.`)
        } catch (e) {
            await loadQuestionBankFiles()

            if (uploadedFile?.id) {
                setError(
                    `File uploaded successfully, but allocation stopped after ${successfulAllocations} of ${sectionIds.length} sections. ${e.message} The file remains available in the question bank; you can allocate it to the remaining sections.`
                )
            } else {
                setError(e.message || 'Question bank upload failed.')
            }
        } finally {
            setQuestionBankFileSaving(false)
        }
    }

    const allocateQuestionBankFile = async (file) => {
        if (questionBankTargetSectionIds.length === 0) {
            setError('Choose at least one target section first.')
            return
        }

        const newSectionIds = questionBankTargetSectionIds
            .map(Number)
            .filter(sectionId => !file.allocatedSections?.some(
                section => Number(section.sectionId) === sectionId
            ))

        if (newSectionIds.length === 0) {
            setNotice('This file is already allocated to all selected sections.')
            return
        }

        setQuestionBankFileSaving(true)
        setError('')
        setNotice('')

        try {
            for (const sectionId of newSectionIds) {
                await allocateAdminQuestionBankFile(file.id, sectionId)
            }

            await loadQuestionBankFiles()
            setNotice('File allocated to the selected sections.')
        } catch (e) {
            await loadQuestionBankFiles()
            setError(e.message)
        } finally {
            setQuestionBankFileSaving(false)
        }
    }

    const removeQuestionBankFile = async (file) => {
        if (!window.confirm('Delete "' + file.originalFilename + '" and all its section allocations?')) return

        setQuestionBankFileSaving(true)
        setError('')
        setNotice('')

        try {
            await deleteAdminQuestionBankFile(file.id)
            await loadQuestionBankFiles()
            setNotice('Question bank file deleted.')
        } catch (e) {
            setError(e.message)
        } finally {
            setQuestionBankFileSaving(false)
        }
    }

    const loadChildren = async (entity, parent) => {
        setError('')
        setNotice('')
        try {
            if (entity === 'branch') {
                const branches = await getAdminBranches(parent.id)
                setData(d => ({ ...d, branches, semesters: [], subjects: [], sections: [], units: [], topics: [] }))
            } else if (entity === 'semester') {
                const semesters = await getAdminSemesters(parent.id)
                setData(d => ({ ...d, semesters, subjects: [], sections: [], units: [], topics: [] }))
            } else if (entity === 'subject') {
                const subjects = await getAdminSubjects(parent.id)
                setData(d => ({ ...d, subjects, units: [], topics: [] }))
            } else if (entity === 'section') {
                const sections = await getAdminSections(parent.id)
                setData(d => ({ ...d, sections }))
            } else if (entity === 'unit') {
                const units = await getAdminUnits(parent.id)
                setData(d => ({ ...d, units, topics: [] }))
            } else if (entity === 'topic') {
                const topics = await getAdminTopics(parent.id)
                setData(d => ({ ...d, topics }))
            }
        } catch (e) {
            setError(e.message)
        }
    }

    const choose = async (entity, item) => {
        const nextEntity = {
            college: 'branch',
            branch: 'semester',
            semester: 'subject',
            subject: 'unit',
            unit: 'topic',
            topic: 'topic',
        }
        setActiveEntity(item ? nextEntity[entity] : entity)
        const order = ['college', 'branch', 'semester', 'subject', 'unit', 'topic']
        const index = order.indexOf(entity)
        const next = { ...selection, [entity]: item }
        order.slice(index + 1).forEach(key => { next[key] = null })
        setSelection(next)
        setEditing(null)
        setNotice('')
        const child = {
            college: 'branch', branch: 'semester', semester: 'subject',
            subject: 'unit', unit: 'topic',
        }[entity]
        if (item && child) await loadChildren(child, item)
        if (entity === 'semester' && item) await loadChildren('section', item)

        if (entity === 'topic' && item) {
            await loadTopicContent(item.id)
        } else if (entity === 'topic') {
            setResources([])
            setQuestions([])
            setSelectedQuestion(null)
            setPyqDetails(null)
        }
    }

    const startCreate = (entity) => {
        setActiveEntity(entity)
        setEditing({ entity, id: null })
        setForm({})
        setNotice('')
    }

    const startEdit = (entity, item) => {
        setActiveEntity(entity)
        setEditing({ entity, id: item.id })
        const config = entityConfig[entity]
        const values = {}
        config.fields.forEach(field => { values[field.name] = item[field.name] ?? '' })
        setForm(values)
        if (entity === 'topic') setPrerequisites(item.prerequisiteIds || [])
        setNotice('')
    }

    const refreshEntity = async (entity) => {
        const parent = {
            college: null,
            branch: selection.college,
            semester: selection.branch,
            subject: selection.semester,
            section: selection.semester,
            unit: selection.subject,
            topic: selection.unit,
        }[entity]

        if (entity === 'college') {
            const colleges = await getAdminColleges()
            setData(d => ({ ...d, colleges }))
        } else if (parent) {
            await loadChildren(entity, parent)
        }
    }

    const save = async (event) => {
        event.preventDefault()
        if (!editing) return
        const { entity, id } = editing
        const config = entityConfig[entity]
        const parent = {
            branch: selection.college,
            semester: selection.branch,
            subject: selection.semester,
            section: selection.semester,
            unit: selection.subject,
            topic: selection.unit,
        }[entity]

        setSaving(true)
        setError('')
        try {
            if (id) await config.update(id, form, parent)
            else await config.create(form, parent)
            await refreshEntity(entity)
            setEditing(null)
            setNotice(`${config.label} ${id ? 'updated' : 'created'} successfully.`)
        } catch (e) {
            setError(e.message)
        } finally {
            setSaving(false)
        }
    }

    const remove = async (entity, item) => {
        const config = entityConfig[entity]
        if (!config.remove) return
        if (!window.confirm(`Delete this ${config.label.toLowerCase()}? This action cannot be undone.`)) return
        setError('')
        try {
            await config.remove(item.id)
            if (selection[entity]?.id === item.id) {
                const next = { ...selection, [entity]: null }
                const order = ['college', 'branch', 'semester', 'subject', 'unit', 'topic']
                order.slice(order.indexOf(entity) + 1).forEach(key => { next[key] = null })
                setSelection(next)
            }
            await refreshEntity(entity)
            setNotice(`${config.label} deleted successfully.`)
        } catch (e) {
            setError(e.message)
        }
    }

    const savePrerequisites = async () => {
        if (!selection.topic) return
        if (!prerequisites.length) {
            setError('Select at least one prerequisite. The current API does not accept an empty list.')
            return
        }
        setSaving(true)
        try {
            await replaceTopicPrerequisites(selection.topic.id, prerequisites.map(Number))
            await loadChildren('topic', selection.unit)
            setNotice('Topic prerequisites updated.')
            setError('')
        } catch (e) {
            setError(e.message)
        } finally {
            setSaving(false)
        }
    }

    const lists = [
        { key: 'college', title: 'Colleges', items: data.colleges },
        { key: 'branch', title: 'Branches', items: data.branches, parent: selection.college },
        { key: 'semester', title: 'Semesters', items: data.semesters, parent: selection.branch },
        { key: 'subject', title: 'Subjects', items: data.subjects, parent: selection.semester },
        { key: 'unit', title: 'Units', items: data.units, parent: selection.subject },
        { key: 'topic', title: 'Topics', items: data.topics, parent: selection.unit },
    ]

    const displayName = (entity, item) => {
        if (entity === 'semester') return `Semester ${item.semesterNumber}`
        if (entity === 'unit') return `Unit ${item.unitNumber}: ${item.title}`
        if (entity === 'topic') return `${item.sequenceNumber}. ${item.title}`
        return item.name || item.title
    }

    return (
        <main className="admin-academic-page">
            <header className="admin-academic-header">
                <div>
                    <span className="admin-eyebrow">BUDDY · ADMINISTRATION</span>
                    <h1>Academic content management</h1>
                    <p>Organize colleges, curriculum, topics and learning structure.</p>
                </div>
                <button className="admin-secondary-button" onClick={loadColleges}>Refresh data</button>
            </header>

            <section className="admin-academic-summary">
                <div><strong>{data.colleges.length}</strong><span>Colleges</span></div>
                <div><strong>{data.branches.length}</strong><span>Branches</span></div>
                <div><strong>{data.subjects.length}</strong><span>Subjects</span></div>
                <div><strong>{data.topics.length}</strong><span>Topics</span></div>
            </section>

            <section className="admin-curriculum-path">
                <div className="admin-curriculum-path-heading">
                    <span>YOUR CURRENT LOCATION</span>
                    <span>{selection.topic ? 'Topic selected' : selection.unit ? 'Unit selected' : selection.subject ? 'Subject selected' : selection.semester ? 'Semester selected' : selection.branch ? 'Branch selected' : selection.college ? 'College selected' : 'Choose a college to begin'}</span>
                </div>
                <div className="admin-curriculum-breadcrumb">
                    {[
                        { key: 'college', label: 'College' },
                        { key: 'branch', label: 'Branch' },
                        { key: 'semester', label: 'Semester' },
                        { key: 'subject', label: 'Subject' },
                        { key: 'unit', label: 'Unit' },
                        { key: 'topic', label: 'Topic' },
                    ].map((level, index) => (
                        <div className={`admin-breadcrumb-item ${selection[level.key] ? 'is-complete' : ''} ${activeEntity === level.key ? 'is-active' : ''}`} key={level.key}>
                            <span>{index + 1}</span>
                            <div>
                                <small>{level.label}</small>
                                <strong>
                                    {selection[level.key]
                                        ? displayName(level.key, selection[level.key])
                                        : 'Not selected'}
                                </strong>
                            </div>
                        </div>
                    ))}
                </div>
            </section>

            {error && <div className="admin-alert admin-alert-error">{error}</div>}
            {notice && <div className="admin-alert admin-alert-success">{notice}</div>}

            <section className="admin-hierarchy-section">
                <div className="admin-section-heading">
                    <div>
                        <h2>Curriculum hierarchy</h2>
                        <p>Select a level to load and manage its children.</p>
                    </div>
                    <button className="admin-primary-button" onClick={() => startCreate(activeEntity)}>
                        + Add {entityConfig[activeEntity].label}
                    </button>
                </div>

                {loading ? <p className="admin-loading">Loading academic data...</p> : (
                    <div className="admin-hierarchy-grid">
                        {lists.map(list => (
                            <div className="admin-hierarchy-column" key={list.key}>
                                <div className="admin-column-heading">
                                    <h3>{list.title}</h3>
                                    <span>{list.items.length}</span>
                                </div>
                                {!list.parent && list.key !== 'college' ? (
                                    <p className="admin-muted">Select the previous level.</p>
                                ) : list.parent === null && list.key !== 'college' ? (
                                    <p className="admin-muted">Select the previous level.</p>
                                ) : list.items.length === 0 ? (
                                    <p className="admin-muted">No records available.</p>
                                ) : list.items.map(item => (
                                    <div
                                        className={`admin-hierarchy-item ${selection[list.key]?.id === item.id ? 'is-selected' : ''}`}
                                        key={item.id}
                                    >
                                        <button className="admin-item-select" onClick={() => choose(list.key, item)}>
                                            <span>{displayName(list.key, item)}</span>
                                            <small>#{item.id}</small>
                                        </button>
                                        <div className="admin-item-actions">
                                            <button onClick={() => startEdit(list.key, item)}>Edit</button>
                                            {entityConfig[list.key].remove && (
                                                <button className="admin-delete-link" onClick={() => remove(list.key, item)}>Delete</button>
                                            )}
                                        </div>
                                    </div>
                                ))}
                                {list.key === 'college' || list.parent ? (
                                    <button className="admin-add-inline" onClick={() => startCreate(list.key)}>
                                        + Add {entityConfig[list.key].label}
                                    </button>
                                ) : null}
                            </div>
                        ))}
                    </div>
                )}
            </section>

            {selection.semester && (
                <section className="admin-content-panel">
                    <div className="admin-section-heading">
                        <div>
                            <h2>Sections</h2>
                            <p>Manage class sections for the selected semester.</p>
                        </div>
                        <button className="admin-primary-button" onClick={() => startCreate('section')}>+ Add section</button>
                    </div>
                    <div className="admin-record-list">
                        {data.sections.map(item => (
                            <div className="admin-record-row" key={item.id}>
                                <span>{item.name}</span>
                                <div>
                                    <button onClick={() => startEdit('section', item)}>Edit</button>
                                    <button className="admin-delete-link" onClick={() => remove('section', item)}>Delete</button>
                                </div>
                            </div>
                        ))}
                        {!data.sections.length && <p className="admin-muted">No sections in this semester.</p>}
                    </div>
                </section>
            )}

            {selection.semester && (
                <section className="admin-content-panel admin-qb-panel">
                    <div className="admin-section-heading">
                        <div>
                            <h2>Section Question Bank Files</h2>
                            <p>Upload PDFs or images and allocate them to sections in this semester.</p>
                        </div>
                        <button
                            type="button"
                            className="admin-secondary-button"
                            onClick={loadQuestionBankFiles}
                            disabled={questionBankFilesLoading}
                        >
                            Refresh files
                        </button>
                    </div>

                    <form className="admin-edit-form" onSubmit={uploadQuestionBankFile}>
                        <div className="admin-qb-upload-grid">
                            <div className="admin-form-field">
                                <label htmlFor="admin-qb-file">Choose file (PDF, JPG, JPEG or PNG; max 10 MB)</label>
                                <input
                                    id="admin-qb-file"
                                    type="file"
                                    accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                                    onChange={e => setSelectedQuestionBankFile(e.target.files?.[0] || null)}
                                    required
                                />
                            </div>
                            <div className="admin-form-field">
                                <label htmlFor="admin-qb-section">Target sections (Ctrl-click to select multiple)</label>
                                <select
                                    id="admin-qb-section"
                                    multiple
                                    size={Math.min(Math.max(data.sections.length, 3), 6)}
                                    value={questionBankTargetSectionIds}
                                    onChange={e => setQuestionBankTargetSectionIds(
                                        Array.from(e.target.selectedOptions, option => option.value)
                                    )}
                                    required
                                >
                                    {data.sections.map(section => (
                                        <option key={section.id} value={String(section.id)}>
                                            Section {section.name}
                                        </option>
                                    ))}
                                </select>
                            </div>
                        </div>
                        <div className="admin-form-actions">
                            <button
                                className="admin-primary-button"
                                type="submit"
                                disabled={questionBankFileSaving || !data.sections.length || questionBankTargetSectionIds.length === 0}
                            >
                                {questionBankFileSaving ? 'Please wait...' : 'Upload and allocate'}
                            </button>
                        </div>
                    </form>

                    <div className="admin-qb-file-list">
                        <h3>Uploaded files</h3>
                        {questionBankFilesLoading ? (
                            <p className="admin-muted">Loading files...</p>
                        ) : questionBankFiles.length ? (
                            questionBankFiles.map(file => (
                                <div className="admin-qb-file-row" key={file.id}>
                                    <div className="admin-qb-file-info">
                                        <strong>{file.originalFilename}</strong>
                                        <span>
                                            {file.contentType} · {Math.ceil(file.fileSize / 1024)} KB
                                        </span>
                                        <span>
                                            Allocated to: {file.allocatedSections?.length
                                                ? file.allocatedSections.map(section => section.sectionName).join(', ')
                                                : 'No sections'}
                                        </span>
                                    </div>
                                    <div className="admin-qb-file-actions">
                                        <button
                                            type="button"
                                            onClick={() => allocateQuestionBankFile(file)}
                                            disabled={
                                                questionBankFileSaving ||
                                                questionBankTargetSectionIds.length === 0 ||
                                                questionBankTargetSectionIds.every(sectionId =>
                                                    file.allocatedSections?.some(
                                                        section => Number(section.sectionId) === Number(sectionId)
                                                    )
                                                )
                                            }
                                        >
                                            Allocate to selected section
                                        </button>
                                        <button
                                            type="button"
                                            className="admin-delete-link"
                                            onClick={() => removeQuestionBankFile(file)}
                                            disabled={questionBankFileSaving}
                                        >
                                            Delete
                                        </button>
                                    </div>
                                </div>
                            ))
                        ) : (
                            <p className="admin-muted">No section question bank files have been uploaded yet.</p>
                        )}
                    </div>
                </section>
            )}

            {selection.topic && (
                <section className="admin-content-panel">
                    <div className="admin-section-heading">
                        <div>
                            <h2>Topic prerequisites</h2>
                            <p>Choose prerequisite topics from the current unit.</p>
                        </div>
                    </div>
                    <div className="admin-prerequisite-list">
                        {data.topics.filter(t => t.id !== selection.topic.id).map(topic => (
                            <label key={topic.id}>
                                <input
                                    type="checkbox"
                                    checked={prerequisites.includes(topic.id)}
                                    onChange={e => setPrerequisites(old =>
                                        e.target.checked
                                            ? [...old, topic.id]
                                            : old.filter(id => id !== topic.id)
                                    )}
                                />
                                {topic.sequenceNumber}. {topic.title}
                            </label>
                        ))}
                    </div>
                    <button className="admin-primary-button" disabled={saving} onClick={savePrerequisites}>
                        Save prerequisites
                    </button>
                    <p className="admin-muted">The backend currently requires at least one prerequisite to save this list.</p>
                </section>
            )}

            {selection.topic && (
                <>
                    <section className="admin-content-panel">
                        <div className="admin-section-heading">
                            <div>
                                <h2>Learning resources</h2>
                                <p>Manage videos, articles, documents and notes for this topic.</p>
                            </div>
                            <button className="admin-primary-button" onClick={() => startContentCreate('resource')}>
                                + Add resource
                            </button>
                        </div>

                        {contentLoading ? (
                            <p className="admin-muted">Loading resources...</p>
                        ) : resources.length === 0 ? (
                            <p className="admin-muted">No resources added to this topic yet.</p>
                        ) : (
                            <div className="admin-record-list">
                                {resources.map(item => (
                                    <div className="admin-record-row" key={item.id}>
                                        <div>
                                            <strong>{item.title}</strong>
                                            <small>{item.resourceType}</small>
                                            <a href={item.url} target="_blank" rel="noreferrer">{item.url}</a>
                                            {item.description && <p>{item.description}</p>}
                                        </div>
                                        <div>
                                            <button onClick={() => startContentEdit('resource', item)}>Edit</button>
                                            <button className="admin-delete-link" onClick={() => removeContent('resource', item)}>Delete</button>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        )}
                    </section>

                    <section className="admin-content-panel">
                        <div className="admin-section-heading">
                            <div>
                                <h2>Question bank</h2>
                                <p>Create practice questions and attach previous-year exam details.</p>
                            </div>
                            <button className="admin-primary-button" onClick={() => startContentCreate('question')}>
                                + Add question
                            </button>
                        </div>

                        {contentLoading ? (
                            <p className="admin-muted">Loading questions...</p>
                        ) : questions.length === 0 ? (
                            <p className="admin-muted">No questions added to this topic yet.</p>
                        ) : (
                            <div className="admin-record-list">
                                {questions.map(item => (
                                    <div className={`admin-record-row ${selectedQuestion?.id === item.id ? 'is-selected' : ''}`} key={item.id}>
                                        <button className="admin-item-select" onClick={() => chooseQuestion(item)}>
                                            <span>{item.questionText}</span>
                                            <small>{item.questionType} · {item.difficulty} · {item.marks} marks · {item.sourceType}</small>
                                        </button>
                                        <div>
                                            <button onClick={() => startContentEdit('question', item)}>Edit</button>
                                            <button className="admin-delete-link" onClick={() => removeContent('question', item)}>Delete</button>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        )}
                    </section>
                </>
            )}

            {selectedQuestion?.sourceType === 'PYQ' && (
                <section className="admin-content-panel">
                    <div className="admin-section-heading">
                        <div>
                            <h2>Previous-year question details</h2>
                            <p>Selected question #{selectedQuestion.id}</p>
                        </div>
                        <button className="admin-delete-link" onClick={removePyqDetails}>Delete PYQ details</button>
                    </div>

                    <form className="admin-edit-form" onSubmit={savePyq}>
                        {[
                            { name: 'examYear', label: 'Exam year', type: 'number' },
                            { name: 'examSession', label: 'Exam session' },
                            { name: 'university', label: 'University' },
                            { name: 'paperCode', label: 'Paper code' },
                        ].map(field => (
                            <label className="admin-form-field" key={field.name}>
                                <span>{field.label}</span>
                                <input
                                    type={field.type || 'text'}
                                    min={field.type === 'number' ? '1900' : undefined}
                                    required={field.name === 'examYear'}
                                    value={pyqDetails?.[field.name] ?? ''}
                                    onChange={e => setPyqDetails(old => ({
                                        ...(old || {}),
                                        [field.name]: e.target.value,
                                    }))}
                                />
                            </label>
                        ))}
                        <button className="admin-primary-button" disabled={saving}>
                            {saving ? 'Saving...' : 'Save PYQ details'}
                        </button>
                    </form>
                </section>
            )}

            {contentEditing && (
                <div className="admin-modal-backdrop" role="presentation" onMouseDown={e => {
                    if (e.target === e.currentTarget) setContentEditing(null)
                }}>
                    <form className="admin-edit-form" onSubmit={saveContent}>
                        <div className="admin-section-heading">
                            <div>
                                <h2>{contentEditing.id ? 'Edit' : 'Create'} {contentFormConfig[contentEditing.type].label}</h2>
                                <p>Enter the content details.</p>
                            </div>
                            <button type="button" className="admin-close-button" onClick={() => setContentEditing(null)}>×</button>
                        </div>

                        {contentFormConfig[contentEditing.type].fields.map(field => (
                            <label className="admin-form-field" key={field.name}>
                                <span>{field.label}</span>
                                {field.type === 'textarea' ? (
                                    <textarea
                                        required={field.required}
                                        value={contentForm[field.name] ?? ''}
                                        onChange={e => setContentForm(old => ({
                                            ...old,
                                            [field.name]: e.target.value,
                                        }))}
                                    />
                                ) : field.type === 'select' ? (
                                    <select
                                        required={field.required}
                                        value={contentForm[field.name] ?? ''}
                                        onChange={e => setContentForm(old => ({
                                            ...old,
                                            [field.name]: e.target.value,
                                        }))}
                                    >
                                        <option value="">Select {field.label.toLowerCase()}</option>
                                        {field.options.map(option => (
                                            <option key={option} value={option}>{option.replaceAll('_', ' ')}</option>
                                        ))}
                                    </select>
                                ) : (
                                    <input
                                        type={field.type || 'text'}
                                        required={field.required}
                                        min={field.name === 'marks' ? '0.01' : undefined}
                                        step={field.name === 'marks' ? '0.01' : '1'}
                                        value={contentForm[field.name] ?? ''}
                                        onChange={e => setContentForm(old => ({
                                            ...old,
                                            [field.name]: e.target.value,
                                        }))}
                                    />
                                )}
                            </label>
                        ))}

                        <div className="admin-form-actions">
                            <button type="button" className="admin-secondary-button" onClick={() => setContentEditing(null)}>Cancel</button>
                            <button className="admin-primary-button" disabled={saving}>
                                {saving ? 'Saving...' : 'Save content'}
                            </button>
                        </div>
                    </form>
                </div>
            )}
            {editing && (
                <div className="admin-modal-backdrop" role="presentation" onMouseDown={e => {
                    if (e.target === e.currentTarget) setEditing(null)
                }}>
                    <form className="admin-edit-form" onSubmit={save}>
                        <div className="admin-section-heading">
                            <div>
                                <h2>{editing.id ? 'Edit' : 'Create'} {entityConfig[editing.entity].label}</h2>
                                <p>Enter the academic record details.</p>
                            </div>
                            <button type="button" className="admin-close-button" onClick={() => setEditing(null)}>×</button>
                        </div>
                        {entityConfig[editing.entity].fields.map(field => (
                            <label className="admin-form-field" key={field.name}>
                                <span>{field.label}</span>
                                {field.type === 'textarea' ? (
                                    <textarea
                                        required={field.required}
                                        value={form[field.name] ?? ''}
                                        onChange={e => setForm(f => ({ ...f, [field.name]: e.target.value }))}
                                    />
                                ) : (
                                    <input
                                        type={field.type || 'text'}
                                        required={field.required}
                                        min={field.type === 'number' ? '0.01' : undefined}
                                        step={field.name === 'credits' ? '0.01' : '1'}
                                        value={form[field.name] ?? ''}
                                        onChange={e => setForm(f => ({ ...f, [field.name]: e.target.value }))}
                                    />
                                )}
                            </label>
                        ))}
                        <div className="admin-form-actions">
                            <button type="button" className="admin-secondary-button" onClick={() => setEditing(null)}>Cancel</button>
                            <button className="admin-primary-button" disabled={saving}>
                                {saving ? 'Saving...' : 'Save record'}
                            </button>
                        </div>
                    </form>
                </div>
            )}
        </main>
    )
}

export default AdminAcademicManagement