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

const INITIAL_FILTERS = {
    location: '',
    workMode: '',
    deadlineFrom: '',
    deadlineTo: '',
    skillId: '',
}

function Opportunities() {
    const [opportunities, setOpportunities] = useState([])
    const [currentPage, setCurrentPage] = useState(0)
    const [totalPages, setTotalPages] = useState(0)
    const [totalElements, setTotalElements] = useState(0)
    const [recommendations, setRecommendations] = useState([])
    const [alternatives, setAlternatives] = useState([])
    const [filter, setFilter] = useState('ALL')
    const [draftFilters, setDraftFilters] = useState(INITIAL_FILTERS)
    const [appliedFilters, setAppliedFilters] = useState(INITIAL_FILTERS)
    const [selectedId, setSelectedId] = useState(null)
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [recommendationError, setRecommendationError] = useState('')

    const hasAdvancedFilters = Object.values(appliedFilters).some(Boolean)

    useEffect(() => {
        const controller = new AbortController()

        async function loadOpportunities() {
            setLoading(true)
            setError('')

            const filters = {
                type: filter,
                ...appliedFilters,
            }

            try {
                const result = await getOpportunities(
                    filters,
                    controller.signal,
                    currentPage,
                    24
                )

                if (controller.signal.aborted) return

                setOpportunities(Array.isArray(result?.content) ? result.content : [])
                setTotalPages(result?.totalPages || 0)
                setTotalElements(result?.totalElements || 0)

                // Recommendations are temporarily paused until their
                // unbounded database processing is optimized.
                setRecommendations([])
                setAlternatives([])
                setRecommendationError(
                    filter === 'ALL' && !hasAdvancedFilters
                        ? 'Personalized recommendations are temporarily unavailable while we optimize loading.'
                        : ''
                )
            } catch (err) {
                if (!controller.signal.aborted) {
                    setError(err.message || 'Unable to load opportunities.')
                    setOpportunities([])
                    setTotalPages(0)
                    setTotalElements(0)
                }
            } finally {
                if (!controller.signal.aborted) setLoading(false)
            }
        }

        loadOpportunities()
        return () => controller.abort()
    }, [filter, appliedFilters, hasAdvancedFilters, currentPage])

    const recommendationMap = useMemo(() => {
        const map = new Map()
        ;[...recommendations, ...alternatives].forEach(item => {
            if (item.opportunity?.id) map.set(item.opportunity.id, item)
        })
        return map
    }, [recommendations, alternatives])

    const updateDraftFilter = (key, value) => {
        setDraftFilters(previous => ({
            ...previous,
            [key]: value,
        }))
    }

    const applyFilters = event => {
        event.preventDefault()

        if (
            draftFilters.deadlineFrom &&
            draftFilters.deadlineTo &&
            draftFilters.deadlineFrom > draftFilters.deadlineTo
        ) {
            setError('The start deadline must be earlier than the end deadline.')
            return
        }

        setSelectedId(null)
        setCurrentPage(0)
        setAppliedFilters({ ...draftFilters })
    }

    const clearFilters = () => {
        setCurrentPage(0)
        setDraftFilters({ ...INITIAL_FILTERS })
        setAppliedFilters({ ...INITIAL_FILTERS })
        setSelectedId(null)
        setError('')
    }

    return (
        <main className="opportunities-page">
            <header className="opportunities-header">
                <div>
                    <p className="opportunities-eyebrow">CAREER GROWTH</p>
                    <h1>Opportunities</h1>
                    <p>Discover internships, jobs, hackathons and more.</p>
                </div>
            </header>

            {filter === 'ALL' && !hasAdvancedFilters && (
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
                        <p>Browse and filter currently active opportunities.</p>
                    </div>
                </div>

                <div className="opportunity-filters" aria-label="Filter by opportunity type">
                    {TYPES.map(type => (
                        <button
                            key={type}
                            type="button"
                            className={filter === type ? 'active' : ''}
                            onClick={() => {
                                setSelectedId(null)
                                setCurrentPage(0)
                                setFilter(type)
                            }}
                        >
                            {type === 'ALL' ? 'All' : type.replaceAll('_', ' ')}
                        </button>
                    ))}
                </div>

                <form className="opportunity-search-filters" onSubmit={applyFilters}>
                    <div className="opportunity-filter-field">
                        <label htmlFor="opportunity-location">Location</label>
                        <input
                            id="opportunity-location"
                            type="text"
                            placeholder="e.g. India"
                            value={draftFilters.location}
                            onChange={event => updateDraftFilter('location', event.target.value)}
                        />
                    </div>

                    <div className="opportunity-filter-field">
                        <label htmlFor="opportunity-work-mode">Work mode</label>
                        <select
                            id="opportunity-work-mode"
                            value={draftFilters.workMode}
                            onChange={event => updateDraftFilter('workMode', event.target.value)}
                        >
                            <option value="">All work modes</option>
                            <option value="REMOTE">Remote</option>
                            <option value="HYBRID">Hybrid</option>
                            <option value="ONSITE">Onsite</option>
                        </select>
                    </div>

                    <div className="opportunity-filter-field">
                        <label htmlFor="opportunity-deadline-from">Deadline from</label>
                        <input
                            id="opportunity-deadline-from"
                            type="datetime-local"
                            value={draftFilters.deadlineFrom}
                            onChange={event => updateDraftFilter('deadlineFrom', event.target.value)}
                        />
                    </div>

                    <div className="opportunity-filter-field">
                        <label htmlFor="opportunity-deadline-to">Deadline to</label>
                        <input
                            id="opportunity-deadline-to"
                            type="datetime-local"
                            value={draftFilters.deadlineTo}
                            onChange={event => updateDraftFilter('deadlineTo', event.target.value)}
                        />
                    </div>

                    <div className="opportunity-filter-field">
                        <label htmlFor="opportunity-skill-id">Required skill ID</label>
                        <input
                            id="opportunity-skill-id"
                            type="number"
                            min="1"
                            step="1"
                            placeholder="e.g. 5"
                            value={draftFilters.skillId}
                            onChange={event => updateDraftFilter('skillId', event.target.value)}
                        />
                    </div>

                    <div className="opportunity-filter-actions">
                        <button type="submit" className="opportunity-apply-filters">
                            Apply filters
                        </button>
                        <button
                            type="button"
                            className="opportunity-clear-filters"
                            onClick={clearFilters}
                        >
                            Clear filters
                        </button>
                    </div>
                </form>

                {loading && <p className="opportunity-notice">Loading opportunities...</p>}
                {error && <p className="opportunity-error">{error}</p>}

                {!loading && !error && opportunities.length === 0 && (
                    <p className="opportunity-notice">
                        No active opportunities match these filters.
                    </p>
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

                {!loading && !error && totalPages > 1 && (
                    <div className="opportunity-pagination">
                        <button
                            type="button"
                            disabled={currentPage === 0}
                            onClick={() => setCurrentPage(page => Math.max(0, page - 1))}
                        >
                            Previous
                        </button>

                        <span>
                            Page {currentPage + 1} of {totalPages}
                            {' · '}
                            {totalElements.toLocaleString()} opportunities
                        </span>

                        <button
                            type="button"
                            disabled={currentPage >= totalPages - 1}
                            onClick={() => setCurrentPage(page => Math.min(totalPages - 1, page + 1))}
                        >
                            Next
                        </button>
                    </div>
                )}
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
