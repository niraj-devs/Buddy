import { useCallback, useEffect, useState } from 'react'
import { getAdminEvidence, reviewAdminEvidence } from '../services/adminDevelopmentService'
import './AdminDevelopmentManagement.css'

const filters = ['PENDING', 'VERIFIED', 'REJECTED']

export default function AdminEvidenceReview() {
    const [status, setStatus] = useState('PENDING')
    const [items, setItems] = useState([])
    const [notes, setNotes] = useState({})
    const [loading, setLoading] = useState(true)
    const [reviewingId, setReviewingId] = useState(null)
    const [error, setError] = useState('')
    const [success, setSuccess] = useState('')

    const loadEvidence = useCallback(async () => {
        setLoading(true)
        setError('')
        try {
            const data = await getAdminEvidence(status)
            setItems(Array.isArray(data) ? data : [])
        } catch (err) {
            setError(err.message)
        } finally {
            setLoading(false)
        }
    }, [status])

    useEffect(() => {
        loadEvidence()
    }, [loadEvidence])

    const handleReview = async (item, decision) => {
        setReviewingId(item.id)
        setError('')
        setSuccess('')
        try {
            await reviewAdminEvidence(item.id, decision, notes[item.id] || '')
            setSuccess(decision === 'VERIFIED'
                ? 'Evidence verified successfully.'
                : 'Evidence rejected.')
            await loadEvidence()
        } catch (err) {
            setError(err.message)
        } finally {
            setReviewingId(null)
        }
    }

    return (
        <main className="admin-dev-page">
            <header className="admin-dev-header">
                <div>
                    <p className="admin-dev-eyebrow">BUDDY · CAREER MANAGEMENT</p>
                    <h1>Evidence Reviews</h1>
                    <p>Review and verify student skill evidence submissions.</p>
                </div>
                <div className="admin-dev-stat">
                    <strong>{items.length}</strong>
                    <span>{status.toLowerCase()} submissions</span>
                </div>
            </header>

            {error && <div className="admin-dev-alert error">{error}</div>}
            {success && <div className="admin-dev-alert success">{success}</div>}

            <section className="admin-dev-panel">
                <div className="admin-dev-panel-heading list-heading">
                    <div>
                        <h2>Submission queue</h2>
                        <p>Inspect the evidence and record your decision.</p>
                    </div>
                    <div className="evidence-filter">
                        {filters.map(filter => (
                            <button
                                key={filter}
                                type="button"
                                className={status === filter ? 'active' : ''}
                                onClick={() => setStatus(filter)}
                            >
                                {filter}
                            </button>
                        ))}
                    </div>
                </div>

                {loading ? (
                    <p className="admin-dev-empty">Loading submissions...</p>
                ) : items.length === 0 ? (
                    <p className="admin-dev-empty">
                        No {status.toLowerCase()} evidence submissions found.
                    </p>
                ) : (
                    <div className="evidence-review-list">
                        {items.map(item => (
                            <article className="evidence-review-card" key={item.id}>
                                <div className="evidence-review-top">
                                    <div>
                                        <span className="admin-dev-tag">{item.evidenceType}</span>
                                        <h3>{item.title}</h3>
                                        <p>{item.skillName}</p>
                                    </div>
                                    <span className={`admin-dev-tag ${
                                        item.verificationStatus === 'VERIFIED'
                                            ? 'active'
                                            : item.verificationStatus === 'REJECTED'
                                                ? 'inactive' : ''
                                    }`}>
                                        {item.verificationStatus}
                                    </span>
                                </div>

                                <div className="evidence-review-student">
                                    <strong>{item.studentName || 'Student'}</strong>
                                    <span>{item.studentEmail}</span>
                                    {item.rollNumber && <span>Roll: {item.rollNumber}</span>}
                                </div>

                                {item.description && (
                                    <p className="evidence-review-description">{item.description}</p>
                                )}

                                {item.referenceUrl && (
                                    <a
                                        href={item.referenceUrl}
                                        target="_blank"
                                        rel="noopener noreferrer"
                                        className="evidence-review-link"
                                    >
                                        Open evidence reference ↗
                                    </a>
                                )}

                                <div className="evidence-review-meta">
                                    <span>Submitted: {item.createdAt ? new Date(item.createdAt).toLocaleString() : '—'}</span>
                                    {item.evidenceDate && <span>Evidence date: {item.evidenceDate}</span>}
                                </div>

                                {item.verificationStatus === 'PENDING' ? (
                                    <div className="evidence-review-actions">
                                        <label>
                                            Review note
                                            <textarea
                                                rows="2"
                                                value={notes[item.id] || ''}
                                                onChange={event => setNotes(current => ({
                                                    ...current,
                                                    [item.id]: event.target.value,
                                                }))}
                                                placeholder="Optional feedback for the student..."
                                            />
                                        </label>
                                        <div className="admin-dev-actions">
                                            <button
                                                type="button"
                                                className="admin-dev-primary"
                                                disabled={reviewingId === item.id}
                                                onClick={() => handleReview(item, 'VERIFIED')}
                                            >
                                                {reviewingId === item.id ? 'Saving...' : 'Verify evidence'}
                                            </button>
                                            <button
                                                type="button"
                                                className="evidence-reject-button"
                                                disabled={reviewingId === item.id}
                                                onClick={() => handleReview(item, 'REJECTED')}
                                            >
                                                Reject
                                            </button>
                                        </div>
                                    </div>
                                ) : (
                                    <div className="evidence-review-meta">
                                        <span>Reviewed: {item.reviewedAt ? new Date(item.reviewedAt).toLocaleString() : '—'}</span>
                                        {item.reviewNote && <span>Note: {item.reviewNote}</span>}
                                    </div>
                                )}
                            </article>
                        ))}
                    </div>
                )}
            </section>
        </main>
    )
}