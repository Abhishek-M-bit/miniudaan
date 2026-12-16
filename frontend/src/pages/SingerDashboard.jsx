import { Link } from 'react-router-dom';
import { useEffect, useState } from 'react';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import {
  AlertCircleIcon,
  ArrowRightIcon,
  BookmarkIcon,
  BriefcaseIcon,
  CompassIcon,
  FileCheckIcon,
  HeadphonesIcon,
  MicIcon,
  SparklesIcon
} from '../components/Icons';

function SingerDashboard() {
  const { user } = useAuth();
  const [counts, setCounts] = useState({
    profiles: 0,
    applications: 0,
    saved: 0
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([
      api.get('/talents/my'),
      api.get('/applications/my'),
      api.get('/saved-opportunities')
    ])
      .then(([talents, applications, saved]) =>
        setCounts({
          profiles: talents.data.length,
          applications: applications.data.filter((app) => app.status !== 'WITHDRAWN').length,
          saved: saved.data.length
        })
      )
      .catch(() => setError('We could not load your singer dashboard right now.'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="page-content">
      <section className="portal-hero-banner">
        <div>
          <p className="eyebrow">
            <SparklesIcon size={13} />
            Singer Portal
          </p>
          <h1>Good to see you, {user.fullName.split(' ')[0]}.</h1>
          <p>
            Showcase your vocal style, discover new auditions and singing competitions, and keep
            every application on track.
          </p>
        </div>
        <Link className="btn btn-warm" to="/singer/opportunities">
          <BriefcaseIcon size={16} />
          <span>Explore Opportunities</span>
          <ArrowRightIcon size={15} />
        </Link>
      </section>

      {error && (
        <div className="notice" role="alert">
          <AlertCircleIcon size={17} />
          <span>{error}</span>
        </div>
      )}

      <div className="stats-grid">
        <div className="stat-card">
          <div>
            <span>Singing profiles showcased</span>
            <strong>{loading ? '—' : counts.profiles}</strong>
          </div>
          <span className="stat-icon-badge">
            <MicIcon size={21} />
          </span>
        </div>
        <div className="stat-card">
          <div>
            <span>Active applications</span>
            <strong>{loading ? '—' : counts.applications}</strong>
          </div>
          <span className="stat-icon-badge">
            <FileCheckIcon size={21} />
          </span>
        </div>
        <div className="stat-card">
          <div>
            <span>Saved opportunities</span>
            <strong>{loading ? '—' : counts.saved}</strong>
          </div>
          <span className="stat-icon-badge">
            <BookmarkIcon size={21} />
          </span>
        </div>
      </div>

      <div className="section-heading-row">
        <div>
          <p className="eyebrow">Quick actions</p>
          <h2>Where will your voice go next?</h2>
        </div>
        <Link className="text-btn" to="/singer/discover">
          <CompassIcon size={15} />
          <span>Discover Singers</span>
        </Link>
      </div>

      <div className="quick-grid">
        <Link className="quick-card" to="/singer/portfolio">
          <span className="quick-card-icon">
            <HeadphonesIcon size={20} />
          </span>
          <h3>My Portfolio</h3>
          <p>Showcase your photo, genres, languages, and audio/video recordings.</p>
          <span className="quick-card-link">
            <span>Manage portfolio</span>
            <ArrowRightIcon size={14} />
          </span>
        </Link>
        <Link className="quick-card" to="/singer/profile">
          <span className="quick-card-icon">
            <MicIcon size={20} />
          </span>
          <h3>My Singing Profile</h3>
          <p>Update your vocal styles, categories, and singing achievements.</p>
          <span className="quick-card-link">
            <span>Manage profile</span>
            <ArrowRightIcon size={14} />
          </span>
        </Link>
        <Link className="quick-card" to="/singer/opportunities">
          <span className="quick-card-icon">
            <BriefcaseIcon size={20} />
          </span>
          <h3>Explore Opportunities</h3>
          <p>Browse singing competitions, auditions, and playback openings.</p>
          <span className="quick-card-link">
            <span>Browse board</span>
            <ArrowRightIcon size={14} />
          </span>
        </Link>
      </div>
    </div>
  );
}

export default SingerDashboard;
