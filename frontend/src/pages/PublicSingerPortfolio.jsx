import { useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import BrandLogo from '../components/BrandLogo';
import {
  PortfolioAudioPlayer,
  PortfolioAvatar,
  PortfolioVideoPlayer
} from '../components/PortfolioMediaPlayer';
import {
  getAvailabilityLabel,
  getExperienceLabel,
  parseCommaList
} from '../utils/portfolioHelpers';
import {
  AlertCircleIcon,
  AwardIcon,
  BriefcaseIcon,
  CheckCircleIcon,
  CompassIcon,
  GlobeIcon,
  HeadphonesIcon,
  MapPinIcon,
  MicIcon,
  MusicNoteIcon,
  ShareIcon,
  ShieldIcon,
  StarIcon,
  VideoIcon
} from '../components/Icons';

function PublicSingerPortfolio() {
  const { id } = useParams();
  const { user } = useAuth();

  const [portfolio, setPortfolio] = useState(null);
  const [loading, setLoading] = useState(true);
  const [errorState, setErrorState] = useState({ status: null, message: '' });
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    let active = true;

    Promise.resolve()
      .then(() => {
        if (!active) return null;
        setLoading(true);
        setErrorState({ status: null, message: '' });
        return api.get(`/talents/${id}/portfolio/public`);
      })
      .then((res) => {
        if (active && res) {
          setPortfolio(res.data);
        }
      })
      .catch((error) => {
        if (!active) return;
        const status = error?.response?.status || 500;
        const msg =
          status === 403
            ? 'This singer portfolio is set to private.'
            : status === 404
              ? 'Singer portfolio not found.'
              : 'Unable to load this singer portfolio right now.';
        setErrorState({ status, message: msg });
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id]);

  useEffect(() => {
    if (!portfolio) {
      document.title = 'UDAAN — Singer Portfolio';
      return;
    }
    const styleLabel = portfolio.vocalStyle || portfolio.talentName || 'Singer';
    document.title = `${portfolio.creatorName} — ${styleLabel} | UDAAN`;

    let metaDesc = document.querySelector('meta[name="description"]');
    if (!metaDesc) {
      metaDesc = document.createElement('meta');
      metaDesc.name = 'description';
      document.head.appendChild(metaDesc);
    }
    metaDesc.content =
      portfolio.headline ||
      portfolio.about ||
      `${portfolio.creatorName} singing portfolio on UDAAN.`;
  }, [portfolio]);

  const genres = useMemo(
    () => parseCommaList(portfolio?.genres || portfolio?.category),
    [portfolio]
  );
  const languages = useMemo(() => parseCommaList(portfolio?.languages), [portfolio]);
  const audioItems = useMemo(
    () => (portfolio?.media || []).filter((item) => item.mediaType === 'AUDIO'),
    [portfolio]
  );
  const videoItems = useMemo(
    () => (portfolio?.media || []).filter((item) => item.mediaType === 'VIDEO'),
    [portfolio]
  );

  const handleCopyLink = async () => {
    try {
      await navigator.clipboard.writeText(window.location.href);
      setCopied(true);
      setTimeout(() => setCopied(false), 2500);
    } catch {
      setCopied(false);
    }
  };

  const discoverPath = user
    ? user.role === 'ORGANIZER'
      ? '/organizer/discover'
      : '/singer/discover'
    : '/';

  const portalHomePath = user
    ? user.role === 'ORGANIZER'
      ? '/organizer/dashboard'
      : '/singer/dashboard'
    : '/';

  const isPublicPortfolio = portfolio ? portfolio.portfolioPublic !== false : true;
  const aboutText = portfolio?.about || portfolio?.description || '';

  return (
    <div className="public-portfolio-page">
      <div className="site-nav-wrap">
        <header className="site-nav">
          <BrandLogo to={portalHomePath} variant="dark" subtitle="Singer Portfolio" />
          <div className="nav-actions">
            {user ? (
              <>
                <Link className="btn btn-ghost btn-sm" to={discoverPath}>
                  <CompassIcon size={15} />
                  <span>Discover Singers</span>
                </Link>
                <Link className="btn btn-primary btn-sm" to={portalHomePath}>
                  <span>My Portal</span>
                </Link>
              </>
            ) : (
              <>
                <Link className="btn btn-ghost btn-sm" to="/auth/singer">
                  Singer Sign in
                </Link>
                <Link className="btn btn-primary btn-sm" to="/auth/organizer">
                  Organizer Portal
                </Link>
              </>
            )}
          </div>
        </header>
      </div>

      <main className="public-portfolio-main">
        {loading ? (
          <div className="empty-state">
            <span className="spinner" />
            <p>Loading singer portfolio...</p>
          </div>
        ) : errorState.message ? (
          <section className="panel public-error-card" role="alert">
            <div className="public-error-icon">
              {errorState.status === 403 ? <ShieldIcon size={30} /> : <AlertCircleIcon size={30} />}
            </div>
            <h1>
              {errorState.status === 403 ? 'Private Portfolio' : 'Portfolio Unavailable'}
            </h1>
            <p className="muted-note">{errorState.message}</p>
            <div className="portal-card-actions" style={{ justifyContent: 'center', marginTop: 18 }}>
              <Link className="btn btn-primary" to={discoverPath}>
                {user ? 'Back to Discover Singers' : 'Go to UDAAN Home'}
              </Link>
            </div>
          </section>
        ) : portfolio ? (
          <div className="public-portfolio-stack">
            {/* Hero */}
            <section className="public-hero-card">
              <div className="public-hero-main">
                <PortfolioAvatar
                  photoUrl={portfolio.photoUrl}
                  name={portfolio.creatorName}
                  isPublic={isPublicPortfolio}
                  className="public-hero-avatar"
                  fallbackClassName="public-hero-avatar-fallback"
                />
                <div className="public-hero-info">
                  <div className="public-hero-badges">
                    {!isPublicPortfolio && (
                      <span className="pill">
                        <ShieldIcon size={12} />
                        Private Preview (Owner Only)
                      </span>
                    )}
                    {portfolio.experienceLevel && (
                      <span className="stage-pill">
                        <MicIcon size={12} />
                        {getExperienceLabel(portfolio.experienceLevel)}
                      </span>
                    )}
                    <span className="availability-pill">
                      <CheckCircleIcon size={12} />
                      {getAvailabilityLabel(portfolio.availability)}
                    </span>
                  </div>

                  <h1>{portfolio.creatorName}</h1>
                  <p className="public-vocal-style">
                    {portfolio.vocalStyle || portfolio.talentName}
                  </p>
                  {portfolio.headline && (
                    <p className="public-headline">{portfolio.headline}</p>
                  )}

                  <div className="public-hero-meta">
                    {portfolio.city && (
                      <span>
                        <MapPinIcon size={15} />
                        {portfolio.city}
                      </span>
                    )}
                    {languages.length > 0 && (
                      <span>
                        <GlobeIcon size={15} />
                        {languages.join(', ')}
                      </span>
                    )}
                  </div>
                </div>
              </div>

              <div className="public-hero-actions">
                <button
                  type="button"
                  className="btn btn-ghost btn-sm"
                  onClick={handleCopyLink}
                >
                  <ShareIcon size={15} />
                  <span>{copied ? 'Link Copied!' : 'Share Portfolio'}</span>
                </button>

                {user?.role === 'ORGANIZER' ? (
                  <Link className="btn btn-warm btn-sm" to="/organizer/opportunities/post">
                    <BriefcaseIcon size={15} />
                    <span>Invite via Opportunity</span>
                  </Link>
                ) : !user ? (
                  <Link className="btn btn-warm btn-sm" to="/auth/organizer">
                    <BriefcaseIcon size={15} />
                    <span>Connect as Organizer</span>
                  </Link>
                ) : null}
              </div>
            </section>

            {/* About + Genres & Languages */}
            <div className="public-two-col">
              {aboutText && (
                <section className="panel">
                  <p className="eyebrow">
                    <MicIcon size={13} /> About the Singer
                  </p>
                  <h2>Musical Identity</h2>
                  <p className="public-prose">{aboutText}</p>
                </section>
              )}

              {(genres.length > 0 || languages.length > 0) && (
                <section className="panel">
                  <p className="eyebrow">
                    <MusicNoteIcon size={13} /> Repertoire
                  </p>
                  <h2>Genres &amp; Languages</h2>

                  {genres.length > 0 && (
                    <div className="public-tag-group">
                      <span className="public-tag-label">Singing Genres</span>
                      <div className="genre-chips">
                        {genres.map((genre) => (
                          <span key={genre} className="pill">
                            {genre}
                          </span>
                        ))}
                      </div>
                    </div>
                  )}

                  {languages.length > 0 && (
                    <div className="public-tag-group" style={{ marginTop: 16 }}>
                      <span className="public-tag-label">Languages Sung</span>
                      <div className="genre-chips">
                        {languages.map((lang) => (
                          <span key={lang} className="lang-pill">
                            {lang}
                          </span>
                        ))}
                      </div>
                    </div>
                  )}
                </section>
              )}
            </div>

            {/* Audio Recordings */}
            {audioItems.length > 0 && (
              <section className="panel">
                <div className="panel-header-inline">
                  <div>
                    <p className="eyebrow">
                      <HeadphonesIcon size={13} /> Vocal Samples
                    </p>
                    <h2>Audio Recordings</h2>
                  </div>
                  <span className="pill">{audioItems.length} Tracks</span>
                </div>

                <div className="portfolio-media-list">
                  {audioItems.map((item) => (
                    <article
                      key={item.id}
                      className={`portfolio-media-item ${item.featured ? 'is-featured' : ''}`}
                    >
                      <div className="media-badges-row">
                        {item.featured && (
                          <span className="pill featured-pill">
                            <StarIcon size={12} filled />
                            Featured Recording
                          </span>
                        )}
                      </div>
                      <h3>{item.title}</h3>
                      {item.description && <p className="media-item-desc">{item.description}</p>}
                      <PortfolioAudioPlayer item={item} isPublic={isPublicPortfolio} />
                    </article>
                  ))}
                </div>
              </section>
            )}

            {/* Video Performances */}
            {videoItems.length > 0 && (
              <section className="panel">
                <div className="panel-header-inline">
                  <div>
                    <p className="eyebrow">
                      <VideoIcon size={13} /> Stage &amp; Studio Clips
                    </p>
                    <h2>Video Performances</h2>
                  </div>
                  <span className="pill">{videoItems.length} Videos</span>
                </div>

                <div className="public-video-grid">
                  {videoItems.map((item) => (
                    <article
                      key={item.id}
                      className={`portfolio-media-item ${item.featured ? 'is-featured' : ''}`}
                    >
                      <div className="media-badges-row">
                        {item.featured && (
                          <span className="pill featured-pill">
                            <StarIcon size={12} filled />
                            Featured Performance
                          </span>
                        )}
                      </div>
                      <h3>{item.title}</h3>
                      {item.description && <p className="media-item-desc">{item.description}</p>}
                      <PortfolioVideoPlayer item={item} isPublic={isPublicPortfolio} />
                    </article>
                  ))}
                </div>
              </section>
            )}

            {/* Experience & Achievements */}
            {(portfolio.experienceSummary || portfolio.achievement) && (
              <section className="panel">
                <p className="eyebrow">
                  <AwardIcon size={13} /> Milestones
                </p>
                <h2>Experience &amp; Achievements</h2>

                {portfolio.experienceSummary && (
                  <p className="public-prose" style={{ marginBottom: portfolio.achievement ? 16 : 0 }}>
                    {portfolio.experienceSummary}
                  </p>
                )}

                {portfolio.achievement && (
                  <div className="achievement-callout">
                    <AwardIcon size={17} />
                    <span>
                      <strong>Honors &amp; Achievements:</strong> {portfolio.achievement}
                    </span>
                  </div>
                )}
              </section>
            )}
          </div>
        ) : null}
      </main>
    </div>
  );
}

export default PublicSingerPortfolio;
