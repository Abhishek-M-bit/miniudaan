import { useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import BrandLogo from '../components/BrandLogo';
import {
  AlertCircleIcon,
  BuildingIcon,
  CheckCircleIcon,
  MicIcon
} from '../components/Icons';

function resolvePortalRole(portalParam, queryRole) {
  const candidate = (portalParam || queryRole || '').toLowerCase();
  if (candidate === 'organizer' || candidate === 'provider') return 'ORGANIZER';
  return 'SINGER';
}

function Auth() {
  const navigate = useNavigate();
  const { portal } = useParams();
  const [searchParams] = useSearchParams();
  const { login } = useAuth();

  const selectedRole = resolvePortalRole(portal, searchParams.get('role'));
  const isLogin = searchParams.get('mode') !== 'register';

  const [form, setForm] = useState({ fullName: '', email: '', password: '' });
  const [feedback, setFeedback] = useState({ text: '', isError: false });
  const [loading, setLoading] = useState(false);

  const isOrganizer = selectedRole === 'ORGANIZER';
  const portalSlug = isOrganizer ? 'organizer' : 'singer';

  const submit = async (event) => {
    event.preventDefault();
    setFeedback({ text: '', isError: false });
    setLoading(true);
    try {
      if (isLogin) {
        const { data } = await api.post('/users/login', {
          email: form.email,
          password: form.password
        });
        login(data.user, data.token);
        const home =
          data.user?.role === 'ORGANIZER' ? '/organizer/dashboard' : '/singer/dashboard';
        navigate(home);
      } else {
        await api.post('/users/register', {
          fullName: form.fullName,
          email: form.email,
          password: form.password,
          role: selectedRole
        });
        setForm({ fullName: '', email: form.email, password: '' });
        setFeedback({
          text: `${isOrganizer ? 'Organizer' : 'Singer'} account created successfully. You can now sign in.`,
          isError: false
        });
        navigate(`/auth/${portalSlug}?mode=login`, { replace: true });
      }
    } catch (error) {
      const data = error.response?.data;
      setFeedback({
        text:
          data?.message ||
          (typeof data === 'string' && data.trim()
            ? data
            : 'We could not complete that request. Please try again.'),
        isError: true
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className={`auth-page ${isOrganizer ? 'portal-organizer' : 'portal-singer'}`}>
      <aside className="auth-aside">
        <BrandLogo to="/" variant="light" subtitle={isOrganizer ? 'Organizer Portal' : 'Singer Portal'} />
        <div>
          <p className="eyebrow">
            {isOrganizer ? 'OPPORTUNITY PROVIDER PORTAL' : 'SINGER PORTAL'}
          </p>
          <h1>
            {isOrganizer ? (
              <>
                Discover voices.
                <br />
                Host the stage.
              </>
            ) : (
              <>
                Share your voice.
                <br />
                Own the stage.
              </>
            )}
          </h1>
          <p>
            {isOrganizer
              ? 'Publish singing competitions and auditions, scout vocal talent across genres, and review singer applications.'
              : 'Create your singing profile, showcase your vocal genres, and apply directly to singing opportunities.'}
          </p>
          <ul className="auth-aside-list">
            {isOrganizer ? (
              <>
                <li>
                  <CheckCircleIcon size={16} />
                  Manage your organization profile &amp; listings
                </li>
                <li>
                  <CheckCircleIcon size={16} />
                  Discover singers by vocal style &amp; genre
                </li>
                <li>
                  <CheckCircleIcon size={16} />
                  Shortlist &amp; respond to singer applications
                </li>
              </>
            ) : (
              <>
                <li>
                  <CheckCircleIcon size={16} />
                  Showcase your singing style &amp; achievements
                </li>
                <li>
                  <CheckCircleIcon size={16} />
                  Save auditions &amp; apply with sample links
                </li>
                <li>
                  <CheckCircleIcon size={16} />
                  Track real-time application status updates
                </li>
              </>
            )}
          </ul>
        </div>
        <p style={{ fontSize: 13, color: '#94a3b8' }}>© 2026 UDAAN. Singing Talent &amp; Opportunities.</p>
      </aside>

      <section className="auth-form-panel">
        <div className="auth-form-wrap">
          <div className="auth-form-top">
            <BrandLogo to="/" variant="dark" />
            <Link className="text-btn" to="/">
              Back to home
            </Link>
          </div>

          <div className="role-toggle" role="group" aria-label="Choose portal role">
            <button
              type="button"
              className={`role-tab ${!isOrganizer ? 'active' : ''}`}
              onClick={() => {
                setFeedback({ text: '', isError: false });
                navigate(`/auth/singer?mode=${isLogin ? 'login' : 'register'}`, { replace: true });
              }}
            >
              <MicIcon size={15} />
              <span>I&apos;m a Singer</span>
            </button>
            <button
              type="button"
              className={`role-tab ${isOrganizer ? 'active' : ''}`}
              onClick={() => {
                setFeedback({ text: '', isError: false });
                navigate(`/auth/organizer?mode=${isLogin ? 'login' : 'register'}`, {
                  replace: true
                });
              }}
            >
              <BuildingIcon size={15} />
              <span>Opportunity Provider</span>
            </button>
          </div>

          <h2>
            {isLogin
              ? isOrganizer
                ? 'Organizer Sign In'
                : 'Singer Sign In'
              : isOrganizer
                ? 'Create Organizer Account'
                : 'Create Singer Account'}
          </h2>
          <p className="form-subtitle">
            {isLogin
              ? `Sign in to enter the ${isOrganizer ? 'Opportunity Provider' : 'Singer'} portal.`
              : isOrganizer
                ? 'Register as an Opportunity Provider to post auditions and scout singers.'
                : 'Register as a Singer to showcase your voice and apply for singing opportunities.'}
          </p>

          <form onSubmit={submit}>
            {!isLogin && (
              <div className="field">
                <label htmlFor="fullName">
                  {isOrganizer ? 'Your full name (contact person)' : 'Full name'}
                </label>
                <input
                  id="fullName"
                  name="fullName"
                  value={form.fullName}
                  onChange={(e) => setForm({ ...form, fullName: e.target.value })}
                  placeholder={isOrganizer ? 'e.g. Rohan Verma' : 'e.g. Meera Nair'}
                  required
                />
              </div>
            )}
            <div className="field">
              <label htmlFor="email">Email address</label>
              <input
                id="email"
                name="email"
                type="email"
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
                placeholder="you@example.com"
                required
              />
            </div>
            <div className="field">
              <label htmlFor="password">Password</label>
              <input
                id="password"
                name="password"
                type="password"
                minLength="6"
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
                placeholder="At least 6 characters"
                required
              />
            </div>

            {feedback.text && (
              <div className={feedback.isError ? 'form-error' : 'form-success'} role="alert">
                {feedback.isError ? <AlertCircleIcon size={17} /> : <CheckCircleIcon size={17} />}
                <span>{feedback.text}</span>
              </div>
            )}

            <button className="btn btn-primary auth-submit" disabled={loading}>
              {loading
                ? 'Please wait...'
                : isLogin
                  ? 'Sign in'
                  : isOrganizer
                    ? 'Create Organizer Account'
                    : 'Create Singer Account'}
            </button>
          </form>

          <p className="switch-auth">
            {isLogin ? 'New to UDAAN?' : 'Already have an account?'}{' '}
            <button
              type="button"
              onClick={() => {
                setFeedback({ text: '', isError: false });
                navigate(`/auth/${portalSlug}?mode=${isLogin ? 'register' : 'login'}`, {
                  replace: true
                });
              }}
            >
              {isLogin ? 'Create account' : 'Sign in'}
            </button>
          </p>
        </div>
      </section>
    </main>
  );
}

export default Auth;
