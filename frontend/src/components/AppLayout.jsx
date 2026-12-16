import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import BrandLogo from './BrandLogo';
import {
  BookmarkIcon,
  BriefcaseIcon,
  BuildingIcon,
  CloseIcon,
  CompassIcon,
  FileCheckIcon,
  HeadphonesIcon,
  LayoutGridIcon,
  LogOutIcon,
  MenuIcon,
  MicIcon,
  PlusIcon,
  SettingsIcon,
  UsersIcon
} from './Icons';

const SINGER_LINKS = [
  { to: '/singer/dashboard', label: 'Singer Dashboard', Icon: LayoutGridIcon, end: true },
  { to: '/singer/profile', label: 'My Singing Profile', Icon: MicIcon, end: true },
  { to: '/singer/portfolio', label: 'My Portfolio', Icon: HeadphonesIcon, end: true },
  { to: '/singer/discover', label: 'Discover Singers', Icon: CompassIcon, end: true },
  {
    to: '/singer/opportunities',
    label: 'Explore Opportunities',
    Icon: BriefcaseIcon,
    end: true
  },
  { to: '/singer/applications', label: 'My Applications', Icon: FileCheckIcon, end: true },
  { to: '/singer/saved', label: 'Saved Opportunities', Icon: BookmarkIcon, end: true },
  { to: '/singer/settings', label: 'Account Settings', Icon: SettingsIcon, end: true }
];

const ORGANIZER_LINKS = [
  { to: '/organizer/dashboard', label: 'Organizer Dashboard', Icon: LayoutGridIcon, end: true },
  { to: '/organizer/profile', label: 'Organization Profile', Icon: BuildingIcon, end: true },
  { to: '/organizer/discover', label: 'Discover Singers', Icon: UsersIcon, end: true },
  { to: '/organizer/opportunities/post', label: 'Post Opportunity', Icon: PlusIcon, end: true },
  { to: '/organizer/opportunities', label: 'Manage Opportunities', Icon: BriefcaseIcon, end: true },
  {
    to: '/organizer/applications',
    label: 'Received Applications',
    Icon: FileCheckIcon,
    end: true
  },
  { to: '/organizer/settings', label: 'Account Settings', Icon: SettingsIcon, end: true }
];

function getInitials(name) {
  if (!name) return 'U';
  const parts = name.trim().split(/\s+/);
  return parts
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() || '')
    .join('');
}

function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  const isOrganizer = user?.role === 'ORGANIZER';
  const navLinks = isOrganizer ? ORGANIZER_LINKS : SINGER_LINKS;
  const homePath = isOrganizer ? '/organizer/dashboard' : '/singer/dashboard';
  const portalLabel = isOrganizer ? 'Organizer Portal' : 'Singer Portal';
  const roleTag = isOrganizer ? 'Organizer' : 'Singer';

  const signOut = () => {
    setMobileMenuOpen(false);
    logout();
    navigate('/');
  };

  return (
    <div className={`app-shell ${isOrganizer ? 'portal-organizer' : 'portal-singer'}`}>
      <aside className="sidebar">
        <div className="sidebar-brand">
          <BrandLogo to={homePath} variant="light" subtitle={portalLabel} />
        </div>

        <p className="side-label">{portalLabel}</p>
        <nav className="side-nav-list" aria-label="Primary navigation">
          {navLinks.map((item) => {
            const NavIcon = item.Icon;
            return (
              <NavLink
                key={item.to}
                className={({ isActive }) => `side-link ${isActive ? 'active' : ''}`}
                to={item.to}
                end={item.end}
              >
                <NavIcon size={17} />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="sidebar-bottom">
          <div className="user-mini">
            <span className="user-avatar" aria-hidden="true">
              {getInitials(user.fullName)}
            </span>
            <div className="user-meta">
              <span className="portal-role-badge">{roleTag}</span>
              <strong>{user.fullName}</strong>
              <span className="user-email">{user.email}</span>
            </div>
          </div>
          <button type="button" className="logout" onClick={signOut}>
            <LogOutIcon size={16} />
            <span>Log out</span>
          </button>
        </div>
      </aside>

      <div className="main-content">
        <header className="mobile-top">
          <div className="mobile-brand-wrap">
            <BrandLogo
              to={homePath}
              variant="light"
              onClick={() => setMobileMenuOpen(false)}
            />
            <span className="portal-role-badge">{roleTag}</span>
          </div>
          <div className="mobile-top-actions">
            <button
              type="button"
              className="btn btn-ghost mobile-menu-btn"
              onClick={() => setMobileMenuOpen((prev) => !prev)}
              aria-expanded={mobileMenuOpen}
              aria-label="Toggle navigation menu"
            >
              {mobileMenuOpen ? <CloseIcon size={16} /> : <MenuIcon size={16} />}
              <span>{mobileMenuOpen ? 'Close' : 'Menu'}</span>
            </button>
            <button type="button" className="btn btn-ghost" onClick={signOut}>
              Log out
            </button>
          </div>
        </header>

        {mobileMenuOpen && (
          <nav className="mobile-nav" aria-label="Mobile navigation">
            {navLinks.map((item) => {
              const NavIcon = item.Icon;
              return (
                <NavLink
                  key={item.to}
                  className={({ isActive }) => `side-link ${isActive ? 'active' : ''}`}
                  to={item.to}
                  end={item.end}
                  onClick={() => setMobileMenuOpen(false)}
                >
                  <NavIcon size={17} />
                  <span>{item.label}</span>
                </NavLink>
              );
            })}
            <div className="mobile-user-strip">
              <span>
                Signed in as <strong style={{ color: '#fff' }}>{user.fullName}</strong>
              </span>
              <span>{user.email}</span>
            </div>
          </nav>
        )}

        <Outlet />
      </div>
    </div>
  );
}

export default AppLayout;
