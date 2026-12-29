import { useCallback, useEffect, useState } from 'react'
import {
    getAdminOpportunities,
    getAdminSkills,
    getAdminOpportunitySkills,
    createAdminOpportunity,
    updateAdminOpportunity,
    updateAdminOpportunityStatus,
    replaceAdminOpportunitySkills,
    syncArbeitnow,
    syncRemotive,
} from '../services/adminOpportunityService'
import './AdminOpportunityManagement.css'

const emptyForm = {
    title: '',
    organization: '',
    description: '',
    opportunityType: 'INTERNSHIP',
    location: '',
    workMode: 'REMOTE',
    minCgpa: '',
    targetGradYear: '',
    applicationUrl: '',
    deadline: '',
}

const types = [
    'INTERNSHIP', 'JOB', 'HACKATHON',
    'SCHOLARSHIP', 'COMPETITION', 'OTHER',
]

const modes = ['ONSITE', 'REMOTE', 'HYBRID']

function AdminOpportunityManagement() {
    const [opportunities, setOpportunities] = useState([])
    const [skills, setSkills] = useState([])
    const [loading, setLoading] = useState(true)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState('')
    const [notice, setNotice] = useState('')
    const [editing, setEditing] = useState(null)
    const [editorOpen, setEditorOpen] = useState(false)
    const [form, setForm] = useState(emptyForm)
    const [selectedSkills, setSelectedSkills] = useState({})
    const [search, setSearch] = useState('')
    const [currentPage, setCurrentPage] = useState(0)
    const [totalElements, setTotalElements] = useState(0)
    const [totalPages, setTotalPages] = useState(0)
    const [syncing, setSyncing] = useState(false)

    const loadData = useCallback(async () => {
        setLoading(true)
        setError('')

        try {
            const [opportunityData, skillData] = await Promise.all([
                getAdminOpportunities(currentPage, 50, search),
                getAdminSkills(),
            ])

            setOpportunities(opportunityData?.content || [])
            setTotalElements(opportunityData?.totalElements || 0)
            setTotalPages(opportunityData?.totalPages || 0)
            setSkills(skillData || [])
        } catch (e) {
            setError(e.message)
        } finally {
            setLoading(false)
        }
    }, [currentPage, search])

    useEffect(() => {
        loadData()
    }, [loadData])

    const setField = (name, value) => {
        setForm(current => ({ ...current, [name]: value }))
    }

    const resetEditor = () => {
        setEditorOpen(false)
        setEditing(null)
        setForm(emptyForm)
        setSelectedSkills({})
    }

    const startCreate = () => {
        resetEditor()
        setEditorOpen(true)
        setError('')
        setNotice('')
    }

    const startEdit = async opportunity => {
        setEditorOpen(true)
        setError('')
        setNotice('')
        setEditing(opportunity.id)
        setForm({
            title: opportunity.title || '',
            organization: opportunity.organization || '',
            description: opportunity.description || '',
            opportunityType: opportunity.opportunityType || 'INTERNSHIP',
            location: opportunity.location || '',
            workMode: opportunity.workMode || 'REMOTE',
            minCgpa: opportunity.minCgpa ?? '',
            targetGradYear: opportunity.targetGradYear ?? '',
            applicationUrl: opportunity.applicationUrl || '',
            deadline: opportunity.deadline
                ? opportunity.deadline.slice(0, 16)
                : '',
        })

        try {
            const assigned = await getAdminOpportunitySkills(opportunity.id)
            const selection = {}

            ;(assigned || []).forEach(skill => {
                selection[skill.skillId] = {
                    required: skill.required,
                }
            })

            setSelectedSkills(selection)
        } catch (e) {
            setError(e.message)
        }
    }

    const toggleSkill = skillId => {
        setSelectedSkills(current => {
            const next = { ...current }

            if (next[skillId]) {
                delete next[skillId]
            } else {
                next[skillId] = { required: true }
            }

            return next
        })
    }

    const toggleRequired = skillId => {
        setSelectedSkills(current => ({
            ...current,
            [skillId]: {
                required: !current[skillId].required,
            },
        }))
    }

    const handleSubmit = async event => {
        event.preventDefault()
        setError('')
        setNotice('')

        const selected = Object.entries(selectedSkills).map(
            ([skillId, value]) => ({
                skillId: Number(skillId),
                required: value.required,
            })
        )

        if (selected.length === 0) {
            setError('Assign at least one skill to this opportunity.')
            return
        }

        const payload = {
            ...form,
            minCgpa: form.minCgpa === '' ? null : Number(form.minCgpa),
            targetGradYear: form.targetGradYear === ''
                ? null
                : Number(form.targetGradYear),
            deadline: form.deadline || null,
        }

        setSaving(true)

        try {
            let saved

            if (editing) {
                saved = await updateAdminOpportunity(editing, payload)
            } else {
                saved = await createAdminOpportunity(payload)
            }

            await replaceAdminOpportunitySkills(saved.id, selected)

            setNotice(editing
                ? 'Opportunity updated successfully.'
                : 'Opportunity created successfully.')

            resetEditor()
            await loadData()
        } catch (e) {
            setError(e.message)
        } finally {
            setSaving(false)
        }
    }

    const toggleStatus = async opportunity => {
        setError('')
        setNotice('')

        try {
            await updateAdminOpportunityStatus(
                opportunity.id,
                !opportunity.active
            )
            setNotice('Opportunity status updated.')
            await loadData()
        } catch (e) {
            setError(e.message)
        }
    }


    const syncProvider = async (provider) => {
        setError('')
        setNotice('')
        setSyncing(true)
        try {
            const result = provider === 'ARBEITNOW'
                ? await syncArbeitnow()
                : await syncRemotive()
            setNotice(`${provider}: fetched ${result.fetched}, inserted ${result.inserted}, updated ${result.updated}.`)
            await loadData()
        } catch (e) {
            setError(e.message || `${provider} sync failed.`)
        } finally {
            setSyncing(false)
        }
    }
    const filteredOpportunities = opportunities


    return (
        <main className="admin-opportunities-page">
            <header className="admin-opportunities-header">
                <div>
                    <span className="admin-opportunities-eyebrow">
                        PLATFORM MANAGEMENT
                    </span>
                    <h1>Opportunities</h1>
                    <p>Manage internships, jobs, hackathons and skill requirements.</p>
                </div>
                <div className="admin-opportunities-actions">
                    <button type="button" className="admin-opportunities-primary"
                        onClick={() => syncProvider('ARBEITNOW')} disabled={syncing}>
                        {syncing ? 'Syncing...' : 'Sync Arbeitnow'}
                    </button>
                    <button type="button" className="admin-opportunities-cancel" disabled
                        title="Pending provider permission">
                        Remotive (pending permission)
                    </button>
                </div>
                <button
                    type="button"
                    className="admin-opportunities-primary"
                    onClick={startCreate}
                >
                    + Create opportunity
                </button>
            </header>

            {error && <div className="admin-opportunities-alert error">{error}</div>}
            {notice && <div className="admin-opportunities-alert success">{notice}</div>}

            <section className="admin-opportunities-summary">
                <div>
                    <strong>{totalElements}</strong>
                    <span>Total matching opportunities</span>
                </div>
                <div>
                    <strong>{Array.isArray(opportunities) ? opportunities.filter(item => item.active).length : 0}</strong>
                    <span>Active on page</span>
                </div>
                <div>
                    <strong>{Array.isArray(opportunities) ? opportunities.filter(item => !item.active).length : 0}</strong>
                    <span>Inactive on page</span>
                </div>
                <div>
                    <strong>{skills.length}</strong>
                    <span>Available skills</span>
                </div>
            </section>

            <section className="admin-opportunities-list">
                <div className="admin-opportunities-list-header">
                    <div>
                        <h2>Opportunity catalogue</h2>
                        <p>All opportunities registered on Buddy.</p>
                    </div>
                    <input
                        value={search}
                        onChange={event => { setSearch(event.target.value); setCurrentPage(0) }}
                        placeholder="Search opportunities..."
                        aria-label="Search opportunities"
                    />
                </div>

                {loading ? (
                    <p className="admin-opportunities-empty">Loading opportunities...</p>
                ) : filteredOpportunities.length === 0 ? (
                    <p className="admin-opportunities-empty">No opportunities found.</p>
                ) : (
                    <div className="admin-opportunities-table-wrap">
                        <table className="admin-opportunities-table">
                            <thead>
                                <tr>
                                    <th>Opportunity</th>
                                    <th>Type</th>
                                    <th>Work mode</th>
                                    <th>Status</th>
                                    <th>Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                {filteredOpportunities.map(opportunity => (
                                    <tr key={opportunity.id}>
                                        <td>
                                            <strong>{opportunity.title}</strong>
                                            <span>{opportunity.organization}</span>
                                        </td>
                                        <td>{opportunity.opportunityType}</td>
                                        <td>{opportunity.workMode || '-'}</td>
                                        <td>
                                            <span className={`admin-opportunities-status ${opportunity.active ? 'active' : 'inactive'}`}>
                                                {opportunity.active ? 'Active' : 'Inactive'}
                                            </span>
                                        </td>
                                        <td>
                                            <div className="admin-opportunities-actions">
                                                <button
                                                    type="button"
                                                    onClick={() => startEdit(opportunity)}
                                                >
                                                    Edit
                                                </button>
                                                <button
                                                    type="button"
                                                    onClick={() => toggleStatus(opportunity)}
                                                >
                                                    {opportunity.active ? 'Deactivate' : 'Activate'}
                                                </button>
                                            </div>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
                <div className="admin-opportunities-pagination">
                    <button
                        type="button"
                        disabled={loading || currentPage === 0}
                        onClick={() => setCurrentPage(page => page - 1)}
                    >
                        Previous
                    </button>
                    <span>
                        Page {totalPages === 0 ? 0 : currentPage + 1} of {totalPages}
                    </span>
                    <button
                        type="button"
                        disabled={loading || currentPage + 1 >= totalPages}
                        onClick={() => setCurrentPage(page => page + 1)}
                    >
                        Next
                    </button>
                </div>
            </section>

            {editorOpen && (
                <section className="admin-opportunities-editor">
                    <div className="admin-opportunities-editor-heading">
                        <div>
                            <span className="admin-opportunities-eyebrow">
                                {editing ? 'UPDATE RECORD' : 'NEW RECORD'}
                            </span>
                            <h2>{editing ? 'Edit opportunity' : 'Create opportunity'}</h2>
                        </div>
                        <button
                            type="button"
                            className="admin-opportunities-cancel"
                            onClick={resetEditor}
                        >
                            Close
                        </button>
                    </div>

                    <form onSubmit={handleSubmit}>
                        <div className="admin-opportunities-form-grid">
                            <label>
                                Opportunity title *
                                <input required maxLength="200" value={form.title}
                                    onChange={e => setField('title', e.target.value)} />
                            </label>
                            <label>
                                Organization *
                                <input required maxLength="200" value={form.organization}
                                    onChange={e => setField('organization', e.target.value)} />
                            </label>
                            <label>
                                Opportunity type *
                                <select required value={form.opportunityType}
                                    onChange={e => setField('opportunityType', e.target.value)}>
                                    {types.map(type => <option key={type}>{type}</option>)}
                                </select>
                            </label>
                            <label>
                                Work mode
                                <select value={form.workMode}
                                    onChange={e => setField('workMode', e.target.value)}>
                                    {modes.map(mode => <option key={mode}>{mode}</option>)}
                                </select>
                            </label>
                            <label>
                                Location
                                <input maxLength="200" value={form.location}
                                    onChange={e => setField('location', e.target.value)} />
                            </label>
                            <label>
                                Minimum CGPA
                                <input type="number" min="0" max="10" step="0.01"
                                    value={form.minCgpa}
                                    onChange={e => setField('minCgpa', e.target.value)} />
                            </label>
                            <label>
                                Target graduation year
                                <input type="number" min="0" step="1"
                                    value={form.targetGradYear}
                                    onChange={e => setField('targetGradYear', e.target.value)} />
                            </label>
                            <label>
                                Application deadline
                                <input type="datetime-local" value={form.deadline}
                                    onChange={e => setField('deadline', e.target.value)} />
                            </label>
                            <label className="full">
                                Application URL
                                <input type="url" maxLength="1000" value={form.applicationUrl}
                                    onChange={e => setField('applicationUrl', e.target.value)} />
                            </label>
                            <label className="full">
                                Description
                                <textarea rows="4" value={form.description}
                                    onChange={e => setField('description', e.target.value)} />
                            </label>
                        </div>

                        <div className="admin-opportunities-skills-heading">
                            <div>
                                <h3>Required skills</h3>
                                <p>Select skills and mark each as required or optional.</p>
                            </div>
                            <span>{Object.keys(selectedSkills).length} selected</span>
                        </div>

                        <div className="admin-opportunities-skill-list">
                            {skills.map(skill => {
                                const selected = selectedSkills[skill.id]

                                return (
                                    <div className="admin-opportunities-skill" key={skill.id}>
                                        <label className="admin-opportunities-skill-name">
                                            <input
                                                type="checkbox"
                                                checked={Boolean(selected)}
                                                onChange={() => toggleSkill(skill.id)}
                                            />
                                            <span>
                                                <strong>{skill.name}</strong>
                                                <small>{skill.category || 'GENERAL'}</small>
                                            </span>
                                        </label>
                                        {selected && (
                                            <label className="admin-opportunities-required">
                                                <input
                                                    type="checkbox"
                                                    checked={selected.required}
                                                    onChange={() => toggleRequired(skill.id)}
                                                />
                                                Required
                                            </label>
                                        )}
                                    </div>
                                )
                            })}
                            {skills.length === 0 && (
                                <p>No skills are available in the catalogue.</p>
                            )}
                        </div>

                        <div className="admin-opportunities-form-actions">
                            <button type="button" className="admin-opportunities-cancel"
                                onClick={resetEditor}>
                                Cancel
                            </button>
                            <button type="submit" className="admin-opportunities-primary"
                                disabled={saving}>
                                {saving ? 'Saving...' : editing ? 'Save changes' : 'Create opportunity'}
                            </button>
                        </div>
                    </form>
                </section>
            )}

            {editing === null && opportunities.length > 0 && (
                <p className="admin-opportunities-hint">
                    Select "Create opportunity" to add a new opportunity.
                </p>
            )}
        </main>
    )
}

export default AdminOpportunityManagement
