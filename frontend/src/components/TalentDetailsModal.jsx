import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import { PortfolioAvatar } from './PortfolioMediaPlayer';
import { getAvailabilityLabel, getExperienceLabel, parseCommaList } from '../utils/portfolioHelpers';
import {
  AwardIcon,
  CloseIcon,
  ExternalLinkIcon,
  GlobeIcon,
  HeadphonesIcon,
  MapPinIcon,
  MusicNoteIcon,
  VideoIcon
} from './Icons';

function TalentDetailsModal({ talent, onClose }) {
  useEffect(() => {
    if (!talent) return undefined;
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [talent, onClose]);

  if (!talent) return null;

  const genres = parseCommaList(talent.genres || talent.category);
  const languages = parseCommaList(talent.languages);

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="talent-modal-title"
      onClick={onClose}
    >
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <div className="singer-card-head">
            <PortfolioAvatar
              photoUrl={talent.photoUrl}
              name={talent.creatorName || talent.talentName}
              isPublic
              className="singer-avatar-img"
              fallbackClassName="singer-avatar"
            />
            <div>
              <span className="pill">
                <MusicNoteIcon size={12} />
                {genres[0] || talent.category}
              </span>
              <h2 id="talent-modal-title">{talent.creatorName || 'UDAAN Singer'}</h2>
              <p className="modal-org">{talent.vocalStyle || talent.talentName}</p>
            </div>
          </div>
          <button
            type="button"
            className="modal-close"
            onClick={onClose}
            aria-label="Close singer details"
          >
            <CloseIcon size={17} />
          </button>
        </div>

        {talent.headline && (
          <p className="discovery-headline" style={{ marginTop: 14 }}>
            {talent.headline}
          </p>
        )}

        <div className="modal-section" style={{ marginTop: 16 }}>
          <h3>About Their Singing</h3>
          <p>{talent.description}</p>
        </div>

        <div className="modal-meta-grid">
          <div className="modal-meta-box">
            <span>Singing Genres</span>
            <strong>{genres.join(', ') || talent.category}</strong>
          </div>
          <div className="modal-meta-box">
            <span>Availability</span>
            <strong>{getAvailabilityLabel(talent.availability)}</strong>
          </div>
          {talent.city && (
            <div className="modal-meta-box">
              <span>
                <MapPinIcon size={12} /> Location
              </span>
              <strong>{talent.city}</strong>
            </div>
          )}
          {talent.experienceLevel && (
            <div className="modal-meta-box">
              <span>Experience Level</span>
              <strong>{getExperienceLabel(talent.experienceLevel)}</strong>
            </div>
          )}
          {languages.length > 0 && (
            <div className="modal-meta-box modal-meta-full">
              <span>
                <GlobeIcon size={12} /> Languages
              </span>
              <strong>{languages.join(', ')}</strong>
            </div>
          )}
          {(talent.audioCount > 0 || talent.videoCount > 0) && (
            <div className="modal-meta-box modal-meta-full">
              <span>Portfolio Media</span>
              <strong>
                <HeadphonesIcon size={13} /> {talent.audioCount || 0} Audio ·{' '}
                <VideoIcon size={13} /> {talent.videoCount || 0} Video
              </strong>
            </div>
          )}
          {talent.achievement && (
            <div className="modal-meta-box modal-meta-full">
              <span>
                <AwardIcon size={12} /> Singing Achievements
              </span>
              <strong>{talent.achievement}</strong>
            </div>
          )}
        </div>

        <div className="modal-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            Close
          </button>
          <Link className="btn btn-primary" to={`/singers/${talent.id}`}>
            <span>View Full Portfolio</span>
            <ExternalLinkIcon size={15} />
          </Link>
        </div>
      </div>
    </div>
  );
}

export default TalentDetailsModal;
