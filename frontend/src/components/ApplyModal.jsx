import { useEffect, useState } from 'react';
import { isValidHttpsUrl } from '../utils/opportunityHelpers';
import { AlertCircleIcon, CloseIcon } from './Icons';

function ApplyModal({
  opportunity,
  singingProfiles = [],
  submitting = false,
  onSubmit,
  onClose
}) {
  const [talentId, setTalentId] = useState(
    singingProfiles.length > 0 ? String(singingProfiles[0].id) : ''
  );
  const [sampleLink, setSampleLink] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    if (!opportunity) return undefined;
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [opportunity, onClose]);

  if (!opportunity) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (submitting) return;

    const trimmedSample = sampleLink.trim();
    const trimmedMessage = message.trim();

    if (trimmedSample && !isValidHttpsUrl(trimmedSample)) {
      setError('Please enter a valid sample audio/video link starting with https://.');
      return;
    }

    if (!trimmedMessage) {
      setError('Please include a short note about your voice and why you fit this opportunity.');
      return;
    }

    setError('');
    try {
      await onSubmit({
        opportunityId: opportunity.id,
        talentId: talentId ? Number(talentId) : null,
        sampleLink: trimmedSample || null,
        message: trimmedMessage
      });
    } catch (err) {
      setError(err?.message || 'Could not submit your application.');
    }
  };

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="apply-modal-title"
      onClick={onClose}
    >
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <div>
            <span className="pill">{opportunity.category}</span>
            <h2 id="apply-modal-title">Apply: {opportunity.title}</h2>
            <p className="modal-org">{opportunity.organizationName}</p>
          </div>
          <button
            type="button"
            className="modal-close"
            onClick={onClose}
            aria-label="Close application form"
          >
            <CloseIcon size={17} />
          </button>
        </div>

        <form onSubmit={handleSubmit} style={{ marginTop: 20 }}>
          {error && (
            <div className="form-error" role="alert">
              <AlertCircleIcon size={17} />
              <span>{error}</span>
            </div>
          )}

          {singingProfiles.length > 0 && (
            <div className="field">
              <label htmlFor="apply-profile">Attach singing profile (optional)</label>
              <select
                id="apply-profile"
                value={talentId}
                onChange={(e) => setTalentId(e.target.value)}
              >
                <option value="">No profile attached</option>
                {singingProfiles.map((profile) => (
                  <option key={profile.id} value={profile.id}>
                    {profile.talentName} ({profile.category})
                  </option>
                ))}
              </select>
            </div>
          )}

          <div className="field">
            <label htmlFor="apply-sample">Audition / vocal sample link (optional)</label>
            <input
              id="apply-sample"
              type="url"
              value={sampleLink}
              onChange={(e) => setSampleLink(e.target.value)}
              placeholder="https://youtube.com/... or https://soundcloud.com/..."
            />
          </div>

          <div className="field">
            <label htmlFor="apply-message">Note to the organizer</label>
            <textarea
              id="apply-message"
              value={message}
              onChange={(e) => setMessage(e.target.value)}
              placeholder="Introduce your vocal style, training, and why you're excited for this opportunity..."
              required
            />
          </div>

          <div className="modal-actions">
            <button
              type="button"
              className="btn btn-ghost"
              onClick={onClose}
              disabled={submitting}
            >
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Submitting...' : 'Submit application'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

export default ApplyModal;
