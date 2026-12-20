import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ArrowLeft, LoaderCircle, UserRound, Save } from 'lucide-react'
import { getColleges, getBranches, getSemesters, getCareerPaths } from '../../services/academicService'
import { getMyProfile } from '../../services/authService'
import { apiFetch } from '../../services/api'

export default function StudentProfileSetup({ onCreated }) {
    const navigate = useNavigate()
    const [colleges, setColleges] = useState([])
    const [branches, setBranches] = useState([])
    const [semesters, setSemesters] = useState([])
    const [careerPaths, setCareerPaths] = useState([])

    const [form, setForm] = useState({
        collegeId: '',
        branchId: '',
        semesterId: '',
        careerPathId: '',
        rollNumber: '',
        cgpa: '',
        graduationYear: '',
    })

    const [loading, setLoading] = useState(true)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState('')

    useEffect(() => {
        let active = true

        async function loadOptions() {
            try {
                const [collegeResult, careerPathResult] = await Promise.allSettled([
                    getColleges(),
                    getCareerPaths(),
                ])

                if (!active) return

                if (collegeResult.status === 'fulfilled') {
                    setColleges(collegeResult.value)
                } else {
                    throw collegeResult.reason
                }

                if (careerPathResult.status === 'fulfilled') {
                    setCareerPaths(careerPathResult.value)
                } else {
                    throw careerPathResult.reason
                }

                try {
                    const profileResponse = await getMyProfile()

                    if (!active) return

                    if (profileResponse?.id) {
                        showProfileExists(profileResponse)
                    }
                } catch (profileError) {
                    if (!active) return

                    if (
                        profileError.message === 'Resource not found' ||
                        profileError.message.toLowerCase().includes('not found')
                    ) {
                        console.log('No existing profile - proceeding to setup')
                    } else {
                        throw profileError
                    }
                }
            } catch (err) {
                if (active) {
                    setError(err.message || 'Unable to load profile setup options.')
                }
            } finally {
                if (active) setLoading(false)
            }
        }

        loadOptions()

        return () => {
            active = false
        }
    }, [])

    const showProfileExists = (profile) => {
        // Profile already exists, redirect to dashboard or show view
        navigateToDashboard()
    }

    const navigateToDashboard = () => {
        setTimeout(() => {
            navigate('/dashboard', { replace: true })
        }, 500)
    }

    const handleCollegeChange = async (event) => {
        const collegeId = event.target.value

        setForm(current => ({
            ...current,
            collegeId,
            branchId: '',
            semesterId: '',
        }))
        setBranches([])

        if (!collegeId) return

        try {
            setBranches(await getBranches(collegeId))
        } catch (err) {
            setError('Unable to load branches.')
        }
    }

    const handleBranchChange = async (event) => {
        const branchId = event.target.value

        setForm(current => ({
            ...current,
            branchId,
            semesterId: '',
        }))

        if (!branchId) return

        try {
            setSemesters(await getSemesters(branchId))
        } catch (err) {
            setError('Unable to load semesters.')
        }
    }

    const handleChange = (event) => {
        const { name, value } = event.target
        setForm(current => ({ ...current, [name]: value }))
        setError('')
    }

    const handleSubmit = async (event) => {
        event.preventDefault()
        setError('')

        setSaving(true)

        try {
            const response = await apiFetch('/students/me', {
                method: 'POST',
                body: JSON.stringify({
                    collegeId: Number(form.collegeId),
                    branchId: Number(form.branchId),
                    semesterId: Number(form.semesterId),
                    careerPathId: Number(form.careerPathId),
                    rollNumber: form.rollNumber.trim(),
                    cgpa: form.cgpa === '' ? null : Number(form.cgpa),
                    graduationYear: Number(form.graduationYear),
                }),
            })

            const result = await response.json().catch(() => null)

            if (!response.ok) {
                const validationMessage =
                    result?.message ||
                    result?.detail ||
                    (result?.errors
                        ? Object.values(result.errors).join(' ')
                        : '')

                throw new Error(
                    validationMessage || 'Could not create your student profile.'
                )
            }

            onCreated(result)
        } catch (err) {
            setError(err.message || 'Something went wrong. Please try again.')
        } finally {
            setSaving(false)
        }
    }

    if (loading) {
        return (
            <main className="student-profile-page">
                <div className="profile-state">
                    <LoaderCircle className="profile-spinner" size={28} />
                    <p>Loading profile setup...</p>
                </div>
            </main>
        )
    }

    return (
        <main className="student-profile-page">
            <div className="student-profile-container">
                <Link className="profile-back-link" to="/dashboard">
                    <ArrowLeft size={17} />
                    Back to dashboard
                </Link>

                <header className="profile-page-heading">
                    <div>
                        <span className="profile-eyebrow">WELCOME TO BUDDY</span>
                        <h1>Create your student profile</h1>
                        <p>Complete your academic details to access your personalized workspace and career roadmaps.</p>
                    </div>
                </header>

                    <form className="profile-form-card" onSubmit={handleSubmit}>
                        <div className="profile-section-heading">
                            <div>
                                <h2><UserRound size={19} /> Academic information</h2>
                                <p>Select your current college, branch and semester.</p>
                            </div>
                        </div>

                        <div className="profile-field">
                            <label htmlFor="setup-college">College</label>
                            <select
                                id="setup-college"
                                value={form.collegeId}
                                onChange={handleCollegeChange}
                                required
                            >
                                <option value="">Select your college</option>
                                {colleges.map(college => (
                                    <option key={college.id} value={college.id}>
                                        {college.name} — {college.city}, {college.state}
                                    </option>
                                ))}
                            </select>
                        </div>

                        <div className="profile-field">
                            <label htmlFor="setup-branch">Branch</label>
                            <select
                                id="setup-branch"
                                value={form.branchId}
                                onChange={handleBranchChange}
                                disabled={!form.collegeId}
                                required
                            >
                                <option value="">Select your branch</option>
                                {branches.map(branch => (
                                    <option key={branch.id} value={branch.id}>
                                        {branch.name} ({branch.code})
                                    </option>
                                ))}
                            </select>
                        </div>

                        <div className="profile-field">
                            <label htmlFor="setup-semester">Semester</label>
                            <select
                                id="setup-semester"
                                name="semesterId"
                                value={form.semesterId}
                                onChange={handleChange}
                                disabled={!form.branchId}
                                required
                            >
                                <option value="">Select your semester</option>
                                {semesters.map(semester => (
                                    <option key={semester.id} value={semester.id}>
                                        Semester {semester.semesterNumber}
                                    </option>
                                ))}
                            </select>
                        </div>

                        <div className="profile-section-heading profile-links-heading">
                            <div>
                                <h2>Career and academic details</h2>
                                <p>These details help Buddy personalize your learning journey.</p>
                            </div>
                        </div>

                        <div className="profile-field">
                            <label htmlFor="setup-career">Career path</label>
                            <select
                                id="setup-career"
                                name="careerPathId"
                                value={form.careerPathId}
                                onChange={handleChange}
                                required
                            >
                                <option value="">Select your career path</option>
                                {careerPaths.map(path => (
                                    <option key={path.id} value={path.id}>
                                        {path.name}
                                    </option>
                                ))}
                            </select>
                        </div>

                        <div className="profile-field">
                            <label htmlFor="setup-roll">Roll number</label>
                            <input
                                id="setup-roll"
                                name="rollNumber"
                                value={form.rollNumber}
                                onChange={handleChange}
                                maxLength={50}
                                placeholder="Enter your college roll number"
                                required
                            />
                        </div>

                        <div className="profile-readonly-grid">
                            <div className="profile-field">
                                <label htmlFor="setup-cgpa">CGPA (optional)</label>
                                <input
                                    id="setup-cgpa"
                                    name="cgpa"
                                    type="number"
                                    min="0"
                                    max="10"
                                    step="0.01"
                                    value={form.cgpa}
                                    onChange={handleChange}
                                    placeholder="e.g. 8.5"
                                />
                            </div>

                            <div className="profile-field">
                                <label htmlFor="setup-graduation">Graduation year</label>
                                <input
                                    id="setup-graduation"
                                    name="graduationYear"
                                    type="number"
                                    min="2000"
                                    max="2100"
                                    value={form.graduationYear}
                                    onChange={handleChange}
                                    placeholder="e.g. 2027"
                                    required
                                />
                            </div>
                        </div>

                        {error && <p className="profile-error" role="alert">{error}</p>}

                        <div className="profile-form-footer">
                            <span>You can update your profile details later.</span>
                            <button className="profile-save-button" type="submit" disabled={saving}>
                                {saving
                                    ? <LoaderCircle className="profile-spinner" size={17} />
                                    : <Save size={17} />}
                                {saving ? 'Creating profile...' : 'Create profile'}
                            </button>
                        </div>
                    </form>
            </div>
        </main>
    )
}
