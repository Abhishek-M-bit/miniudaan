import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import OpportunityCard from '../components/OpportunityCard';
import OpportunityDetailsModal from '../components/OpportunityDetailsModal';
import ApplyModal from '../components/ApplyModal';
import { getApiErrorInfo } from '../utils/opportunityHelpers';
import {
  AlertCircleIcon,
  BookmarkIcon,
  BriefcaseIcon,
  CheckCircleIcon
} from '../components/Icons';

function SavedOpportunities() {
  const { logout } = useAuth();
  const navigate = useNavigate();

  const [savedItems, setSavedItems] = useState([]);
  const [singingProfiles, setSingingProfiles] = useState([]);
  const [appliedOpportunityIds, setAppliedOpportunityIds] = useState(new Set());
  const [loading, setLoading] = useState(true);
  const [selectedOpportunity, setSelectedOpportunity] = useState(null);
  const [applyTarget, setApplyTarget] = useState(null);
  const [submittingApplication, setSubmittingApplication] = useState(false);
  const [feedback, setFeedback] = useState({ text: '', error: false });

  const loadData = useCallback(() => {
    return Promise.all([
      api.get('/saved-opportunities'),
      api.get('/talents/my'),
      api.get('/applications/my')
    ])
      .then(([savedRes, talentsRes, appsRes]) => {
        setSavedItems(Array.isArray(savedRes.data) ? savedRes.data : []);
        setSingingProfiles(Array.isArray(talentsRes.data) ? talentsRes.data : []);
        const activeIds = new Set(
          (Array.isArray(appsRes.data) ? appsRes.data : [])
            .filter((app) => app.status !== 'WITHDRAWN')
            .map((app) => app.opportunityId)
        );
        setAppliedOpportunityIds(activeIds);
      })
      .catch((error) => {
        const { isUnauthorized, message } = getApiErrorInfo(
          error,
          'Could not load saved opportunities.'
        );
        setFeedback({ text: message, error: true });
        if (isUnauthorized) {
          logout();
          navigate('/auth/singer', { replace: true });
        }
      })
      .finally(() => setLoading(false));
  }, [logout, navigate]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const toOpportunityCardModel = (item) => ({
    id: item.opportunityId,
    title: item.title,
    description: item.description,
    category: item.category,
    eligibility: item.eligibility,
    location: item.location,
    deadline: item.deadline,
    applicationLink: item.applicationLink,
    organizationName: item.organizationName
  });

  const handleUnsave = async (opportunityId) => {
    setFeedback({ text: '', error: false });
    try {
      await api.delete(`/saved-opportunities/${opportunityId}`);
      setSavedItems((prev) => prev.filter((item) => item.opportunityId !== opportunityId));
      setFeedback({ text: 'Removed from saved opportunities.', error: false });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not remove saved opportunity.'
      );
      setFeedback({ text: message, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth/singer', { replace: true });
      }
    }
  };

  const handleApplySubmit = async (payload) => {
    setSubmittingApplication(true);
    setFeedback({ text: '', error: false });
    try {
      await api.post('/applications', payload);
      setAppliedOpportunityIds((prev) => new Set([...prev, payload.opportunityId]));
      setApplyTarget(null);
      setFeedback({ text: 'Application submitted successfully!', error: false });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not submit your application.'
      );
      if (isUnauthorized) {
        setFeedback({ text: message, error: true });
        logout();
        navigate('/auth/singer', { replace: true });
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
            <BookmarkIcon size={13} />
            Bookmarks
          </p>
          <h1>Saved Opportunities</h1>
          <p>Keep track of singing auditions and competitions you want to apply for.</p>
        </div>
        <Link className="btn btn-primary" to="/singer/opportunities">
          <BriefcaseIcon size={16} />
          <span>Explore Opportunities</span>
        </Link>
      </div>

      {feedback.text && (
        <div className={feedback.error ? 'form-error' : 'form-success'} role="alert">
          {feedback.error ? <AlertCircleIcon size={17} /> : <CheckCircleIcon size={17} />}
          <span>{feedback.text}</span>
        </div>
      )}

      {loading ? (
        <div className="empty-state">
          <span className="spinner" />
          <p>Loading saved opportunities...</p>
        </div>
      ) : savedItems.length === 0 ? (
        <div className="empty-state">
          <BookmarkIcon size={28} />
          <p>You have not saved any singing opportunities yet.</p>
          <Link className="btn btn-primary" to="/singer/opportunities" style={{ marginTop: 8 }}>
            Browse opportunities to save
          </Link>
        </div>
      ) : (
        <div className="opportunity-list">
          {savedItems.map((saved) => {
            const opp = toOpportunityCardModel(saved);
            return (
              <OpportunityCard
                key={saved.savedId}
                opportunity={opp}
                isSaved
                isApplied={appliedOpportunityIds.has(opp.id)}
                onViewDetails={setSelectedOpportunity}
                onApply={setApplyTarget}
                onToggleSave={() => handleUnsave(opp.id)}
              />
            );
          })}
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

export default SavedOpportunities;
