import './Opportunities.css'

function OpportunityCard({ opportunity, recommendation, onSelect, selected }) {
    const match = recommendation?.skillMatchPercentage

    return (
        <article className={`opportunity-card ${selected ? 'selected' : ''}`}>
            <div className="opportunity-card-top">
                <span className="opportunity-type">
                    {opportunity.opportunityType}
                </span>
                {recommendation?.recommendationStatus && (
                    <span className="opportunity-status">
                        {recommendation.recommendationStatus.replaceAll('_', ' ')}
                    </span>
                )}
            </div>

            <h3>{opportunity.title}</h3>
            <p className="opportunity-organization">{opportunity.organization}</p>

            <div className="opportunity-meta">
                {opportunity.workMode && <span>{opportunity.workMode}</span>}
                {opportunity.location && <span>{opportunity.location}</span>}
            </div>

            {recommendation && (
                <div className="opportunity-match">
                    <div className="opportunity-match-label">
                        <span>Skill match</span>
                        <strong>{Number(match || 0).toFixed(0)}%</strong>
                    </div>
                    <div className="opportunity-progress">
                        <span style={{ width: `${Math.min(100, Math.max(0, Number(match || 0)))}%` }} />
                    </div>
                    <small>
                        {recommendation.matchedSkillCount} of {recommendation.totalRequiredSkills} required skills matched
                    </small>
                </div>
            )}

            <button type="button" onClick={() => onSelect(opportunity.id)}>
                View details
            </button>
        </article>
    )
}

export default OpportunityCard
