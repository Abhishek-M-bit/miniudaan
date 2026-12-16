import { formatDeadline, isValidHttpUrl } from '../utils/opportunityHelpers';
import {
  BookmarkIcon,
  CalendarIcon,
  CheckCircleIcon,
  EditIcon,
  ExternalLinkIcon,
  MapPinIcon,
  TrashIcon,
  UsersIcon
} from './Icons';

function OpportunityCard({
  opportunity,
  isOwned = false,
  isApplied = false,
  isSaved = false,
  onViewDetails,
  onApply,
  onToggleSave,
  onEdit,
  onDelete,
  deletingId = null
}) {
  const safeApplyUrl = isValidHttpUrl(opportunity.applicationLink)
    ? opportunity.applicationLink.trim()
    : null;

  return (
    <article className={`opportunity-card ${isOwned ? 'owned' : ''}`}>
      <div className="opportunity-card-header">
        <div>
          {isOwned && <span className="owned-label">Posted by you</span>}
          {!isOwned && isApplied && (
            <span className="status-badge status-accepted">
              <CheckCircleIcon size={12} />
              Applied
            </span>
          )}
          <h2>{opportunity.title}</h2>
          <h4>{opportunity.organizationName}</h4>
        </div>
        <span className="pill">{opportunity.category}</span>
      </div>

      <p className="opportunity-description">{opportunity.description}</p>

      <div className="opportunity-details">
        <span className="opportunity-detail-item">
          <CalendarIcon size={15} />
          <span>
            <strong>Deadline:</strong> {formatDeadline(opportunity.deadline)}
          </span>
        </span>
        <span className="opportunity-detail-item">
          <MapPinIcon size={15} />
          <span>
            <strong>Location:</strong> {opportunity.location}
          </span>
        </span>
        <span className="opportunity-detail-item">
          <UsersIcon size={15} />
          <span>
            <strong>Eligibility:</strong> {opportunity.eligibility}
          </span>
        </span>
      </div>

      <div className="item-actions opportunity-actions">
        {onApply && !isOwned && (
          <button
            type="button"
            className="btn btn-primary btn-sm"
            onClick={() => onApply(opportunity)}
            disabled={isApplied}
          >
            {isApplied ? (
              <>
                <CheckCircleIcon size={15} />
                <span>Applied</span>
              </>
            ) : (
              <span>Apply Now</span>
            )}
          </button>
        )}
        {!onApply && safeApplyUrl && (
          <a
            className="btn btn-soft btn-sm"
            href={safeApplyUrl}
            target="_blank"
            rel="noopener noreferrer"
          >
            <span>External Link</span>
            <ExternalLinkIcon size={14} />
          </a>
        )}
        {onToggleSave && !isOwned && (
          <button
            type="button"
            className={`btn btn-sm ${isSaved ? 'btn-soft' : 'btn-ghost'}`}
            onClick={() => onToggleSave(opportunity)}
          >
            <BookmarkIcon size={15} filled={isSaved} />
            <span>{isSaved ? 'Saved' : 'Save'}</span>
          </button>
        )}
        {onViewDetails && (
          <button
            type="button"
            className="btn btn-ghost btn-sm"
            onClick={() => onViewDetails(opportunity)}
          >
            View details
          </button>
        )}
        {isOwned && onEdit && (
          <button
            type="button"
            className="text-btn"
            onClick={() => onEdit(opportunity)}
          >
            <EditIcon size={14} />
            <span>Edit</span>
          </button>
        )}
        {isOwned && onDelete && (
          <button
            type="button"
            className="text-btn danger"
            onClick={() => onDelete(opportunity.id)}
            disabled={deletingId === opportunity.id}
          >
            <TrashIcon size={14} />
            <span>{deletingId === opportunity.id ? 'Deleting...' : 'Delete'}</span>
          </button>
        )}
      </div>
    </article>
  );
}

export default OpportunityCard;
