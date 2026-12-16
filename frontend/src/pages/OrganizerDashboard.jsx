import { Link } from 'react-router-dom';
import { useEffect, useState } from 'react';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import {
  AlertCircleIcon,
  ArrowRightIcon,
  BriefcaseIcon,
  BuildingIcon,
  FileCheckIcon,
  PlusIcon,
  UsersIcon
} from '../components/Icons';

function OrganizerDashboard() {
  const { user } = useAuth();
  const [counts, setCounts] = useState({
    opportunities: 0,
    applications: 0,
    profileConfigured: false
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([
      api.get('/opportunities/my'),
      api.get('/applications/received'),
      api.get('/organization/profile')
    ])
      .then(([opportunities, applications, orgProfile]) =>
        setCounts({
          opportunities: opportunities.data.length,
          applications: applications.data.filter((app) => app.status !== 'WITHDRAWN').length,
          profileConfigured: Boolean(orgProfile.data?.configured)
        })
      )
      .catch(() => setError('We could not load your organizer dashboard right now.'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="page-content">
      <section className="portal-hero-banner">
        <div>
          <p className="eyebrow">
            <BuildingIcon size={13} />
            Organizer Portal
          </p>
          <h1>Welcome, {user.fullName.split(' ')[0]}.</h1>
          <p>
            Publish singing opportunities, discover vocal talent across genres, and review singer
            applications in one structured workspace.
          </p>
        </div>
        <Link className="btn btn-warm" to="/organizer/opportunities/post">
          <PlusIcon size={16} />
          <span>Post Opportunity</span>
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
            <span>Opportunities posted</span>
            <strong>{loading ? '—' : counts.opportunities}</strong>
          </div>
          <span className="stat-icon-badge">
            <BriefcaseIcon size={21} />
          </span>
        </div>
        <div className="stat-card">
          <div>
            <span>Active applications received</span>
            <strong>{loading ? '—' : counts.applications}</strong>
          </div>
          <span className="stat-icon-badge">
            <FileCheckIcon size={21} />
          </span>
        </div>
        <div className="stat-card">
          <div>
            <span>Organization profile</span>
            <strong>{loading ? '—' : counts.profileConfigured ? 'Live' : 'Setup'}</strong>
          </div>
          <span className="stat-icon-badge">
            <BuildingIcon size={21} />
          </span>
        </div>
      </div>

      <div className="section-heading-row">
        <div>
          <p className="eyebrow">Quick actions</p>
          <h2>Manage your singing opportunities</h2>
        </div>
        <Link className="text-btn" to="/organizer/profile">
          <BuildingIcon size={15} />
          <span>Organization Profile</span>
        </Link>
      </div>

      <div className="quick-grid">
        <Link className="quick-card" to="/organizer/opportunities/post">
          <span className="quick-card-icon">
            <PlusIcon size={20} />
          </span>
          <h3>Post Opportunity</h3>
          <p>Publish a singing competition, audition, playback call, or live stage opening.</p>
          <span className="quick-card-link">
            <span>Create listing</span>
            <ArrowRightIcon size={14} />
          </span>
        </Link>
        <Link className="quick-card" to="/organizer/applications">
          <span className="quick-card-icon">
            <FileCheckIcon size={20} />
          </span>
          <h3>Received Applications</h3>
          <p>Review singer submissions, listen to vocal samples, and shortlist candidates.</p>
          <span className="quick-card-link">
            <span>Review applicants</span>
            <ArrowRightIcon size={14} />
          </span>
        </Link>
        <Link className="quick-card" to="/organizer/discover">
          <span className="quick-card-icon">
            <UsersIcon size={20} />
          </span>
          <h3>Discover Singers</h3>
          <p>Browse singing profiles across Classical, Bollywood, Playback, Folk &amp; more.</p>
          <span className="quick-card-link">
            <span>Explore directory</span>
            <ArrowRightIcon size={14} />
          </span>
        </Link>
      </div>
    </div>
  );
}

export default OrganizerDashboard;
