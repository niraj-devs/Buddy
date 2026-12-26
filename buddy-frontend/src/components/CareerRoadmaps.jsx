import { useEffect, useState } from 'react'
import {
    getCareerPaths,
    getRoadmaps,
    getRoadmapSkills,
    getRoadmapProgress,
    updateSkillProgress,
    submitSkillEvidence,
    getSkillEvidence,
    getMyRoadmapResources,
    getMyRoadmapProjects,
} from '../services/careerRoadmapService'
import { getMyProfile } from '../services/authService'
import './CareerRoadmaps.css'

function CareerRoadmaps() {
    const [careerPaths, setCareerPaths] = useState([])
    const [roadmaps, setRoadmaps] = useState([])
    const [skills, setSkills] = useState([])
    const [skillResources, setSkillResources] = useState({})
    const [projects, setProjects] = useState([])
    const [selectedPath, setSelectedPath] = useState('')
    const [selectedRoadmap, setSelectedRoadmap] = useState('')
    const [progress, setProgress] = useState(null)
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [updatingSkillId, setUpdatingSkillId] = useState(null)
    const [progressError, setProgressError] = useState('')
    const [progressSuccess, setProgressSuccess] = useState('')
    const [evidenceSkillId, setEvidenceSkillId] = useState(null)
    const [evidenceItems, setEvidenceItems] = useState({})
    const [evidenceForm, setEvidenceForm] = useState({
        evidenceType: 'PROJECT', title: '', description: '', referenceUrl: '', evidenceDate: ''
    })
    const [evidenceSaving, setEvidenceSaving] = useState(false)
    const [evidenceMessage, setEvidenceMessage] = useState('')

    useEffect(() => {
        const controller = new AbortController()

        Promise.all([
            getCareerPaths(controller.signal),
            getMyProfile().catch(() => null),
        ])
            .then(([paths, profile]) => {
                if (controller.signal.aborted) return

                setCareerPaths(paths)

                if (paths.length > 0) {
                    const assignedPath = paths.find(
                        path =>
                            path.name?.trim().toLowerCase() ===
                            profile?.careerPathName?.trim().toLowerCase()
                    )

                    setSelectedPath(String((assignedPath || paths[0]).id))
                }
            })
            .catch(err => {
                if (!controller.signal.aborted) setError(err.message)
            })
            .finally(() => {
                if (!controller.signal.aborted) setLoading(false)
            })

        return () => controller.abort()
    }, [])

    useEffect(() => {
        if (!selectedPath) return

        const controller = new AbortController()

        setRoadmaps([])
        setSkills([])
        setProgress(null)
        setSelectedRoadmap('')
        setError('')
        setLoading(true)

        getRoadmaps(selectedPath, controller.signal)
            .then(items => {
                if (controller.signal.aborted) return

                setRoadmaps(items)

                if (items.length > 0) {
                    setSelectedRoadmap(String(items[0].id))
                }
            })
            .catch(err => {
                if (!controller.signal.aborted) setError(err.message)
            })
            .finally(() => {
                if (!controller.signal.aborted) setLoading(false)
            })

        return () => controller.abort()
    }, [selectedPath])

    useEffect(() => {
        if (!selectedRoadmap) return

        const controller = new AbortController()

        setSkills([])
        setSkillResources({})
        setProjects([])
        setProgress(null)
        setError('')
        setLoading(true)

        Promise.all([
            getRoadmapSkills(selectedRoadmap, controller.signal),
            getRoadmapProgress(selectedRoadmap, controller.signal),
            getMyRoadmapProjects(selectedRoadmap, controller.signal).catch(() => []),
        ])
            .then(async ([roadmapSkills, roadmapProgress, roadmapProjects]) => {
                if (controller.signal.aborted) return

                const orderedSkills = [...roadmapSkills].sort(
                    (a, b) => a.sequenceOrder - b.sequenceOrder
                )

                setSkills(orderedSkills)
                setProgress(roadmapProgress)
                setProjects(roadmapProjects || [])

                const resourceResults = await Promise.all(
                    orderedSkills.map(async skill => {
                        try {
                            const resources = await getMyRoadmapResources(
                                skill.roadmapSkillId,
                                controller.signal
                            )
                            return [skill.roadmapSkillId, resources || []]
                        } catch {
                            return [skill.roadmapSkillId, []]
                        }
                    })
                )

                if (!controller.signal.aborted) {
                    setSkillResources(Object.fromEntries(resourceResults))
                }
            })
            .catch(err => {
                if (!controller.signal.aborted) setError(err.message)
            })
            .finally(() => {
                if (!controller.signal.aborted) setLoading(false)
            })

        return () => controller.abort()
    }, [selectedRoadmap])


    const handleProgressUpdate = async (skillId, value) => {
        const progressPercentage = Number(value)

        if (!Number.isFinite(progressPercentage) || progressPercentage < 0 || progressPercentage > 100) {
            setProgressError('Progress must be between 0 and 100.')
            return
        }

        setUpdatingSkillId(skillId)
        setProgressError('')
        setProgressSuccess('')

        try {
            await updateSkillProgress(skillId, progressPercentage)

            const [updatedSkills, updatedProgress] = await Promise.all([
                getRoadmapSkills(selectedRoadmap),
                getRoadmapProgress(selectedRoadmap),
            ])

            setSkills(
                [...updatedSkills].sort(
                    (a, b) => a.sequenceOrder - b.sequenceOrder
                )
            )
            setProgress(updatedProgress)
            setProgressSuccess('Skill progress saved successfully.')
        } catch (err) {
            setProgressError(err.message || 'Unable to update skill progress.')
        } finally {
            setUpdatingSkillId(null)
        }
    }
    const openEvidence = async skillId => {
        if (evidenceSkillId === skillId) {
            setEvidenceSkillId(null)
            return
        }

        setEvidenceSkillId(skillId)
        setEvidenceMessage('')

        try {
            const data = await getSkillEvidence(skillId)
            setEvidenceItems(current => ({ ...current, [skillId]: data || [] }))
        } catch (err) {
            setEvidenceMessage(err.message)
        }
    }

    const handleEvidenceSubmit = async event => {
        event.preventDefault()
        if (!evidenceSkillId) return

        if (!evidenceForm.title.trim()) {
            setEvidenceMessage('Evidence title is required.')
            return
        }

        setEvidenceSaving(true)
        setEvidenceMessage('')
        try {
            await submitSkillEvidence(evidenceSkillId, {
                ...evidenceForm,
                title: evidenceForm.title.trim(),
                description: evidenceForm.description.trim(),
                referenceUrl: evidenceForm.referenceUrl.trim() || null,
                evidenceDate: evidenceForm.evidenceDate || null,
            })

            const updated = await getSkillEvidence(evidenceSkillId)
            setEvidenceItems(current => ({ ...current, [evidenceSkillId]: updated || [] }))
            setEvidenceForm({
                evidenceType: 'PROJECT', title: '', description: '', referenceUrl: '', evidenceDate: ''
            })
            setEvidenceMessage('Evidence submitted. It is now pending review.')
        } catch (err) {
            setEvidenceMessage(err.message)
        } finally {
            setEvidenceSaving(false)
        }
    }
    const percentage = Number(progress?.progressPercentage ?? 0)

    return (
        <main className="career-roadmaps">
            <header className="career-roadmaps-header">
                <p className="career-roadmaps-eyebrow">YOUR CAREER JOURNEY</p>
                <h1>Career Roadmaps</h1>
                <p>Follow a structured learning path and build skills step by step.</p>
            </header>

            <section className="roadmap-selection">
                <div>
                    <label htmlFor="career-path-select">Career path</label>
                    <select
                        id="career-path-select"
                        value={selectedPath}
                        onChange={event => setSelectedPath(event.target.value)}
                    >
                        <option value="">Select a career path</option>
                        {careerPaths.map(path => (
                            <option key={path.id} value={path.id}>
                                {path.name}
                            </option>
                        ))}
                    </select>
                </div>

                <div>
                    <label htmlFor="roadmap-select">Learning roadmap</label>
                    <select
                        id="roadmap-select"
                        value={selectedRoadmap}
                        onChange={event => setSelectedRoadmap(event.target.value)}
                        disabled={roadmaps.length === 0}
                    >
                        <option value="">Select a roadmap</option>
                        {roadmaps.map(roadmap => (
                            <option key={roadmap.id} value={roadmap.id}>
                                {roadmap.name} {roadmap.version ? `(v${roadmap.version})` : ''}
                            </option>
                        ))}
                    </select>
                </div>
            </section>

            {loading && <p className="roadmap-notice">Loading career roadmap...</p>}

            {error && <p className="roadmap-error" role="alert">{error}</p>}

            {!loading && !error && careerPaths.length === 0 && (
                <p className="roadmap-notice">No career paths are available yet.</p>
            )}

            {!loading && !error && selectedPath && roadmaps.length === 0 && (
                <p className="roadmap-notice">No active roadmaps are available for this career path.</p>
            )}

            {!loading && !error && selectedRoadmap && (
                <>
                    <section className="roadmap-progress">
                        <div className="roadmap-progress-heading">
                            <div>
                                <p>YOUR PROGRESS</p>
                                <h2>{progress?.roadmapName || 'Roadmap progress'}</h2>
                            </div>
                            <strong>{percentage}%</strong>
                        </div>

                        <progress value={percentage} max="100" />

                        <div className="roadmap-progress-stats">
                            <span>{progress?.completedSkills ?? 0} completed</span>
                            <span>{progress?.totalSkills ?? skills.length} total skills</span>
                        </div>
                    </section>

                    <section className="roadmap-skills-section">
                        {progressSuccess && <p className="roadmap-success" role="status">{progressSuccess}</p>}
                        {progressError && <p className="roadmap-error" role="alert">{progressError}</p>}
                        <div className="roadmap-section-heading">
                            <h2>Learning path</h2>
                            <p>Complete skills in sequence to unlock the next steps.</p>
                        </div>

                        {skills.length === 0 ? (
                            <p className="roadmap-notice">No skills have been added to this roadmap yet.</p>
                        ) : (
                            <div className="roadmap-skill-list">
                                {skills.map((skill, index) => (
                                    <article
                                        key={skill.skillId}
                                        className={`roadmap-skill-card ${skill.unlocked ? 'is-unlocked' : 'is-locked'}`}
                                    >
                                        <div className="roadmap-skill-number">
                                            {skill.unlocked ? index + 1 : "\u{1F512}"}
                                        </div>

                                        <div className="roadmap-skill-content">
                                            <div className="roadmap-skill-title">
                                                <h3>{skill.name}</h3>
                                                {skill.core && <span>CORE SKILL</span>}
                                            </div>

                                            <p>{skill.description || 'Build this skill as part of your career journey.'}</p>

                                            <div className="roadmap-skill-meta">
                                                <span className="roadmap-meta-category">
                                                    {skill.category || 'General'}
                                                </span>
                                                <span className={`roadmap-meta-stage ${(skill.stage || 'BEGINNER').toLowerCase()}`}>
                                                    {(skill.stage || 'BEGINNER').replaceAll('_', ' ')}
                                                </span>
                                                <span className={`roadmap-meta-status ${!skill.unlocked ? 'locked' : Number(skill.academicProgressPercentage || 0) >= 100 ? 'academic-complete' : (skill.status || 'NOT_STARTED').toLowerCase()}`}>
                                                    {!skill.unlocked ? 'LOCKED' : Number(skill.academicProgressPercentage || 0) >= 100 ? 'ACADEMIC COMPLETE' : (skill.status || 'NOT_STARTED').replaceAll('_', ' ')}
                                                </span>
                                                <span className="roadmap-meta-percentage">
                                                    {Number(skill.overallProgressPercentage ?? skill.progressPercentage ?? 0)}%
                                                </span>
                                            </div>

                                            <progress
                                                value={Number(skill.overallProgressPercentage ?? skill.progressPercentage ?? 0)}
                                                max="100"
                                            />

                                            <div className="roadmap-progress-breakdown">
                                                <span>Manual: {Number(skill.progressPercentage || 0)}%</span>
                                                <span>Academic: {Number(skill.academicProgressPercentage || 0)}%</span>
                                            </div>
                                            {skill.unlocked && (
                                                <div className="roadmap-skill-update">
                                                    <label>
                                                        Update progress (%)
                                                        <input
                                                            type="number"
                                                            min="0"
                                                            max="100"
                                                            value={skill.progressPercentage ?? 0}
                                                            onChange={event => {
                                                                const value = event.target.value

                                                                if (value === '' || (Number(value) >= 0 && Number(value) <= 100)) {
                                                                    setSkills(current =>
                                                                        current.map(item =>
                                                                            item.skillId === skill.skillId
                                                                                ? { ...item, progressPercentage: value }
                                                                                : item
                                                                        )
                                                                    )
                                                                }
                                                            }}
                                                        />
                                                    </label>

                                                    <button
                                                        type="button"
                                                        disabled={updatingSkillId === skill.skillId}
                                                        onClick={() =>
                                                            handleProgressUpdate(skill.skillId, skill.progressPercentage)
                                                        }
                                                    >
                                                        {updatingSkillId === skill.skillId ? 'Saving...' : 'Save progress'}
                                                    </button>
                                                </div>
                                            )}

                                            {skill.unlocked && (
                                                <div className="roadmap-evidence">
                                                    <button
                                                        type="button"
                                                        className="roadmap-evidence-toggle"
                                                        onClick={() => openEvidence(skill.skillId)}
                                                    >
                                                        {evidenceSkillId === skill.skillId ? 'Close evidence' : 'Submit / view evidence'}
                                                    </button>

                                                    {evidenceSkillId === skill.skillId && (
                                                        <div className="roadmap-evidence-panel">
                                                            <h4>Skill evidence</h4>
                                                            <form onSubmit={handleEvidenceSubmit}>
                                                                <label>
                                                                    Evidence type
                                                                    <select
                                                                        value={evidenceForm.evidenceType}
                                                                        onChange={event => setEvidenceForm(current => ({ ...current, evidenceType: event.target.value }))}
                                                                    >
                                                                        {['PROJECT', 'GITHUB', 'CERTIFICATION', 'ACADEMIC', 'ASSESSMENT', 'MANUAL'].map(type => (
                                                                            <option key={type} value={type}>{type}</option>
                                                                        ))}
                                                                    </select>
                                                                </label>
                                                                <label>
                                                                    Title
                                                                    <input
                                                                        required
                                                                        maxLength="200"
                                                                        value={evidenceForm.title}
                                                                        onChange={event => setEvidenceForm(current => ({ ...current, title: event.target.value }))}
                                                                        placeholder="e.g. Spring Boot REST API project"
                                                                    />
                                                                </label>
                                                                <label>
                                                                    Description
                                                                    <textarea
                                                                        rows="3"
                                                                        value={evidenceForm.description}
                                                                        onChange={event => setEvidenceForm(current => ({ ...current, description: event.target.value }))}
                                                                        placeholder="Describe what you completed..."
                                                                    />
                                                                </label>
                                                                <label>
                                                                    Reference URL
                                                                    <input
                                                                        type="url"
                                                                        value={evidenceForm.referenceUrl}
                                                                        onChange={event => setEvidenceForm(current => ({ ...current, referenceUrl: event.target.value }))}
                                                                        placeholder="https://github.com/..."
                                                                    />
                                                                </label>
                                                                <label>
                                                                    Evidence date
                                                                    <input
                                                                        type="date"
                                                                        value={evidenceForm.evidenceDate}
                                                                        onChange={event => setEvidenceForm(current => ({ ...current, evidenceDate: event.target.value }))}
                                                                    />
                                                                </label>
                                                                <button type="submit" disabled={evidenceSaving}>
                                                                    {evidenceSaving ? 'Submitting...' : 'Submit evidence'}
                                                                </button>
                                                            </form>

                                                            {evidenceMessage && <p className="roadmap-evidence-message">{evidenceMessage}</p>}

                                                            <div className="roadmap-evidence-history">
                                                                <h4>Previous submissions</h4>
                                                                {(evidenceItems[skill.skillId] || []).length === 0 ? (
                                                                    <p>No evidence submitted for this skill yet.</p>
                                                                ) : evidenceItems[skill.skillId].map(item => (
                                                                    <article key={item.id}>
                                                                        <strong>{item.title}</strong>
                                                                        <span className={`roadmap-evidence-status ${(item.verificationStatus || 'PENDING').toLowerCase()}`}>
                                                                            {item.verificationStatus || 'PENDING'}
                                                                        </span>
                                                                        {item.reviewNote && <p>Review note: {item.reviewNote}</p>}
                                                                    </article>
                                                                ))}
                                                            </div>
                                                        </div>
                                                    )}
                                                </div>
                                            )}
                                            {!skill.unlocked && (
                                                <p className="roadmap-prerequisites">
                                                    Prerequisites: {
                                                        skill.unmetPrerequisites?.length
                                                            ? skill.unmetPrerequisites.join(', ')
                                                            : 'Complete earlier skills'
                                                    }
                                                </p>
                                            )}

                                            {(skillResources[skill.roadmapSkillId] || []).length > 0 && (
                                                <div className="roadmap-skill-resources">
                                                    <h4>Learning resources</h4>
                                                    <ul>
                                                        {skillResources[skill.roadmapSkillId].map(resource => (
                                                            <li key={resource.id}>
                                                                <a href={resource.url} target="_blank" rel="noopener noreferrer">
                                                                    {resource.title}
                                                                </a>
                                                                {resource.resourceType && (
                                                                    <span>{resource.resourceType.replaceAll('_', ' ')}</span>
                                                                )}
                                                            </li>
                                                        ))}
                                                    </ul>
                                                </div>
                                            )}
                                        </div>

                                        <span className={`roadmap-access ${skill.unlocked ? 'unlocked' : 'locked'}`}>
                                            {skill.unlocked ? 'Unlocked' : 'Locked'}
                                        </span>
                                    </article>
                                ))}
                            </div>
                        )}
                    </section>

                    <section className="roadmap-projects-section">
                        <div className="roadmap-section-heading">
                            <h2>Practical projects</h2>
                            <p>Apply your learning by building projects at each stage.</p>
                        </div>

                        {projects.length === 0 ? (
                            <p className="roadmap-notice">No projects have been added to this roadmap yet.</p>
                        ) : (
                            <div className="roadmap-project-list">
                                {projects.map(project => (
                                    <article key={project.id} className="roadmap-project-card">
                                        <div className="roadmap-project-title">
                                            <h3>{project.title}</h3>
                                            {project.stage && (
                                                <span>{project.stage.replaceAll('_', ' ')}</span>
                                            )}
                                        </div>
                                        <p>{project.description}</p>
                                        {project.expectedOutcome && (
                                            <p className="roadmap-project-outcome">
                                                <strong>Expected outcome:</strong> {project.expectedOutcome}
                                            </p>
                                        )}
                                    </article>
                                ))}
                            </div>
                        )}
                    </section>
                </>
            )}
        </main>
    )
}

export default CareerRoadmaps
