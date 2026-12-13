import { useCallback, useEffect, useMemo, useState } from 'react'
import {
    getAdminSkills,
    createAdminSkill,
    updateAdminSkill,
} from '../services/adminDevelopmentService'
import './AdminDevelopmentManagement.css'

const emptyForm = { name: '', category: '', description: '' }

export default function AdminSkillManagement() {
    const [skills, setSkills] = useState([])
    const [form, setForm] = useState(emptyForm)
    const [editingId, setEditingId] = useState(null)
    const [search, setSearch] = useState('')
    const [loading, setLoading] = useState(true)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState('')
    const [success, setSuccess] = useState('')

    const loadSkills = useCallback(async () => {
        try {
            setLoading(true)
            setError('')
            const data = await getAdminSkills()
            setSkills(Array.isArray(data) ? data : [])
        } catch (err) {
            setError(err.message)
        } finally {
            setLoading(false)
        }
    }, [])

    useEffect(() => { loadSkills() }, [loadSkills])

    const filteredSkills = useMemo(() => {
        const term = search.trim().toLowerCase()
        if (!term) return skills
        return skills.filter(skill =>
            [skill.name, skill.category, skill.description]
                .some(value => value?.toLowerCase().includes(term))
        )
    }, [skills, search])

    const resetForm = () => {
        setForm(emptyForm)
        setEditingId(null)
    }

    const handleEdit = skill => {
        setEditingId(skill.id)
        setForm({
            name: skill.name || '',
            category: skill.category || '',
            description: skill.description || '',
        })
        setError('')
        setSuccess('')
        window.scrollTo({ top: 0, behavior: 'smooth' })
    }

    const handleSubmit = async event => {
        event.preventDefault()
        setError('')
        setSuccess('')

        if (!form.name.trim() || !form.category.trim()) {
            setError('Skill name and category are required.')
            return
        }

        try {
            setSaving(true)
            const payload = {
                name: form.name.trim(),
                category: form.category.trim(),
                description: form.description.trim(),
            }

            if (editingId) {
                await updateAdminSkill(editingId, payload)
                setSuccess('Skill updated successfully.')
            } else {
                await createAdminSkill(payload)
                setSuccess('Skill created successfully.')
            }

            resetForm()
            await loadSkills()
        } catch (err) {
            setError(err.message)
        } finally {
            setSaving(false)
        }
    }

    return (
        <div className="admin-dev-page">
            <div className="admin-dev-heading">
                <div>
                    <p className="admin-dev-eyebrow">ADMIN WORKSPACE</p>
                    <h1>Skill Library</h1>
                    <p>Manage the platform-wide skills used across career roadmaps.</p>
                </div>
                <div className="admin-dev-stat">
                    <strong>{skills.length}</strong>
                    <span>Total skills</span>
                </div>
            </div>

            {error && <div className="admin-dev-alert error">{error}</div>}
            {success && <div className="admin-dev-alert success">{success}</div>}

            <section className="admin-dev-panel">
                <div className="admin-dev-panel-heading">
                    <div>
                        <h2>{editingId ? 'Edit skill' : 'Create skill'}</h2>
                        <p>Define a reusable skill for learning paths.</p>
                    </div>
                </div>

                <form className="admin-dev-form" onSubmit={handleSubmit}>
                    <label>
                        Skill name *
                        <input
                            value={form.name}
                            onChange={e => setForm({ ...form, name: e.target.value })}
                            placeholder="e.g. Java Programming"
                            required
                        />
                    </label>
                    <label>
                        Category *
                        <input
                            value={form.category}
                            onChange={e => setForm({ ...form, category: e.target.value })}
                            placeholder="e.g. Programming"
                            required
                        />
                    </label>
                    <label className="full-width">
                        Description
                        <textarea
                            value={form.description}
                            onChange={e => setForm({ ...form, description: e.target.value })}
                            placeholder="Describe what this skill covers..."
                            rows={3}
                        />
                    </label>
                    <div className="admin-dev-actions full-width">
                        <button className="admin-dev-primary" disabled={saving}>
                            {saving ? 'Saving...' : editingId ? 'Update skill' : 'Create skill'}
                        </button>
                        {editingId && (
                            <button type="button" className="admin-dev-secondary" onClick={resetForm}>
                                Cancel
                            </button>
                        )}
                    </div>
                </form>
            </section>

            <section className="admin-dev-panel">
                <div className="admin-dev-panel-heading">
                    <div>
                        <h2>All skills</h2>
                        <p>Search and maintain the skill catalogue.</p>
                    </div>
                    <input
                        className="admin-dev-search"
                        value={search}
                        onChange={e => setSearch(e.target.value)}
                        placeholder="Search skills..."
                    />
                </div>

                {loading ? (
                    <p className="admin-dev-muted">Loading skills...</p>
                ) : filteredSkills.length === 0 ? (
                    <div className="admin-dev-empty">
                        {skills.length === 0 ? 'No skills have been created yet.' : 'No matching skills found.'}
                    </div>
                ) : (
                    <div className="admin-dev-table-wrap">
                        <table className="admin-dev-table">
                            <thead>
                                <tr>
                                    <th>Skill</th>
                                    <th>Category</th>
                                    <th>Description</th>
                                    <th>Action</th>
                                </tr>
                            </thead>
                            <tbody>
                                {filteredSkills.map(skill => (
                                    <tr key={skill.id}>
                                        <td><strong>{skill.name}</strong></td>
                                        <td><span className="admin-dev-tag">{skill.category}</span></td>
                                        <td>{skill.description || '—'}</td>
                                        <td>
                                            <button
                                                className="admin-dev-text-button"
                                                onClick={() => handleEdit(skill)}
                                            >
                                                Edit
                                            </button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>
        </div>
    )
}