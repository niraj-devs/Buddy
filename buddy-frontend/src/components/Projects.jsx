import { useEffect, useState } from 'react'
import {
    getProjects,
    createProject,
    updateProject,
    deleteProject,
} from '../services/projectService'
import {
    getCareerPaths,
    getRoadmaps,
    getRoadmapSkills,
} from '../services/careerRoadmapService'
import './Projects.css'

const EMPTY_FORM = {
    title: '',
    description: '',
    repositoryUrl: '',
    liveDemoUrl: '',
    startDate: '',
    endDate: '',
    status: 'IN_PROGRESS',
    skillIds: [],
}

const STATUS_LABELS = {
    IN_PROGRESS: 'In Progress',
    COMPLETED: 'Completed',
    ON_HOLD: 'On Hold',
}

function Projects() {
    const [projects, setProjects] = useState([])
    const [skills, setSkills] = useState([])
    const [form, setForm] = useState(EMPTY_FORM)
    const [editingId, setEditingId] = useState(null)
    const [showForm, setShowForm] = useState(false)
    const [loading, setLoading] = useState(true)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState('')
    const [notice, setNotice] = useState('')

    useEffect(() => {
        const controller = new AbortController()

        async function loadData() {
            setLoading(true)
            setError('')

            try {
                const projectResult = await getProjects(controller.signal)

                if (controller.signal.aborted) return

                setProjects(Array.isArray(projectResult) ? projectResult : [])

                const paths = await getCareerPaths(controller.signal)

                if (controller.signal.aborted) return

                if (Array.isArray(paths) && paths.length > 0) {
                    const roadmaps = await getRoadmaps(
                        paths[0].id,
                        controller.signal
                    )

                    if (controller.signal.aborted) return

                    if (Array.isArray(roadmaps) && roadmaps.length > 0) {
                        const roadmapSkills = await getRoadmapSkills(
                            roadmaps[0].id,
                            controller.signal
                        )

                        if (controller.signal.aborted) return

                        setSkills(Array.isArray(roadmapSkills) ? roadmapSkills : [])
                    }
                }
            } catch (err) {
                if (!controller.signal.aborted) {
                    setError(err.message || 'Unable to load projects.')
                }
            } finally {
                if (!controller.signal.aborted) setLoading(false)
            }
        }

        loadData()

        return () => controller.abort()
    }, [])

    const updateField = (event) => {
        const { name, value } = event.target

        setForm(previous => ({
            ...previous,
            [name]: value,
        }))
    }

    const toggleSkill = (skillId) => {
        setForm(previous => ({
            ...previous,
            skillIds: previous.skillIds.includes(skillId)
                ? previous.skillIds.filter(id => id !== skillId)
                : [...previous.skillIds, skillId],
        }))
    }

    const openCreateForm = () => {
        setEditingId(null)
        setForm({ ...EMPTY_FORM })
        setError('')
        setNotice('')
        setShowForm(true)
    }

    const openEditForm = (project) => {
        setEditingId(project.id)
        setForm({
            title: project.title || '',
            description: project.description || '',
            repositoryUrl: project.repositoryUrl || '',
            liveDemoUrl: project.liveDemoUrl || '',
            startDate: project.startDate || '',
            endDate: project.endDate || '',
            status: project.status || 'IN_PROGRESS',
            skillIds: (project.skills || []).map(skill => skill.skillId),
        })
        setError('')
        setNotice('')
        setShowForm(true)
    }

    const closeForm = () => {
        if (saving) return
        setShowForm(false)
        setEditingId(null)
        setForm({ ...EMPTY_FORM })
    }

    const handleSubmit = async (event) => {
        event.preventDefault()
        setError('')
        setNotice('')

        if (
            form.startDate &&
            form.endDate &&
            form.endDate < form.startDate
        ) {
            setError('End date cannot be earlier than start date.')
            return
        }

        const payload = {
            ...form,
            title: form.title.trim(),
            description: form.description.trim(),
            repositoryUrl: form.repositoryUrl.trim(),
            liveDemoUrl: form.liveDemoUrl.trim(),
            startDate: form.startDate || null,
            endDate: form.endDate || null,
            skillIds: form.skillIds,
        }

        setSaving(true)

        try {
            if (editingId) {
                await updateProject(editingId, payload)
            } else {
                await createProject(payload)
            }

            const updatedProjects = await getProjects()
            setProjects(Array.isArray(updatedProjects) ? updatedProjects : [])
            setShowForm(false)
            setEditingId(null)
            setForm({ ...EMPTY_FORM })
            setNotice(editingId ? 'Project updated successfully.' : 'Project created successfully.')
        } catch (err) {
            setError(err.message || 'Unable to save project.')
        } finally {
            setSaving(false)
        }
    }

    const handleDelete = async (project) => {
        const confirmed = window.confirm(
            `Delete "${project.title}"? Its linked project skill evidence will also be removed.`
        )

        if (!confirmed) return

        setError('')
        setNotice('')

        try {
            await deleteProject(project.id)
            setProjects(previous => previous.filter(item => item.id !== project.id))
            setNotice('Project deleted successfully.')
        } catch (err) {
            setError(err.message || 'Unable to delete project.')
        }
    }

    const completedCount = projects.filter(
        project => project.status === 'COMPLETED'
    ).length

    const inProgressCount = projects.filter(
        project => project.status === 'IN_PROGRESS'
    ).length

    return (
        <main className="projects-page">
            <header className="projects-header">
                <div>
                    <p className="projects-eyebrow">BUILD YOUR EXPERIENCE</p>
                    <h1>My Projects</h1>
                    <p>Showcase what you build and connect your projects with the skills you develop.</p>
                </div>

                <button
                    type="button"
                    className="projects-primary-button"
                    onClick={openCreateForm}
                >
                    + Add Project
                </button>
            </header>

            {error && <p className="projects-error" role="alert">{error}</p>}
            {notice && <p className="projects-notice" role="status">{notice}</p>}

            <section className="projects-summary" aria-label="Project summary">
                <article className="projects-summary-card">
                    <span>Total Projects</span>
                    <strong>{projects.length}</strong>
                </article>
                <article className="projects-summary-card">
                    <span>In Progress</span>
                    <strong>{inProgressCount}</strong>
                </article>
                <article className="projects-summary-card">
                    <span>Completed</span>
                    <strong>{completedCount}</strong>
                </article>
            </section>

            {showForm && (
                <section className="projects-form-section">
                    <div className="projects-section-heading">
                        <div>
                            <h2>{editingId ? 'Edit Project' : 'Create a Project'}</h2>
                            <p>Add project details and select the skills demonstrated by your work.</p>
                        </div>
                        <button
                            type="button"
                            className="projects-secondary-button"
                            onClick={closeForm}
                            disabled={saving}
                        >
                            Cancel
                        </button>
                    </div>

                    <form className="projects-form" onSubmit={handleSubmit}>
                        <div className="projects-form-grid">
                            <div className="projects-field projects-field-full">
                                <label htmlFor="project-title">Project title *</label>
                                <input
                                    id="project-title"
                                    name="title"
                                    value={form.title}
                                    onChange={updateField}
                                    maxLength={200}
                                    placeholder="e.g. Student Management System"
                                    required
                                />
                            </div>

                            <div className="projects-field projects-field-full">
                                <label htmlFor="project-description">Description</label>
                                <textarea
                                    id="project-description"
                                    name="description"
                                    value={form.description}
                                    onChange={updateField}
                                    rows={4}
                                    placeholder="What does this project do? What did you build?"
                                />
                            </div>

                            <div className="projects-field">
                                <label htmlFor="project-repository">Repository URL</label>
                                <input
                                    id="project-repository"
                                    name="repositoryUrl"
                                    type="url"
                                    value={form.repositoryUrl}
                                    onChange={updateField}
                                    maxLength={1000}
                                    placeholder="https://github.com/..."
                                />
                            </div>

                            <div className="projects-field">
                                <label htmlFor="project-demo">Live demo URL</label>
                                <input
                                    id="project-demo"
                                    name="liveDemoUrl"
                                    type="url"
                                    value={form.liveDemoUrl}
                                    onChange={updateField}
                                    maxLength={1000}
                                    placeholder="https://..."
                                />
                            </div>

                            <div className="projects-field">
                                <label htmlFor="project-start-date">Start date</label>
                                <input
                                    id="project-start-date"
                                    name="startDate"
                                    type="date"
                                    value={form.startDate}
                                    onChange={updateField}
                                />
                            </div>

                            <div className="projects-field">
                                <label htmlFor="project-end-date">End date</label>
                                <input
                                    id="project-end-date"
                                    name="endDate"
                                    type="date"
                                    value={form.endDate}
                                    onChange={updateField}
                                    min={form.startDate || undefined}
                                />
                            </div>

                            <div className="projects-field projects-field-full">
                                <label htmlFor="project-status">Project status</label>
                                <select
                                    id="project-status"
                                    name="status"
                                    value={form.status}
                                    onChange={updateField}
                                >
                                    <option value="IN_PROGRESS">In Progress</option>
                                    <option value="COMPLETED">Completed</option>
                                    <option value="ON_HOLD">On Hold</option>
                                </select>
                            </div>
                        </div>

                        <div className="projects-skill-selector">
                            <div>
                                <h3>Skills demonstrated</h3>
                                <p>Select the roadmap skills used in this project.</p>
                            </div>

                            {skills.length === 0 ? (
                                <p className="projects-muted">
                                    No roadmap skills are available. You can still save this project.
                                </p>
                            ) : (
                                <div className="projects-skill-options">
                                    {skills.map(skill => {
                                        const skillId = skill.skillId ?? skill.id

                                        return (
                                            <label key={skillId} className="projects-skill-option">
                                                <input
                                                    type="checkbox"
                                                    checked={form.skillIds.includes(skillId)}
                                                    onChange={() => toggleSkill(skillId)}
                                                />
                                                <span>{skill.name}</span>
                                            </label>
                                        )
                                    })}
                                </div>
                            )}
                        </div>

                        <div className="projects-form-actions">
                            <button
                                type="button"
                                className="projects-secondary-button"
                                onClick={closeForm}
                                disabled={saving}
                            >
                                Cancel
                            </button>
                            <button
                                type="submit"
                                className="projects-primary-button"
                                disabled={saving}
                            >
                                {saving ? 'Saving...' : editingId ? 'Save Changes' : 'Create Project'}
                            </button>
                        </div>
                    </form>
                </section>
            )}

            <section className="projects-list-section">
                <div className="projects-section-heading">
                    <div>
                        <h2>Your Projects</h2>
                        <p>Keep track of your practical work and technical experience.</p>
                    </div>
                    <span className="projects-count">{projects.length} projects</span>
                </div>

                {loading && <p className="projects-notice">Loading your projects...</p>}

                {!loading && projects.length === 0 && (
                    <div className="projects-empty-state">
                        <div className="projects-empty-icon" aria-hidden="true">✦</div>
                        <h3>Your project portfolio starts here</h3>
                        <p>Add your first project to connect your practical experience with your career skills.</p>
                        <button
                            type="button"
                            className="projects-primary-button"
                            onClick={openCreateForm}
                        >
                            Add Your First Project
                        </button>
                    </div>
                )}

                {!loading && projects.length > 0 && (
                    <div className="projects-grid">
                        {projects.map(project => (
                            <article className="project-card" key={project.id}>
                                <div className="project-card-top">
                                    <span className={`project-status status-${project.status?.toLowerCase()}`}>
                                        {STATUS_LABELS[project.status] || project.status}
                                    </span>
                                    <span className="project-card-date">
                                        {project.updatedAt
                                            ? `Updated ${new Date(project.updatedAt).toLocaleDateString()}`
                                            : ''}
                                    </span>
                                </div>

                                <h3>{project.title}</h3>

                                <p className="project-description">
                                    {project.description || 'No project description added yet.'}
                                </p>

                                <div className="project-skill-tags">
                                    {(project.skills || []).length > 0 ? (
                                        project.skills.map(skill => (
                                            <span key={skill.skillId}>{skill.skillName}</span>
                                        ))
                                    ) : (
                                        <span className="project-no-skills">No skills linked</span>
                                    )}
                                </div>

                                <div className="project-links">
                                    {project.repositoryUrl && (
                                        <a href={project.repositoryUrl} target="_blank" rel="noreferrer">
                                            Repository ↗
                                        </a>
                                    )}
                                    {project.liveDemoUrl && (
                                        <a href={project.liveDemoUrl} target="_blank" rel="noreferrer">
                                            Live Demo ↗
                                        </a>
                                    )}
                                </div>

                                <div className="project-card-actions">
                                    <button
                                        type="button"
                                        className="projects-secondary-button"
                                        onClick={() => openEditForm(project)}
                                    >
                                        Edit
                                    </button>
                                    <button
                                        type="button"
                                        className="projects-delete-button"
                                        onClick={() => handleDelete(project)}
                                    >
                                        Delete
                                    </button>
                                </div>
                            </article>
                        ))}
                    </div>
                )}
            </section>
        </main>
    )
}

export default Projects