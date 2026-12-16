import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import OpportunityForm from '../components/OpportunityForm';
import OpportunityCard from '../components/OpportunityCard';
import OpportunityDetailsModal from '../components/OpportunityDetailsModal';
import {
  BLANK_OPPORTUNITY,
  getApiErrorInfo
} from '../utils/opportunityHelpers';
import {
  AlertCircleIcon,
  ArrowRightIcon,
  BriefcaseIcon,
  CheckCircleIcon,
  PlusIcon
} from '../components/Icons';

function PostOpportunity() {
  const { logout } = useAuth();
  const navigate = useNavigate();

  const [formKey, setFormKey] = useState(0);
  const [defaultOrgName, setDefaultOrgName] = useState('');
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState({ text: '', error: false });
  const [myOpportunities, setMyOpportunities] = useState([]);
  const [loadingList, setLoadingList] = useState(true);
  const [selectedOpportunity, setSelectedOpportunity] = useState(null);

  const loadRecent = useCallback(() => {
    return Promise.all([api.get('/opportunities/my'), api.get('/organization/profile')])
      .then(([oppRes, orgRes]) => {
        setMyOpportunities(Array.isArray(oppRes.data) ? oppRes.data : []);
        if (orgRes.data?.organizationName) {
          setDefaultOrgName(orgRes.data.organizationName);
        }
      })
      .catch((error) => {
        const { isUnauthorized, message: errorMsg } = getApiErrorInfo(
          error,
          'Could not refresh your opportunities list.'
        );
        if (isUnauthorized) {
          setMessage({ text: errorMsg, error: true });
          logout();
          navigate('/auth', { replace: true });
        }
      })
      .finally(() => {
        setLoadingList(false);
      });
  }, [logout, navigate]);

  useEffect(() => {
    loadRecent();
  }, [loadRecent]);

  const handlePublish = async (payload) => {
    if (saving) return;
    setSaving(true);
    setMessage({ text: '', error: false });

    try {
      await api.post('/opportunities', payload);
      setMessage({
        text: 'Singing opportunity published successfully! It is now live on the UDAAN board.',
        error: false
      });
      setFormKey((prev) => prev + 1);
      await loadRecent();
    } catch (error) {
      const { isUnauthorized, message: errorMsg } = getApiErrorInfo(
        error,
        'Could not publish this opportunity. Please check all fields and try again.'
      );
      setMessage({ text: errorMsg, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth', { replace: true });
      }
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="page-content">
      <div className="page-header">
        <div>
          <p className="eyebrow">
            <PlusIcon size={13} />
            Share a Stage
          </p>
          <h1>Post a singing opportunity</h1>
          <p>
            Publish a singing competition, audition, playback opening, or vocal mentorship program
            for the UDAAN community.
          </p>
        </div>
        <Link className="btn btn-ghost" to="/organizer/opportunities">
          <BriefcaseIcon size={16} />
          <span>Manage opportunities</span>
        </Link>
      </div>

      {message.text && (
        <div
          className={message.error ? 'form-error' : 'form-success'}
          role="alert"
        >
          {message.error ? <AlertCircleIcon size={17} /> : <CheckCircleIcon size={17} />}
          <span>{message.text}</span>
        </div>
      )}

      <section className="panel" style={{ marginBottom: 32 }}>
        <h2>Opportunity details</h2>
        <p className="form-subtitle">
          Provide clear eligibility, location, deadline, and audition details so singers can apply
          with confidence.
        </p>
        <OpportunityForm
          key={`${formKey}-${defaultOrgName}`}
          initialValues={{ ...BLANK_OPPORTUNITY, organizationName: defaultOrgName }}
          saving={saving}
          onSubmit={handlePublish}
          onCancel={() => navigate('/organizer/opportunities')}
        />
      </section>

      <section>
        <div className="section-heading-row">
          <h2>Recently posted by you</h2>
          <Link className="text-btn" to="/organizer/opportunities">
            <span>Manage all in Manage Opportunities</span>
            <ArrowRightIcon size={14} />
          </Link>
        </div>

        {loadingList ? (
          <div className="empty-state">
            <span className="spinner" />
            <p>Loading your postings...</p>
          </div>
        ) : myOpportunities.length === 0 ? (
          <div className="empty-state">
            <BriefcaseIcon size={26} />
            <p>Your published singing opportunities will appear here once submitted.</p>
          </div>
        ) : (
          <div className="opportunity-list">
            {myOpportunities.slice(0, 3).map((item) => (
              <OpportunityCard
                key={item.id}
                opportunity={item}
                isOwned
                onViewDetails={setSelectedOpportunity}
              />
            ))}
          </div>
        )}
      </section>

      <OpportunityDetailsModal
        opportunity={selectedOpportunity}
        isOwned
        onClose={() => setSelectedOpportunity(null)}
      />
    </div>
  );
}

export default PostOpportunity;
