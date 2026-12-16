import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { getApiErrorInfo, isValidHttpUrl } from '../utils/opportunityHelpers';
import {
  AlertCircleIcon,
  BriefcaseIcon,
  CheckCircleIcon,
  ExternalLinkIcon,
  FileCheckIcon,
  MicIcon,
  MusicNoteIcon
} from '../components/Icons';

const REVIEW_STATUSES = ['PENDING', 'SHORTLISTED', 'ACCEPTED', 'REJECTED'];

function getInitials(name) {
  if (!name) return 'S';
  const parts = name.trim().split(/\s+/);
  return parts
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() || '')
    .join('');
}

function ApplicationsReceived() {
  const { logout } = useAuth();
  const navigate = useNavigate();

  const [applications, setApplications] = useState([]);
  const [opportunities, setOpportunities] = useState([]);
  const [selectedOpportunityId, setSelectedOpportunityId] = useState('');
  const [selectedStatus, setSelectedStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [updatingId, setUpdatingId] = useState(null);
  const [feedback, setFeedback] = useState({ text: '', error: false });

  const loadData = useCallback(() => {
    return Promise.all([
      api.get('/applications/received'),
      api.get('/opportunities/my')
    ])
      .then(([appsRes, oppsRes]) => {
        setApplications(Array.isArray(appsRes.data) ? appsRes.data : []);
        setOpportunities(Array.isArray(oppsRes.data) ? oppsRes.data : []);
      })
      .catch((error) => {
        const { isUnauthorized, message } = getApiErrorInfo(
          error,
          'Could not load received applications.'
        );
        setFeedback({ text: message, error: true });
        if (isUnauthorized) {
          logout();
          navigate('/auth/organizer', { replace: true });
        }
      })
      .finally(() => setLoading(false));
  }, [logout, navigate]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const filteredApplications = useMemo(() => {
    return applications.filter((app) => {
      const matchesOpp =
        !selectedOpportunityId || String(app.opportunityId) === selectedOpportunityId;
      const matchesStatus = !selectedStatus || app.status === selectedStatus;
      return matchesOpp && matchesStatus;
    });
  }, [applications, selectedOpportunityId, selectedStatus]);

  const handleStatusChange = async (applicationId, nextStatus) => {
    setUpdatingId(applicationId);
    setFeedback({ text: '', error: false });

    try {
      const { data } = await api.put(`/applications/${applicationId}/status`, {
        status: nextStatus
      });
      setApplications((prev) => prev.map((item) => (item.id === applicationId ? data : item)));
      setFeedback({ text: `Application marked as ${nextStatus}.`, error: false });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not update application status.'
      );
      setFeedback({ text: message, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth/organizer', { replace: true });
      }
    } finally {
      setUpdatingId(null);
    }
  };

  return (
    <div className="page-content">
      <div className="page-header">
        <div>
          <p className="eyebrow">
            <FileCheckIcon size={13} />
            Audition Submissions
          </p>
          <h1>Received Applications</h1>
          <p>Review singers who applied to your opportunities and manage shortlisting.</p>
        </div>
        <Link className="btn btn-primary" to="/organizer/opportunities">
          <BriefcaseIcon size={16} />
          <span>Manage Opportunities</span>
        </Link>
      </div>

      {feedback.text && (
        <div className={feedback.error ? 'form-error' : 'form-success'} role="alert">
          {feedback.error ? <AlertCircleIcon size={17} /> : <CheckCircleIcon size={17} />}
          <span>{feedback.text}</span>
        </div>
      )}

      <section className="panel filter-panel" aria-label="Filter received applications">
        <div className="talent-filter-grid">
          <div className="field filter-field">
            <label htmlFor="filter-opp">Opportunity</label>
            <select
              id="filter-opp"
              value={selectedOpportunityId}
              onChange={(e) => setSelectedOpportunityId(e.target.value)}
            >
              <option value="">All posted opportunities</option>
              {opportunities.map((opp) => (
                <option key={opp.id} value={String(opp.id)}>
                  {opp.title}
                </option>
              ))}
            </select>
          </div>

          <div className="field filter-field">
            <label htmlFor="filter-status">Status</label>
            <select
              id="filter-status"
              value={selectedStatus}
              onChange={(e) => setSelectedStatus(e.target.value)}
            >
              <option value="">All statuses</option>
              {[...REVIEW_STATUSES, 'WITHDRAWN'].map((status) => (
                <option key={status} value={status}>
                  {status}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="filter-footer">
          <span className="filter-count">
            {loading
              ? 'Loading applications...'
              : `Showing ${filteredApplications.length} of ${applications.length} applications`}
          </span>
          {(selectedOpportunityId || selectedStatus) && (
            <button
              type="button"
              className="text-btn"
              onClick={() => {
                setSelectedOpportunityId('');
                setSelectedStatus('');
              }}
            >
              Clear filters
            </button>
          )}
        </div>
      </section>

      {loading ? (
        <div className="empty-state">
          <span className="spinner" />
          <p>Loading received applications...</p>
        </div>
      ) : filteredApplications.length === 0 ? (
        <div className="empty-state">
          <FileCheckIcon size={28} />
          <p>
            {applications.length === 0
              ? 'No singer applications have been received for your opportunities yet.'
              : 'No applications match the selected filters.'}
          </p>
        </div>
      ) : (
        <div className="opportunity-list">
          {filteredApplications.map((app) => {
            const safeSampleUrl = isValidHttpUrl(app.sampleLink) ? app.sampleLink.trim() : null;
            const isWithdrawn = app.status === 'WITHDRAWN';

            return (
              <article key={app.id} className="opportunity-card">
                <div className="opportunity-card-header">
                  <div className="singer-card-head">
                    <span className="singer-avatar" aria-hidden="true">
                      {getInitials(app.singerName)}
                    </span>
                    <div>
                      <span className={`status-badge status-${app.status.toLowerCase()}`}>
                        {app.status}
                      </span>
                      <h2>{app.singerName}</h2>
                      <h4>
                        Applied to: {app.opportunityTitle} · {app.singerEmail}
                      </h4>
                    </div>
                  </div>
                  {app.singingGenre && (
                    <span className="pill">
                      <MusicNoteIcon size={12} />
                      {app.singingGenre}
                    </span>
                  )}
                </div>

                {app.singingStyle && (
                  <div className="opportunity-details">
                    <span className="opportunity-detail-item">
                      <MicIcon size={15} />
                      <span>
                        <strong>Singing Style:</strong> {app.singingStyle}
                      </span>
                    </span>
                  </div>
                )}

                {app.message && <p className="opportunity-description">{app.message}</p>}

                <div className="item-actions opportunity-actions">
                  {app.talentId && (
                    <Link className="btn btn-soft btn-sm" to={`/singers/${app.talentId}`}>
                      <span>View Portfolio</span>
                      <ExternalLinkIcon size={14} />
                    </Link>
                  )}

                  {safeSampleUrl && (
                    <a
                      className="btn btn-soft btn-sm"
                      href={safeSampleUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                    >
                      <span>Listen to sample</span>
                      <ExternalLinkIcon size={14} />
                    </a>
                  )}

                  {!isWithdrawn && (
                    <div className="status-controls">
                      {REVIEW_STATUSES.map((statusOption) => (
                        <button
                          key={statusOption}
                          type="button"
                          className={`btn btn-sm ${
                            app.status === statusOption ? 'btn-primary' : 'btn-ghost'
                          }`}
                          disabled={updatingId === app.id || app.status === statusOption}
                          onClick={() => handleStatusChange(app.id, statusOption)}
                        >
                          {statusOption}
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
}

export default ApplicationsReceived;
