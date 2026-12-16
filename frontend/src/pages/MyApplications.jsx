import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { formatDeadline, getApiErrorInfo, isValidHttpUrl } from '../utils/opportunityHelpers';
import {
  AlertCircleIcon,
  BriefcaseIcon,
  CalendarIcon,
  CheckCircleIcon,
  ExternalLinkIcon,
  FileCheckIcon,
  MapPinIcon,
  MicIcon
} from '../components/Icons';

function MyApplications() {
  const { logout } = useAuth();
  const navigate = useNavigate();

  const [applications, setApplications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [withdrawingId, setWithdrawingId] = useState(null);
  const [feedback, setFeedback] = useState({ text: '', error: false });

  const loadApplications = useCallback(() => {
    return api
      .get('/applications/my')
      .then(({ data }) => {
        setApplications(Array.isArray(data) ? data : []);
      })
      .catch((error) => {
        const { isUnauthorized, message } = getApiErrorInfo(
          error,
          'Could not load your applications.'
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
    loadApplications();
  }, [loadApplications]);

  const handleWithdraw = async (id) => {
    if (!window.confirm('Withdraw this application? You can apply again later if needed.')) {
      return;
    }

    setWithdrawingId(id);
    setFeedback({ text: '', error: false });

    try {
      const { data } = await api.put(`/applications/${id}/withdraw`);
      setApplications((prev) => prev.map((item) => (item.id === id ? data : item)));
      setFeedback({ text: 'Application withdrawn.', error: false });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not withdraw this application.'
      );
      setFeedback({ text: message, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth/singer', { replace: true });
      }
    } finally {
      setWithdrawingId(null);
    }
  };

  return (
    <div className="page-content">
      <div className="page-header">
        <div>
          <p className="eyebrow">
            <FileCheckIcon size={13} />
            Audition Tracker
          </p>
          <h1>My Applications</h1>
          <p>Track shortlisting and review updates on your singing opportunity applications.</p>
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
          <p>Loading your applications...</p>
        </div>
      ) : applications.length === 0 ? (
        <div className="empty-state">
          <FileCheckIcon size={28} />
          <p>You have not applied to any singing opportunities yet.</p>
          <Link className="btn btn-primary" to="/singer/opportunities" style={{ marginTop: 8 }}>
            Browse singing opportunities
          </Link>
        </div>
      ) : (
        <div className="opportunity-list">
          {applications.map((app) => {
            const canWithdraw = app.status === 'PENDING' || app.status === 'SHORTLISTED';
            const safeSampleUrl = isValidHttpUrl(app.sampleLink) ? app.sampleLink.trim() : null;

            return (
              <article key={app.id} className="opportunity-card">
                <div className="opportunity-card-header">
                  <div>
                    <span className={`status-badge status-${app.status.toLowerCase()}`}>
                      {app.status}
                    </span>
                    <h2>{app.opportunityTitle}</h2>
                    <h4>{app.organizationName}</h4>
                  </div>
                  <span className="pill">{app.category}</span>
                </div>

                <div className="opportunity-details">
                  <span className="opportunity-detail-item">
                    <MapPinIcon size={15} />
                    <span>
                      <strong>Location:</strong> {app.location}
                    </span>
                  </span>
                  <span className="opportunity-detail-item">
                    <CalendarIcon size={15} />
                    <span>
                      <strong>Deadline:</strong> {formatDeadline(app.deadline)}
                    </span>
                  </span>
                  {app.singingStyle && (
                    <span className="opportunity-detail-item">
                      <MicIcon size={15} />
                      <span>
                        <strong>Attached Profile:</strong> {app.singingStyle}
                        {app.singingGenre ? ` (${app.singingGenre})` : ''}
                      </span>
                    </span>
                  )}
                </div>

                {app.message && <p className="opportunity-description">{app.message}</p>}

                <div className="item-actions opportunity-actions">
                  {app.talentId && (
                    <Link className="btn btn-ghost btn-sm" to={`/singers/${app.talentId}`}>
                      <span>View Attached Portfolio</span>
                      <ExternalLinkIcon size={14} />
                    </Link>
                  )}
                  {safeSampleUrl && (
                    <a
                      className="btn btn-ghost btn-sm"
                      href={safeSampleUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                    >
                      <span>Audition sample</span>
                      <ExternalLinkIcon size={14} />
                    </a>
                  )}
                  {canWithdraw && (
                    <button
                      type="button"
                      className="text-btn danger"
                      onClick={() => handleWithdraw(app.id)}
                      disabled={withdrawingId === app.id}
                    >
                      {withdrawingId === app.id ? 'Withdrawing...' : 'Withdraw application'}
                    </button>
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

export default MyApplications;
