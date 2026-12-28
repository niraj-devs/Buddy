import { useEffect, useState } from 'react'
import {
    getOpportunityById,
    getOpportunityEligibility,
    getOpportunitySkillMatch,
} from '../services/opportunityService'

function OpportunityDetails({ opportunityId, onClose }) {
    const [opportunity, setOpportunity] = useState(null)
    const [eligibility, setEligibility] = useState(null)
    const [skillMatch, setSkillMatch] = useState(null)
    const [eligibilityError, setEligibilityError] = useState('')
    const [skillMatchError, setSkillMatchError] = useState('')
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')

    useEffect(() => {
        const previousOverflow = document.body.style.overflow
        document.body.style.overflow = 'hidden'

        const handleKeyDown = (event) => {
            if (event.key === 'Escape') onClose()
        }

        window.addEventListener('keydown', handleKeyDown)

        return () => {
            document.body.style.overflow = previousOverflow
            window.removeEventListener('keydown', handleKeyDown)
        }
    }, [onClose])

    useEffect(() => {
        const controller = new AbortController()

        async function loadDetails() {
            setLoading(true)
            setError('')
            setOpportunity(null)
            setEligibility(null)
            setSkillMatch(null)
            setEligibilityError('')
            setSkillMatchError('')

            try {
                const results = await Promise.allSettled([
                    getOpportunityById(opportunityId, controller.signal),
                    getOpportunityEligibility(opportunityId, controller.signal),
                    getOpportunitySkillMatch(opportunityId, controller.signal),
                ])

                if (controller.signal.aborted) return

                const [detailsResult, eligibilityResult, skillResult] = results

                if (detailsResult.status === 'rejected') {
                    throw detailsResult.reason
                }

                setOpportunity(detailsResult.value)

                if (eligibilityResult.status === 'fulfilled') {
                    setEligibility(eligibilityResult.value)
                } else {
                    setEligibilityError(
                        'Eligibility checks are unavailable. A student profile may be required.'
                    )
                }

                if (skillResult.status === 'fulfilled') {
                    setSkillMatch(skillResult.value)
                } else {
                    setSkillMatchError(
                        'Skill matching is unavailable. Complete your student profile and skills to use this feature.'
                    )
                }
            } catch (err) {
                if (!controller.signal.aborted) {
                    setError(err.message || 'Unable to load opportunity details.')
                }
            } finally {
                if (!controller.signal.aborted) setLoading(false)
            }
        }

        loadDetails()
        return () => controller.abort()
    }, [opportunityId])

    const deadline = opportunity?.deadline
        ? new Date(opportunity.deadline).toLocaleString()
        : 'Not specified'

    return (
        <div
            className="opportunity-modal-overlay"
            onMouseDown={(event) => {
                if (event.target === event.currentTarget) onClose()
            }}
        >
            <div
                className="opportunity-modal-panel"
                role="dialog"
                aria-modal="true"
                aria-label="Opportunity details"
                aria-busy={loading}
                tabIndex="-1"
            >
                <button
                    className="opportunity-close"
                    type="button"
                    onClick={onClose}
                    aria-label="Close opportunity details"
                >
                    Close
                </button>

                {loading ? (
                    <p className="opportunity-loading">Loading opportunity details...</p>
                ) : error ? (
                    <p className="opportunity-error">{error}</p>
                ) : opportunity ? (
                    <section className="opportunity-details">
                        <span className="opportunity-type">{opportunity.opportunityType}</span>
                        <h2>{opportunity.title}</h2>
                        <p className="opportunity-organization">{opportunity.organization}</p>

                        <div className="opportunity-detail-meta">
                            <p><strong>Work mode:</strong> {opportunity.workMode || 'Not specified'}</p>
                            <p><strong>Location:</strong> {opportunity.location || 'Not specified'}</p>
                            <p><strong>Application deadline:</strong> {deadline}</p>
                            {opportunity.minCgpa != null && (
                                <p><strong>Minimum CGPA:</strong> {opportunity.minCgpa}</p>
                            )}
                            {opportunity.targetGradYear != null && (
                                <p><strong>Target graduation year:</strong> {opportunity.targetGradYear}</p>
                            )}
                        </div>

                        <h3>Description</h3>
                        <p className="opportunity-description">
                            {opportunity.description || 'No description provided.'}
                        </p>

                        <div className="opportunity-eligibility">
                            <h3>Eligibility</h3>
                            {eligibilityError ? (
                                <p className="opportunity-notice">{eligibilityError}</p>
                            ) : (
                                <>
                                    <strong className={eligibility?.eligible ? 'eligible' : 'not-eligible'}>
                                        {eligibility?.eligible
                                            ? 'Please visit the official opportunity website to verify the eligibility requirements before applying.'
                                            : 'Eligibility requirements not met'}
                                    </strong>
                                    {eligibility?.reasons?.length > 0 && (
                                        <ul>
                                            {eligibility.reasons.map((reason, index) => (
                                                <li key={index}>{reason}</li>
                                            ))}
                                        </ul>
                                    )}
                                </>
                            )}
                        </div>

                        <div className="opportunity-skill-details">
                            <h3>Skill match</h3>
                            {skillMatchError ? (
                                <p className="opportunity-notice">{skillMatchError}</p>
                            ) : (
                                <>
                                    <strong>{Number(skillMatch?.matchPercentage || 0).toFixed(0)}%</strong>
                                    <p>
                                        {skillMatch?.matchedSkillCount || 0} of {skillMatch?.totalRequiredSkills || 0} required skills matched
                                    </p>

                                    {skillMatch?.totalRequiredSkills === 0 && (
                                        <p>No required skills have been configured for this opportunity.</p>
                                    )}

                                    {skillMatch?.matchedSkills?.length > 0 && (
                                        <>
                                            <h4>Matched skills</h4>
                                            <ul>
                                                {skillMatch.matchedSkills.map(skill => (
                                                    <li key={skill}>{skill}</li>
                                                ))}
                                            </ul>
                                        </>
                                    )}

                                    {skillMatch?.missingSkills?.length > 0 && (
                                        <>
                                            <h4>Skills to develop</h4>
                                            <ul>
                                                {skillMatch.missingSkills.map(skill => (
                                                    <li key={skill}>{skill}</li>
                                                ))}
                                            </ul>
                                        </>
                                    )}
                                </>
                            )}
                        </div>

                        {opportunity.source === 'HIMALAYAS'
                            && typeof opportunity.sourceId === 'string'
                            && /^https:\/\/(www\.)?himalayas\.app\//i.test(opportunity.sourceId) && (
                                <p className="opportunity-source">
                                    Source: <a
                                        href={opportunity.sourceId}
                                        target="_blank"
                                        rel="noopener noreferrer"
                                    >
                                        View this job on Himalayas
                                    </a>
                                </p>
                            )}

                        {opportunity.applicationUrl && (
                            <a
                                className="opportunity-apply"
                                href={opportunity.applicationUrl}
                                target="_blank"
                                rel="noopener noreferrer"
                            >
                                Visit application page
                            </a>
                        )}
                    </section>
                ) : (
                    <p className="opportunity-error">Opportunity details are unavailable.</p>
                )}
            </div>
        </div>
    )
}

export default OpportunityDetails
