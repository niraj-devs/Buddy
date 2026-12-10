import { useEffect, useMemo, useState } from 'react'
import {
    getOpportunities,
    getOpportunityRecommendations,
} from '../services/opportunityService'
import OpportunityCard from './OpportunityCard'
import OpportunityDetails from './OpportunityDetails'
import './Opportunities.css'

const TYPES = [
    'ALL',
    'INTERNSHIP',
    'JOB',
    'HACKATHON',
    'SCHOLARSHIP',
    'COMPETITION',
    'OTHER',
]

function Opportunities() {
    const [opportunities, setOpportunities] = useState([])
    const [recommendations, setRecommendations] = useState([])
    const [alternatives, setAlternatives] = useState([])
    const [filter, setFilter] = useState('ALL')
    const [selectedId, setSelectedId] = useState(null)
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [recommendationError, setRecommendationError] = useState('')

    useEffect(() => {
        const controller = new AbortController()

        async function loadOpportunities() {
            setLoading(true)
            setError('')

            try {
                const [allResult, recommendationResult] = await Promise.allSettled([
                    getOpportunities(filter, controller.signal),
                    filter === 'ALL'
                        ? getOpportunityRecommendations(controller.signal)
                        : Promise.resolve(null),
                ])

                if (controller.signal.aborted) return

                if (allResult.status === 'fulfilled') {
                    setOpportunities(Array.isArray(allResult.value) ? allResult.value : [])
                } else {
                    throw allResult.reason
                }

                if (recommendationResult.status === 'fulfilled' && recommendationResult.value) {
                    setRecommendations(recommendationResult.value.recommendations || [])
                    setAlternatives(recommendationResult.value.alternatives || [])
                    setRecommendationError('')
                } else if (recommendationResult.status === 'rejected') {
                    setRecommendations([])
                    setAlternatives([])
                    setRecommendationError(
                        recommendationResult.reason?.message ||
                        'Personalized recommendations are currently unavailable.'
                    )
                } else {
                    setRecommendations([])
                    setAlternatives([])
                    setRecommendationError('')
                }
            } catch (err) {
                if (!controller.signal.aborted) {
                    setError(err.message || 'Unable to load opportunities.')
                }
            } finally {
                if (!controller.signal.aborted) setLoading(false)
            }
        }

        loadOpportunities()
        return () => controller.abort()
    }, [filter])

    const recommendationMap = useMemo(() => {
        const map = new Map()
        ;[...recommendations, ...alternatives].forEach(item => {
            if (item.opportunity?.id) map.set(item.opportunity.id, item)
        })
        return map
    }, [recommendations, alternatives])

    return (
        <main className="opportunities-page">
            <header className="opportunities-header">
                <div>
                    <p className="opportunities-eyebrow">CAREER GROWTH</p>
                    <h1>Opportunities</h1>
                    <p>Discover internships, jobs, hackathons and more.</p>
                </div>
            </header>

            {filter === 'ALL' && (
                <section className="opportunities-section">
                    <div className="opportunities-section-heading">
                        <div>
                            <h2>Recommended for you</h2>
                            <p>Based on your eligibility and completed skills.</p>
                        </div>
                    </div>

                    {recommendationError && (
                        <p className="opportunity-notice">{recommendationError}</p>
                    )}

                    {!recommendationError && recommendations.length === 0 && !loading && (
                        <p className="opportunity-notice">
                            No strong matches yet. Explore other opportunities and keep developing your skills.
                        </p>
                    )}

                    <div className="opportunities-grid">
                        {recommendations.map(item => (
                            <OpportunityCard
                                key={item.opportunity.id}
                                opportunity={item.opportunity}
                                recommendation={item}
                                selected={selectedId === item.opportunity.id}
                                onSelect={setSelectedId}
                            />
                        ))}
                    </div>
                </section>
            )}

            <section className="opportunities-section">
                <div className="opportunities-section-heading">
                    <div>
                        <h2>Explore opportunities</h2>
                        <p>Browse currently active opportunities.</p>
                    </div>
                </div>

                <div className="opportunity-filters" aria-label="Filter opportunities">
                    {TYPES.map(type => (
                        <button
                            key={type}
                            type="button"
                            className={filter === type ? 'active' : ''}
                            onClick={() => {
                                setSelectedId(null)
                                setFilter(type)
                            }}
                        >
                            {type === 'ALL' ? 'All' : type.replaceAll('_', ' ')}
                        </button>
                    ))}
                </div>

                {loading && <p className="opportunity-notice">Loading opportunities...</p>}
                {error && <p className="opportunity-error">{error}</p>}

                {!loading && !error && opportunities.length === 0 && (
                    <p className="opportunity-notice">No active opportunities found in this category.</p>
                )}

                <div className="opportunities-grid">
                    {opportunities.map(opportunity => (
                        <OpportunityCard
                            key={opportunity.id}
                            opportunity={opportunity}
                            recommendation={recommendationMap.get(opportunity.id)}
                            selected={selectedId === opportunity.id}
                            onSelect={setSelectedId}
                        />
                    ))}
                </div>
            </section>

            {selectedId && (
                <OpportunityDetails
                    opportunityId={selectedId}
                    onClose={() => setSelectedId(null)}
                />
            )}
        </main>
    )
}

export default Opportunities
