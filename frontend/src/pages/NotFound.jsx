import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import BrandLogo from '../components/BrandLogo';
import { AlertCircleIcon, ArrowRightIcon, CompassIcon } from '../components/Icons';

function NotFound() {
  const { user } = useAuth();
  const homePath = user
    ? user.role === 'ORGANIZER'
      ? '/organizer/dashboard'
      : '/singer/dashboard'
    : '/';

  return (
    <div className="public-portfolio-page">
      <div className="site-nav-wrap">
        <header className="site-nav">
          <BrandLogo to={homePath} variant="dark" subtitle="Singing Platform" />
          <div className="nav-actions">
            <Link className="btn btn-primary btn-sm" to={homePath}>
              <span>{user ? 'Go to Dashboard' : 'Go to Home'}</span>
              <ArrowRightIcon size={14} />
            </Link>
          </div>
        </header>
      </div>

      <main className="public-portfolio-main">
        <section className="panel public-error-card" role="region" aria-labelledby="not-found-heading">
          <div className="public-error-icon">
            <AlertCircleIcon size={30} />
          </div>
          <p className="eyebrow" style={{ justifyContent: 'center' }}>
            <CompassIcon size={13} />
            404 · Page Not Found
          </p>
          <h1 id="not-found-heading">We could not find that stage.</h1>
          <p className="muted-note">
            The UDAAN page you requested does not exist or may have moved. Every voice deserves a
            chance to be discovered—head back to continue exploring.
          </p>
          <div className="portal-card-actions" style={{ justifyContent: 'center', marginTop: 18 }}>
            <Link className="btn btn-primary" to={homePath}>
              {user ? 'Return to My Portal' : 'Return to UDAAN Home'}
            </Link>
            {!user && (
              <Link className="btn btn-ghost" to="/auth/singer">
                Singer Sign in
              </Link>
            )}
          </div>
        </section>
      </main>
    </div>
  );
}

export default NotFound;
