import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { getApiErrorInfo } from '../utils/opportunityHelpers';
import {
  AlertCircleIcon,
  BuildingIcon,
  CheckCircleIcon
} from '../components/Icons';

const ORG_TYPES = [
  'Music Label',
  'Singing Competition Organizer',
  'Music Academy / Institute',
  'Live Event & Concert Organizer',
  'Film / Playback Casting',
  'Cultural Foundation'
];

function OrganizationProfile() {
  const { logout } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    organizationName: '',
    organizationType: '',
    location: '',
    contactEmail: '',
    website: '',
    description: ''
  });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [configured, setConfigured] = useState(false);
  const [feedback, setFeedback] = useState({ text: '', error: false });

  useEffect(() => {
    api
      .get('/organization/profile')
      .then(({ data }) => {
        setForm({
          organizationName: data.organizationName || '',
          organizationType: data.organizationType || '',
          location: data.location || '',
          contactEmail: data.contactEmail || '',
          website: data.website || '',
          description: data.description || ''
        });
        setConfigured(Boolean(data.configured));
      })
      .catch((error) => {
        const { isUnauthorized, message } = getApiErrorInfo(
          error,
          'Could not load organization profile.'
        );
        setFeedback({ text: message, error: true });
        if (isUnauthorized) {
          logout();
          navigate('/auth/organizer', { replace: true });
        }
      })
      .finally(() => setLoading(false));
  }, [logout, navigate]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (saving) return;

    if (!form.organizationName.trim()) {
      setFeedback({ text: 'Organization name is required.', error: true });
      return;
    }

    setSaving(true);
    setFeedback({ text: '', error: false });

    try {
      const { data } = await api.put('/organization/profile', {
        organizationName: form.organizationName.trim(),
        organizationType: form.organizationType.trim(),
        location: form.location.trim(),
        contactEmail: form.contactEmail.trim(),
        website: form.website.trim(),
        description: form.description.trim()
      });
      setConfigured(Boolean(data.configured));
      setFeedback({ text: 'Organization profile saved successfully.', error: false });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not save organization profile.'
      );
      setFeedback({ text: message, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth/organizer', { replace: true });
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
            <BuildingIcon size={13} />
            Organizer Identity
          </p>
          <h1>Organization Profile</h1>
          <p>Introduce your music organization to singers discovering your opportunities.</p>
        </div>
        <span className={`status-badge ${configured ? 'status-accepted' : 'status-pending'}`}>
          {configured ? 'Profile Live' : 'Setup Needed'}
        </span>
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
          <p>Loading organization profile...</p>
        </div>
      ) : (
        <section className="panel">
          <h2>Organization details</h2>
          <p className="form-subtitle">
            Your organization name is prefilled automatically when you post new singing
            opportunities.
          </p>

          <form onSubmit={handleSubmit}>
            <div className="form-two-col">
              <div>
                <div className="field">
                  <label htmlFor="org-name">Organization name</label>
                  <input
                    id="org-name"
                    type="text"
                    value={form.organizationName}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, organizationName: e.target.value }))
                    }
                    placeholder="e.g. Sangeet Kala Foundation"
                    required
                  />
                </div>

                <div className="field">
                  <label htmlFor="org-type">Organization type</label>
                  <input
                    id="org-type"
                    type="text"
                    list="org-types"
                    value={form.organizationType}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, organizationType: e.target.value }))
                    }
                    placeholder="e.g. Music Label, Academy, Concert Organizer"
                  />
                  <datalist id="org-types">
                    {ORG_TYPES.map((type) => (
                      <option key={type} value={type} />
                    ))}
                  </datalist>
                </div>

                <div className="field">
                  <label htmlFor="org-location">Location</label>
                  <input
                    id="org-location"
                    type="text"
                    value={form.location}
                    onChange={(e) => setForm((prev) => ({ ...prev, location: e.target.value }))}
                    placeholder="e.g. Mumbai, New Delhi, or Remote"
                  />
                </div>
              </div>

              <div>
                <div className="field">
                  <label htmlFor="org-email">Contact email</label>
                  <input
                    id="org-email"
                    type="email"
                    value={form.contactEmail}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, contactEmail: e.target.value }))
                    }
                    placeholder="auditions@example.com"
                  />
                </div>

                <div className="field">
                  <label htmlFor="org-website">Website (optional)</label>
                  <input
                    id="org-website"
                    type="url"
                    value={form.website}
                    onChange={(e) => setForm((prev) => ({ ...prev, website: e.target.value }))}
                    placeholder="https://example.com"
                  />
                </div>

                <div className="field">
                  <label htmlFor="org-desc">About your organization</label>
                  <textarea
                    id="org-desc"
                    value={form.description}
                    onChange={(e) =>
                      setForm((prev) => ({ ...prev, description: e.target.value }))
                    }
                    placeholder="Describe your music programs, auditions, festivals, or artist initiatives..."
                  />
                </div>
              </div>
            </div>

            <div className="form-actions">
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving ? 'Saving...' : 'Save organization profile'}
              </button>
            </div>
          </form>
        </section>
      )}
    </div>
  );
}

export default OrganizationProfile;
