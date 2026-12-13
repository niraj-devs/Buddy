import { useCallback, useEffect, useState } from 'react'
import {
    getCareerPaths, createCareerPath, updateCareerPath, setCareerPathStatus,
    getRoadmaps, createRoadmap, updateRoadmap, setRoadmapStatus,
    getRoadmapSkills, addRoadmapSkill, removeRoadmapSkill, reorderRoadmapSkills,
    getAdminSkills, getSkillPrerequisites, addSkillPrerequisite, removeSkillPrerequisite,
} from '../services/adminDevelopmentService'
import './AdminDevelopmentManagement.css'

const emptyPath = { name: '', description: '' }
const emptyRoadmap = { name: '', description: '', version: '1' }

export default function AdminRoadmapManagement() {
    const [paths, setPaths] = useState([])
    const [selectedPath, setSelectedPath] = useState('')
    const [roadmaps, setRoadmaps] = useState([])
    const [selectedRoadmap, setSelectedRoadmap] = useState('')
    const [roadmapSkills, setRoadmapSkills] = useState([])
    const [allSkills, setAllSkills] = useState([])
    const [prerequisites, setPrerequisites] = useState([])
    const [selectedRoadmapSkill, setSelectedRoadmapSkill] = useState('')
    const [selectedTargetSkill, setSelectedTargetSkill] = useState('')
    const [selectedPrerequisite, setSelectedPrerequisite] = useState('')
    const [pathForm, setPathForm] = useState(emptyPath)
    const [roadmapForm, setRoadmapForm] = useState(emptyRoadmap)
    const [editingPath, setEditingPath] = useState(null)
    const [editingRoadmap, setEditingRoadmap] = useState(null)
    const [loading, setLoading] = useState(true)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState('')
    const [success, setSuccess] = useState('')

    const run = async action => {
        try {
            setSaving(true)
            setError('')
            setSuccess('')
            await action()
        } catch (err) {
            setError(err.message)
        } finally {
            setSaving(false)
        }
    }

    const loadPaths = useCallback(async () => {
        try {
            setLoading(true)
            const data = await getCareerPaths()
            const items = Array.isArray(data) ? data : []
            setPaths(items)
            if (!selectedPath && items.length) setSelectedPath(String(items[0].id))
        } catch (err) {
            setError(err.message)
        } finally {
            setLoading(false)
        }
    }, [selectedPath])

    const loadRoadmaps = useCallback(async () => {
        if (!selectedPath) {
            setRoadmaps([])
            setSelectedRoadmap('')
            return
        }
        try {
            const data = await getRoadmaps(selectedPath)
            const items = Array.isArray(data) ? data : []
            setRoadmaps(items)
            if (!items.some(item => String(item.id) === selectedRoadmap)) {
                setSelectedRoadmap(items.length ? String(items[0].id) : '')
            }
        } catch (err) {
            setError(err.message)
        }
    }, [selectedPath, selectedRoadmap])

    const loadSkills = useCallback(async () => {
        if (!selectedRoadmap) {
            setRoadmapSkills([])
            return
        }
        try {
            const data = await getRoadmapSkills(selectedRoadmap)
            setRoadmapSkills(Array.isArray(data) ? data : [])
        } catch (err) {
            setError(err.message)
        }
    }, [selectedRoadmap])

    const loadPrerequisites = useCallback(async () => {
        if (!selectedTargetSkill) {
            setPrerequisites([])
            return
        }
        try {
            const data = await getSkillPrerequisites(selectedTargetSkill)
            setPrerequisites(Array.isArray(data) ? data : [])
        } catch (err) {
            setError(err.message)
        }
    }, [selectedTargetSkill])

    useEffect(() => { loadPaths() }, [loadPaths])
    useEffect(() => { loadRoadmaps() }, [loadRoadmaps])
    useEffect(() => { loadSkills() }, [loadSkills])
    useEffect(() => { loadPrerequisites() }, [loadPrerequisites])

    useEffect(() => {
        getAdminSkills()
            .then(data => setAllSkills(Array.isArray(data) ? data : []))
            .catch(err => setError(err.message))
    }, [])

    const submitPath = event => {
        event.preventDefault()
        run(async () => {
            const payload = {
                name: pathForm.name.trim(),
                description: pathForm.description.trim(),
            }
            if (!payload.name) throw new Error('Career path name is required.')
            if (editingPath) {
                await updateCareerPath(editingPath, payload)
                setSuccess('Career path updated.')
            } else {
                await createCareerPath(payload)
                setSuccess('Career path created.')
            }
            setPathForm(emptyPath)
            setEditingPath(null)
            await loadPaths()
        })
    }

    const submitRoadmap = event => {
        event.preventDefault()
        run(async () => {
            const payload = {
                name: roadmapForm.name.trim(),
                description: roadmapForm.description.trim(),
                version: roadmapForm.version.trim(),
            }
            if (!payload.name || !payload.version) throw new Error('Roadmap name and version are required.')
            if (editingRoadmap) {
                await updateRoadmap(editingRoadmap, payload)
                setSuccess('Roadmap updated.')
            } else {
                await createRoadmap(selectedPath, payload)
                setSuccess('Roadmap created.')
            }
            setRoadmapForm(emptyRoadmap)
            setEditingRoadmap(null)
            await loadRoadmaps()
        })
    }

    const moveSkill = async (index, direction) => {
        const next = [...roadmapSkills]
        const target = index + direction
        if (target < 0 || target >= next.length) return
        ;[next[index], next[target]] = [next[target], next[index]]
        setRoadmapSkills(next)
        await run(async () => {
            await reorderRoadmapSkills(selectedRoadmap, next.map((item, position) => ({
                skillId: item.skillId ?? item.skill?.id ?? item.id,
                sequenceOrder: position + 1,
            })))
            setSuccess('Skill order saved.')
            await loadSkills()
        })
    }

    const handleAddSkill = () => run(async () => {
        if (!selectedRoadmapSkill) throw new Error('Select a skill to add.')
        await addRoadmapSkill(selectedRoadmap, {
            skillId: Number(selectedRoadmapSkill),
            core: true,
        })
        setSuccess('Skill added to roadmap.')
        await loadSkills()
    })

    const handleAddPrerequisite = () => run(async () => {
        if (!selectedTargetSkill || !selectedPrerequisite) {
            throw new Error('Select both a skill and its prerequisite.')
        }
        if (selectedTargetSkill === selectedPrerequisite) {
            throw new Error('A skill cannot be its own prerequisite.')
        }
        await addSkillPrerequisite(selectedTargetSkill, Number(selectedPrerequisite))
        setSuccess('Prerequisite added.')
        setSelectedPrerequisite('')
        await loadPrerequisites()
    })

    const getSkillId = item => item.skillId ?? item.skill?.id ?? item.id
    const getSkillName = item => item.skillName ?? item.skill?.name ?? item.name ?? 'Unnamed skill'

    return (
        <div className="admin-dev-page">
            <div className="admin-dev-heading">
                <div>
                    <p className="admin-dev-eyebrow">ADMIN WORKSPACE</p>
                    <h1>Career Roadmaps</h1>
                    <p>Manage career paths, roadmap versions, learning sequences and prerequisites.</p>
                </div>
                <div className="admin-dev-stat">
                    <strong>{paths.length}</strong>
                    <span>Career paths</span>
                </div>
            </div>

            {error && <div className="admin-dev-alert error">{error}</div>}
            {success && <div className="admin-dev-alert success">{success}</div>}

            <section className="admin-dev-panel">
                <div className="admin-dev-panel-heading">
                    <div>
                        <h2>{editingPath ? 'Edit career path' : 'Create career path'}</h2>
                        <p>Career paths group related learning roadmaps.</p>
                    </div>
                </div>
                <form className="admin-dev-form" onSubmit={submitPath}>
                    <label>
                        Career path name *
                        <input value={pathForm.name} onChange={e => setPathForm({ ...pathForm, name: e.target.value })} placeholder="e.g. Java Backend Developer" required />
                    </label>
                    <label>
                        Description
                        <input value={pathForm.description} onChange={e => setPathForm({ ...pathForm, description: e.target.value })} placeholder="Describe this career path" />
                    </label>
                    <div className="admin-dev-actions full-width">
                        <button className="admin-dev-primary" disabled={saving}>{editingPath ? 'Update path' : 'Create path'}</button>
                        {editingPath && <button type="button" className="admin-dev-secondary" onClick={() => { setEditingPath(null); setPathForm(emptyPath) }}>Cancel</button>}
                    </div>
                </form>

                <div className="admin-dev-list">
                    {loading ? <p className="admin-dev-muted">Loading career paths...</p> : paths.map(path => (
                        <div className={`admin-dev-list-item ${String(path.id) === selectedPath ? 'selected' : ''}`} key={path.id}>
                            <button className="admin-dev-list-select" onClick={() => setSelectedPath(String(path.id))}>
                                <strong>{path.name}</strong>
                                <span>{path.description || 'No description'}</span>
                            </button>
                            <span className={`admin-dev-tag ${path.active ? 'active' : 'inactive'}`}>{path.active ? 'Active' : 'Inactive'}</span>
                            <button className="admin-dev-text-button" onClick={() => { setEditingPath(path.id); setPathForm({ name: path.name || '', description: path.description || '' }) }}>Edit</button>
                            <button className="admin-dev-text-button" disabled={saving} onClick={() => run(async () => { await setCareerPathStatus(path.id, !path.active); setSuccess('Career path status updated.'); await loadPaths() })}>{path.active ? 'Deactivate' : 'Activate'}</button>
                        </div>
                    ))}
                    {!loading && paths.length === 0 && <div className="admin-dev-empty">No career paths yet. Create one above.</div>}
                </div>
            </section>

            <section className="admin-dev-panel">
                <div className="admin-dev-panel-heading">
                    <div>
                        <h2>Roadmap versions</h2>
                        <p>Select a career path to manage its roadmaps.</p>
                    </div>
                    <select className="admin-dev-search" value={selectedPath} onChange={e => setSelectedPath(e.target.value)}>
                        <option value="">Select career path</option>
                        {paths.map(path => <option key={path.id} value={path.id}>{path.name}</option>)}
                    </select>
                </div>

                {selectedPath && (
                    <>
                        <form className="admin-dev-form" onSubmit={submitRoadmap}>
                            <label>
                                Roadmap name *
                                <input value={roadmapForm.name} onChange={e => setRoadmapForm({ ...roadmapForm, name: e.target.value })} placeholder="e.g. Java Backend Developer Roadmap" required />
                            </label>
                            <label>
                                Version *
                                <input value={roadmapForm.version} onChange={e => setRoadmapForm({ ...roadmapForm, version: e.target.value })} placeholder="1" required />
                            </label>
                            <label className="full-width">
                                Description
                                <textarea rows={2} value={roadmapForm.description} onChange={e => setRoadmapForm({ ...roadmapForm, description: e.target.value })} placeholder="Roadmap description" />
                            </label>
                            <div className="admin-dev-actions full-width">
                                <button className="admin-dev-primary" disabled={saving}>{editingRoadmap ? 'Update roadmap' : 'Create roadmap'}</button>
                                {editingRoadmap && <button type="button" className="admin-dev-secondary" onClick={() => { setEditingRoadmap(null); setRoadmapForm(emptyRoadmap) }}>Cancel</button>}
                            </div>
                        </form>

                        <div className="roadmap-card-grid">
    {roadmaps.map(roadmap => (
        <article
            className={`roadmap-card ${String(roadmap.id) === selectedRoadmap ? 'selected' : ''}`}
            key={roadmap.id}
        >
            <div className="roadmap-card-top">
                <span className="roadmap-version">VERSION {roadmap.version}</span>
                <span className={`admin-dev-tag ${roadmap.active ? 'active' : 'inactive'}`}>
                    {roadmap.active ? 'Active' : 'Inactive'}
                </span>
            </div>

            <button
                type="button"
                className="roadmap-card-select"
                onClick={() => setSelectedRoadmap(String(roadmap.id))}
            >
                <strong>{roadmap.name}</strong>
                <span>{roadmap.description || 'No description provided.'}</span>
            </button>

            <div className="roadmap-card-footer">
                <span className="roadmap-card-id">Roadmap #{roadmap.id}</span>
                <div className="roadmap-card-actions">
                    <button
                        type="button"
                        className="admin-dev-text-button"
                        onClick={() => {
                            setEditingRoadmap(roadmap.id)
                            setRoadmapForm({
                                name: roadmap.name || '',
                                description: roadmap.description || '',
                                version: String(roadmap.version ?? '1')
                            })
                        }}
                    >
                        Edit
                    </button>
                    <button
                        type="button"
                        className="admin-dev-text-button"
                        disabled={saving}
                        onClick={() => run(async () => {
                            await setRoadmapStatus(roadmap.id, !roadmap.active)
                            setSuccess('Roadmap status updated.')
                            await loadRoadmaps()
                        })}
                    >
                        {roadmap.active ? 'Deactivate' : 'Activate'}
                    </button>
                </div>
            </div>
        </article>
    ))}

    {roadmaps.length === 0 && (
        <div className="admin-dev-empty">
            No roadmaps for this career path yet.
        </div>
    )}
</div>
                    </>
                )}
            </section>

            <section className="admin-dev-panel">
                <div className="admin-dev-panel-heading">
                    <div>
                        <h2>Roadmap skills</h2>
                        <p>Add skills and arrange their learning sequence.</p>
                    </div>
                    <span className="admin-dev-tag">{roadmapSkills.length} skills</span>
                </div>

                {!selectedRoadmap ? <div className="admin-dev-empty">Select or create a roadmap first.</div> : (
                    <>
                        <div className="admin-dev-inline-form">
                            <select value={selectedRoadmapSkill} onChange={e => setSelectedRoadmapSkill(e.target.value)}>
                                <option value="">Choose a skill</option>
                                {allSkills.map(skill => <option key={skill.id} value={skill.id}>{skill.name} ({skill.category})</option>)}
                            </select>
                            <button className="admin-dev-primary" disabled={saving || !selectedRoadmapSkill} onClick={handleAddSkill}>Add skill</button>
                        </div>

                        <div className="roadmap-skill-grid">
    {roadmapSkills.map((item, index) => (
        <article className="roadmap-skill-card" key={getSkillId(item)}>
            <div className="roadmap-skill-card-top">
                <span className="roadmap-skill-order">
                    {String(index + 1).padStart(2, '0')}
                </span>
                <span className={`roadmap-skill-type ${item.core === false ? 'optional' : 'core'}`}>
                    {item.core === false ? 'Optional' : 'Core'}
                </span>
            </div>

            <div className="roadmap-skill-info">
                <strong>{getSkillName(item)}</strong>
                <span>{item.category ?? item.skill?.category ?? 'General skill'}</span>
            </div>

            <div className="roadmap-skill-actions">
                <button
                    type="button"
                    className="roadmap-skill-icon-button"
                    title="Move up"
                    aria-label="Move skill up"
                    disabled={saving || index === 0}
                    onClick={() => moveSkill(index, -1)}
                >↑</button>
                <button
                    type="button"
                    className="roadmap-skill-icon-button"
                    title="Move down"
                    aria-label="Move skill down"
                    disabled={saving || index === roadmapSkills.length - 1}
                    onClick={() => moveSkill(index, 1)}
                >↓</button>
                <button
                    type="button"
                    className="roadmap-skill-remove"
                    disabled={saving}
                    onClick={() => run(async () => {
                        await removeRoadmapSkill(selectedRoadmap, getSkillId(item))
                        setSuccess('Skill removed from roadmap.')
                        await loadSkills()
                    })}
                >Remove</button>
            </div>
        </article>
    ))}

    {roadmapSkills.length === 0 && (
        <div className="admin-dev-empty">
            No skills added to this roadmap yet.
        </div>
    )}
</div>
                    </>
                )}
            </section>

            <section className="admin-dev-panel">
                <div className="admin-dev-panel-heading">
                    <div>
                        <h2>Skill prerequisites</h2>
                        <p>Define which skills must be completed before another skill.</p>
                    </div>
                </div>

                <div className="admin-dev-inline-form">
                    <select value={selectedTargetSkill} onChange={e => setSelectedTargetSkill(e.target.value)}>
                        <option value="">Choose target skill</option>
                        {allSkills.map(skill => <option key={skill.id} value={skill.id}>{skill.name}</option>)}
                    </select>
                    <select value={selectedPrerequisite} onChange={e => setSelectedPrerequisite(e.target.value)}>
                        <option value="">Choose prerequisite</option>
                        {allSkills.filter(skill => String(skill.id) !== selectedTargetSkill).map(skill => <option key={skill.id} value={skill.id}>{skill.name}</option>)}
                    </select>
                    <button className="admin-dev-primary" disabled={saving || !selectedTargetSkill || !selectedPrerequisite} onClick={handleAddPrerequisite}>Add prerequisite</button>
                </div>

                {!selectedTargetSkill ? <div className="admin-dev-empty">Choose a target skill to view its prerequisites.</div> : (
                    <div className="admin-dev-list">
                        {prerequisites.map(item => (
                            <div className="admin-dev-list-item" key={item.id}>
                                <div className="admin-dev-list-select">
                                    <strong>{item.prerequisiteSkillName ?? item.prerequisiteSkill?.name ?? item.name ?? 'Prerequisite skill'}</strong>
                                    <span>Required before the selected skill</span>
                                </div>
                                <button className="admin-dev-text-button danger" disabled={saving} onClick={() => run(async () => { await removeSkillPrerequisite(item.id); setSuccess('Prerequisite removed.'); await loadPrerequisites() })}>Remove</button>
                            </div>
                        ))}
                        {prerequisites.length === 0 && <div className="admin-dev-empty">No prerequisites configured.</div>}
                    </div>
                )}
            </section>
        </div>
    )
}