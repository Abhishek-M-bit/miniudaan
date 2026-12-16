import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import OpportunityCard from '../components/OpportunityCard';
import OpportunityDetailsModal from '../components/OpportunityDetailsModal';
import ApplyModal from '../components/ApplyModal';
import { getApiErrorInfo } from '../utils/opportunityHelpers';
import {
  AlertCircleIcon,
  BriefcaseIcon,
  CheckCircleIcon,
  SearchIcon
} from '../components/Icons';

function Opportunities() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const [opportunities, setOpportunities] = useState([]);
  const [singingProfiles, setSingingProfiles] = useState([]);
  const [appliedOpportunityIds, setAppliedOpportunityIds] = useState(new Set());
  const [savedOpportunityIds, setSavedOpportunityIds] = useState(new Set());
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState('');
  const [actionMessage, setActionMessage] = useState({ text: '', error: false });

  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('');
  const [selectedLocation, setSelectedLocation] = useState('');
  const [selectedOpportunity, setSelectedOpportunity] = useState(null);
  const [applyTarget, setApplyTarget] = useState(null);
  const [submittingApplication, setSubmittingApplication] = useState(false);

  const isSinger = user?.role !== 'ORGANIZER';

  const loadOpportunities = useCallback(() => {
    const requests = [api.get('/opportunities')];
    if (isSinger) {
      requests.push(api.get('/talents/my'));
      requests.push(api.get('/applications/my'));
      requests.push(api.get('/saved-opportunities'));
    }

    return Promise.all(requests)
      .then((responses) => {
        setOpportunities(Array.isArray(responses[0].data) ? responses[0].data : []);
        if (isSinger) {
          setSingingProfiles(Array.isArray(responses[1]?.data) ? responses[1].data : []);
          const apps = Array.isArray(responses[2]?.data) ? responses[2].data : [];
          setAppliedOpportunityIds(
            new Set(apps.filter((app) => app.status !== 'WITHDRAWN').map((app) => app.opportunityId))
          );
          const saved = Array.isArray(responses[3]?.data) ? responses[3].data : [];
          setSavedOpportunityIds(new Set(saved.map((item) => item.opportunityId)));
        }
        setErrorMessage('');
      })
      .catch((error) => {
        const { isUnauthorized, message } = getApiErrorInfo(
          error,
          'Could not load singing opportunities right now.'
        );
        setErrorMessage(message);
        if (isUnauthorized) {
          logout();
          navigate('/auth', { replace: true });
        }
      })
      .finally(() => {
        setLoading(false);
      });
  }, [isSinger, logout, navigate]);

  useEffect(() => {
    loadOpportunities();
  }, [loadOpportunities]);

  const categories = useMemo(() => {
    const unique = new Set(
      opportunities
        .map((item) => item.category?.trim())
        .filter(Boolean)
    );
    return Array.from(unique).sort((a, b) => a.localeCompare(b));
  }, [opportunities]);

  const locations = useMemo(() => {
    const unique = new Set(
      opportunities
        .map((item) => item.location?.trim())
        .filter(Boolean)
    );
    return Array.from(unique).sort((a, b) => a.localeCompare(b));
  }, [opportunities]);

  const filteredOpportunities = useMemo(() => {
    const query = searchQuery.trim().toLowerCase();
    return opportunities.filter((item) => {
      const matchesSearch =
        !query ||
        item.title?.toLowerCase().includes(query) ||
        item.organizationName?.toLowerCase().includes(query);

      const matchesCategory =
        !selectedCategory ||
        item.category?.trim().toLowerCase() === selectedCategory.toLowerCase();

      const matchesLocation =
        !selectedLocation ||
        item.location?.trim().toLowerCase() === selectedLocation.toLowerCase();

      return matchesSearch && matchesCategory && matchesLocation;
    });
  }, [opportunities, searchQuery, selectedCategory, selectedLocation]);

  const hasActiveFilters = Boolean(
    searchQuery.trim() || selectedCategory || selectedLocation
  );

  const clearFilters = () => {
    setSearchQuery('');
    setSelectedCategory('');
    setSelectedLocation('');
  };

  const handleToggleSave = async (opportunity) => {
    setActionMessage({ text: '', error: false });
    const currentlySaved = savedOpportunityIds.has(opportunity.id);

    try {
      if (currentlySaved) {
        await api.delete(`/saved-opportunities/${opportunity.id}`);
        setSavedOpportunityIds((prev) => {
          const next = new Set(prev);
          next.delete(opportunity.id);
          return next;
        });
        setActionMessage({ text: 'Removed from Saved Opportunities.', error: false });
      } else {
        await api.post(`/saved-opportunities/${opportunity.id}`);
        setSavedOpportunityIds((prev) => new Set([...prev, opportunity.id]));
        setActionMessage({ text: 'Opportunity saved to your bookmarks.', error: false });
      }
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not update saved opportunities.'
      );
      setActionMessage({ text: message, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth', { replace: true });
      }
    }
  };

  const handleApplySubmit = async (payload) => {
    setSubmittingApplication(true);
    setActionMessage({ text: '', error: false });

    try {
      await api.post('/applications', payload);
      setAppliedOpportunityIds((prev) => new Set([...prev, payload.opportunityId]));
      setApplyTarget(null);
      setActionMessage({ text: 'Application submitted successfully!', error: false });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not submit your application.'
      );
      if (isUnauthorized) {
        setActionMessage({ text: message, error: true });
        logout();
        navigate('/auth', { replace: true });
        return;
      }
      throw new Error(message, { cause: error });
    } finally {
      setSubmittingApplication(false);
    }
  };

  return (
    <div className="page-content">
      <div className="page-header">
        <div>
          <p className="eyebrow">
            <BriefcaseIcon size={13} />
            Singing Opportunities Board
          </p>
          <h1>Explore singing opportunities</h1>
          <p>
            Discover singing competitions, auditions, playback openings, fellowships and stage
            programs built for your voice.
          </p>
        </div>
      </div>

      {errorMessage && (
        <div className="form-error" role="alert">
          <AlertCircleIcon size={17} />
          <span>{errorMessage}</span>
        </div>
      )}

      {actionMessage.text && (
        <div className={actionMessage.error ? 'form-error' : 'form-success'} role="alert">
          {actionMessage.error ? <AlertCircleIcon size={17} /> : <CheckCircleIcon size={17} />}
          <span>{actionMessage.text}</span>
        </div>
      )}

      <section className="panel filter-panel" aria-label="Search and filter singing opportunities">
        <div className="filter-grid">
          <div className="field filter-field">
            <label htmlFor="opp-search">Search by title or organization</label>
            <div className="input-with-icon">
              <SearchIcon size={16} />
              <input
                id="opp-search"
                type="search"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="e.g. National Classical Singing Contest or Music Academy"
              />
            </div>
          </div>

          <div className="field filter-field">
            <label htmlFor="opp-filter-category">Category</label>
            <select
              id="opp-filter-category"
              value={selectedCategory}
              onChange={(e) => setSelectedCategory(e.target.value)}
            >
              <option value="">All categories</option>
              {categories.map((cat) => (
                <option key={cat} value={cat}>
                  {cat}
                </option>
              ))}
            </select>
          </div>

          <div className="field filter-field">
            <label htmlFor="opp-filter-location">Location</label>
            <select
              id="opp-filter-location"
              value={selectedLocation}
              onChange={(e) => setSelectedLocation(e.target.value)}
            >
              <option value="">All locations</option>
              {locations.map((loc) => (
                <option key={loc} value={loc}>
                  {loc}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="filter-footer">
          <span className="filter-count">
            {loading
              ? 'Loading opportunities...'
              : `Showing ${filteredOpportunities.length} of ${opportunities.length} opportunities`}
          </span>
          {hasActiveFilters && (
            <button type="button" className="text-btn" onClick={clearFilters}>
              Clear filters
            </button>
          )}
        </div>
      </section>

      {loading ? (
        <div className="empty-state">
          <span className="spinner" />
          <p>Loading singing opportunities...</p>
        </div>
      ) : opportunities.length === 0 ? (
        <div className="empty-state">
          <BriefcaseIcon size={28} />
          <p>There are no singing opportunities posted yet.</p>
        </div>
      ) : filteredOpportunities.length === 0 ? (
        <div className="empty-state">
          <SearchIcon size={26} />
          <p>No opportunities match your search or filters.</p>
          <button
            type="button"
            className="btn btn-ghost"
            onClick={clearFilters}
            style={{ marginTop: 8 }}
          >
            Reset filters
          </button>
        </div>
      ) : (
        <div className="opportunity-list">
          {filteredOpportunities.map((item) => (
            <OpportunityCard
              key={item.id}
              opportunity={item}
              isApplied={appliedOpportunityIds.has(item.id)}
              isSaved={savedOpportunityIds.has(item.id)}
              onApply={isSinger ? setApplyTarget : undefined}
              onToggleSave={isSinger ? handleToggleSave : undefined}
              onViewDetails={setSelectedOpportunity}
            />
          ))}
        </div>
      )}

      <OpportunityDetailsModal
        opportunity={selectedOpportunity}
        onClose={() => setSelectedOpportunity(null)}
      />

      <ApplyModal
        key={applyTarget?.id || 'none'}
        opportunity={applyTarget}
        singingProfiles={singingProfiles}
        submitting={submittingApplication}
        onSubmit={handleApplySubmit}
        onClose={() => setApplyTarget(null)}
      />
    </div>
  );
}

export default Opportunities;
