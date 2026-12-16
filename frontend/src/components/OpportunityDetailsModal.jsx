import { useEffect } from 'react';
import { formatDeadline, isValidHttpUrl } from '../utils/opportunityHelpers';
import { CalendarIcon, CloseIcon, ExternalLinkIcon } from './Icons';

function OpportunityDetailsModal({ opportunity, isOwned = false, onClose }) {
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

  const safeApplyUrl = isValidHttpUrl(opportunity.applicationLink)
    ? opportunity.applicationLink.trim()
    : null;

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="opportunity-modal-title"
      onClick={onClose}
    >
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <div>
            {isOwned && <span className="owned-label">Posted by you</span>}
            <span className="pill" style={{ marginLeft: isOwned ? 8 : 0 }}>
              {opportunity.category}
            </span>
            <h2 id="opportunity-modal-title">{opportunity.title}</h2>
            <p className="modal-org">{opportunity.organizationName}</p>
          </div>
          <button
            type="button"
            className="modal-close"
            onClick={onClose}
            aria-label="Close details"
          >
            <CloseIcon size={17} />
          </button>
        </div>

        <div className="deadline-banner">
          <span>
            <CalendarIcon size={14} /> Application Deadline
          </span>
          <strong>
            {formatDeadline(opportunity.deadline)} ({opportunity.deadline})
          </strong>
        </div>

        <div className="modal-section">
          <h3>About this singing opportunity</h3>
          <p>{opportunity.description}</p>
        </div>

        <div className="modal-meta-grid">
          <div className="modal-meta-box">
            <span>Location</span>
            <strong>{opportunity.location}</strong>
          </div>
          <div className="modal-meta-box">
            <span>Category</span>
            <strong>{opportunity.category}</strong>
          </div>
          <div className="modal-meta-box modal-meta-full">
            <span>Eligibility</span>
            <strong>{opportunity.eligibility}</strong>
          </div>
        </div>

        <div className="modal-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            Close
          </button>
          {safeApplyUrl ? (
            <a
              className="btn btn-primary"
              href={safeApplyUrl}
              target="_blank"
              rel="noopener noreferrer"
            >
              <span>Apply / External Link</span>
              <ExternalLinkIcon size={15} />
            </a>
          ) : (
            <span className="muted-note">No external application link provided.</span>
          )}
        </div>
      </div>
    </div>
  );
}

export default OpportunityDetailsModal;
