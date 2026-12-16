import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { getApiErrorInfo } from '../utils/opportunityHelpers';
import {
  AVAILABILITY_OPTIONS,
  EXPERIENCE_LEVELS,
  SINGING_GENRE_OPTIONS,
  SINGING_LANGUAGE_OPTIONS,
  joinCommaList,
  parseCommaList,
  validatePhotoFile
} from '../utils/portfolioHelpers';
import { PortfolioAvatar } from '../components/PortfolioMediaPlayer';
import PortfolioMediaSection from '../components/PortfolioMediaSection';
import {
  AlertCircleIcon,
  AwardIcon,
  CheckCircleIcon,
  ExternalLinkIcon,
  EyeIcon,
  EyeOffIcon,
  HeadphonesIcon,
  ImageIcon,
  MicIcon,
  PlusIcon,
  TrashIcon,
  UploadIcon
} from '../components/Icons';

const BLANK_PORTFOLIO_FORM = {
  city: '',
  headline: '',
  vocalStyle: '',
  experienceLevel: 'EMERGING',
  availability: 'AVAILABLE',
  about: '',
  genres: '',
  languages: '',
  experienceSummary: '',
  achievement: '',
  portfolioPublic: true
};

function mapPortfolioToForm(portfolio) {
  return {
    city: portfolio.city || '',
    headline: portfolio.headline || '',
    vocalStyle: portfolio.vocalStyle || portfolio.talentName || '',
    experienceLevel: portfolio.experienceLevel || 'EMERGING',
    availability: portfolio.availability || 'AVAILABLE',
    about: portfolio.about || portfolio.description || '',
    genres: portfolio.genres || portfolio.category || '',
    languages: portfolio.languages || '',
    experienceSummary: portfolio.experienceSummary || '',
    achievement: portfolio.achievement || '',
    portfolioPublic: portfolio.portfolioPublic !== false
  };
}

function SingerPortfolio() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const [profiles, setProfiles] = useState([]);
  const [activeTalentId, setActiveTalentId] = useState(null);
  const [portfolio, setPortfolio] = useState(null);
  const [form, setForm] = useState(BLANK_PORTFOLIO_FORM);
  const [savedSnapshot, setSavedSnapshot] = useState(JSON.stringify(BLANK_PORTFOLIO_FORM));

  const [customGenre, setCustomGenre] = useState('');
  const [customLanguage, setCustomLanguage] = useState('');

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [photoBusy, setPhotoBusy] = useState(false);
  const [visibilityBusy, setVisibilityBusy] = useState(false);
  const [feedback, setFeedback] = useState({ text: '', error: false });

  const isDirty = useMemo(
    () => Boolean(portfolio) && JSON.stringify(form) !== savedSnapshot,
    [portfolio, form, savedSnapshot]
  );

  useEffect(() => {
    if (!isDirty) return undefined;
    const handleBeforeUnload = (event) => {
      event.preventDefault();
      event.returnValue = '';
    };
    window.addEventListener('beforeunload', handleBeforeUnload);
    return () => window.removeEventListener('beforeunload', handleBeforeUnload);
  }, [isDirty]);

  const handleUnauthorized = useCallback(() => {
    logout();
    navigate('/auth/singer', { replace: true });
  }, [logout, navigate]);

  const loadPortfolioDetails = useCallback(
    async (talentId) => {
      try {
        const { data } = await api.get(`/talents/${talentId}/portfolio`);
        setPortfolio(data);
        const mapped = mapPortfolioToForm(data);
        setForm(mapped);
        setSavedSnapshot(JSON.stringify(mapped));
      } catch (error) {
        const { isUnauthorized, message } = getApiErrorInfo(
          error,
          'Could not load portfolio details.'
        );
        setFeedback({ text: message, error: true });
        if (isUnauthorized) handleUnauthorized();
      }
    },
    [handleUnauthorized]
  );

  useEffect(() => {
    api
      .get('/talents/my')
      .then(async ({ data }) => {
        const list = Array.isArray(data) ? data : [];
        setProfiles(list);
        if (list.length > 0) {
          const firstId = list[0].id;
          setActiveTalentId(firstId);
          await loadPortfolioDetails(firstId);
        }
      })
      .catch((error) => {
        const { isUnauthorized, message } = getApiErrorInfo(
          error,
          'Could not load your singing profiles.'
        );
        setFeedback({ text: message, error: true });
        if (isUnauthorized) handleUnauthorized();
      })
      .finally(() => setLoading(false));
  }, [handleUnauthorized, loadPortfolioDetails]);

  const handleSelectProfile = async (nextId) => {
    if (isDirty && !window.confirm('You have unsaved portfolio changes. Switch profiles anyway?')) {
      return;
    }
    setActiveTalentId(nextId);
    setFeedback({ text: '', error: false });
    await loadPortfolioDetails(nextId);
  };

  const handleSavePortfolio = async (event) => {
    event.preventDefault();
    if (!activeTalentId || saving) return;

    if (!form.vocalStyle.trim()) {
      setFeedback({ text: 'Vocal style is required.', error: true });
      return;
    }
    if (!form.genres.trim()) {
      setFeedback({ text: 'Please select or enter at least one singing genre.', error: true });
      return;
    }
    if (!form.about.trim()) {
      setFeedback({ text: 'Please write a short About Me description.', error: true });
      return;
    }

    setSaving(true);
    setFeedback({ text: '', error: false });

    try {
      const { data } = await api.put(`/talents/${activeTalentId}/portfolio`, {
        vocalStyle: form.vocalStyle.trim(),
        talentName: form.vocalStyle.trim(),
        genres: form.genres.trim(),
        about: form.about.trim(),
        city: form.city.trim(),
        headline: form.headline.trim(),
        languages: form.languages.trim(),
        experienceLevel: form.experienceLevel,
        experienceSummary: form.experienceSummary.trim(),
        achievement: form.achievement.trim(),
        availability: form.availability,
        portfolioPublic: form.portfolioPublic
      });
      setPortfolio(data);
      const mapped = mapPortfolioToForm(data);
      setForm(mapped);
      setSavedSnapshot(JSON.stringify(mapped));
      setFeedback({ text: 'Singer portfolio saved successfully.', error: false });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not save portfolio changes.'
      );
      setFeedback({ text: message, error: true });
      if (isUnauthorized) handleUnauthorized();
    } finally {
      setSaving(false);
    }
  };

  const handleVisibilityToggle = async (nextPublic) => {
    if (!activeTalentId || visibilityBusy) return;
    setVisibilityBusy(true);
    setFeedback({ text: '', error: false });
    try {
      const { data } = await api.put(`/talents/${activeTalentId}/portfolio/visibility`, {
        portfolioPublic: nextPublic
      });
      setPortfolio(data);
      setForm((prev) => ({ ...prev, portfolioPublic: data.portfolioPublic }));
      setSavedSnapshot((prev) => {
        const parsed = JSON.parse(prev);
        return JSON.stringify({ ...parsed, portfolioPublic: data.portfolioPublic });
      });
      setFeedback({
        text: data.portfolioPublic
          ? 'Your portfolio is now Public and discoverable by visitors and organizers.'
          : 'Your portfolio is now Private and hidden from Discover Singers and public links.',
        error: false
      });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not update portfolio visibility.'
      );
      setFeedback({ text: message, error: true });
      if (isUnauthorized) handleUnauthorized();
    } finally {
      setVisibilityBusy(false);
    }
  };

  const handlePhotoUpload = async (event) => {
    const file = event.target.files?.[0];
    if (!file || !activeTalentId) return;

    const validationError = validatePhotoFile(file);
    if (validationError) {
      setFeedback({ text: validationError, error: true });
      event.target.value = '';
      return;
    }

    const formData = new FormData();
    formData.append('file', file);
    setPhotoBusy(true);
    setFeedback({ text: '', error: false });

    try {
      const { data } = await api.post(`/talents/${activeTalentId}/portfolio/photo`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      });
      setPortfolio(data);
      setFeedback({ text: 'Profile photo updated.', error: false });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not upload profile photo.'
      );
      setFeedback({ text: message, error: true });
      if (isUnauthorized) handleUnauthorized();
    } finally {
      setPhotoBusy(false);
      event.target.value = '';
    }
  };

  const handlePhotoDelete = async () => {
    if (!activeTalentId || photoBusy) return;
    if (!window.confirm('Remove your portfolio profile photo?')) return;

    setPhotoBusy(true);
    setFeedback({ text: '', error: false });
    try {
      const { data } = await api.delete(`/talents/${activeTalentId}/portfolio/photo`);
      setPortfolio(data);
      setFeedback({ text: 'Profile photo removed.', error: false });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not remove profile photo.'
      );
      setFeedback({ text: message, error: true });
      if (isUnauthorized) handleUnauthorized();
    } finally {
      setPhotoBusy(false);
    }
  };

  const toggleToken = (fieldKey, token) => {
    const current = parseCommaList(form[fieldKey]);
    const exists = current.some((item) => item.toLowerCase() === token.toLowerCase());
    const next = exists
      ? current.filter((item) => item.toLowerCase() !== token.toLowerCase())
      : [...current, token];
    setForm((prev) => ({ ...prev, [fieldKey]: joinCommaList(next) }));
  };

  const addCustomToken = (fieldKey, rawValue, resetInput) => {
    const trimmed = rawValue.trim();
    if (!trimmed) return;
    const current = parseCommaList(form[fieldKey]);
    setForm((prev) => ({ ...prev, [fieldKey]: joinCommaList([...current, trimmed]) }));
    resetInput('');
  };

  const selectedGenres = parseCommaList(form.genres);
  const selectedLanguages = parseCommaList(form.languages);

  const audioItems = useMemo(
    () => (portfolio?.media || []).filter((item) => item.mediaType === 'AUDIO'),
    [portfolio]
  );
  const videoItems = useMemo(
    () => (portfolio?.media || []).filter((item) => item.mediaType === 'VIDEO'),
    [portfolio]
  );

  return (
    <div className="page-content">
      <div className="page-header">
        <div>
          <p className="eyebrow">
            <HeadphonesIcon size={13} />
            Professional Singer Portfolio
          </p>
          <h1>My Portfolio</h1>
          <p>
            Manage your singer bio, vocal genres, languages, audio recordings, video performances,
            and visibility.
          </p>
        </div>

        {portfolio && (
          <div className="portfolio-header-actions">
            {isDirty && <span className="unsaved-pill">Unsaved changes</span>}
            <Link className="btn btn-ghost" to={`/singers/${portfolio.id}`}>
              <ExternalLinkIcon size={15} />
              <span>Preview Public Portfolio</span>
            </Link>
          </div>
        )}
      </div>

      {feedback.text && (
        <div className={feedback.error ? 'form-error' : 'form-success'} role="alert">
          {feedback.error ? <AlertCircleIcon size={17} /> : <CheckCircleIcon size={17} />}
          <span>{feedback.text}</span>
        </div>
      )}

      {loading ? (
        <div className="empty-state">
          <span className="spinner" />
          <p>Loading your singer portfolio...</p>
        </div>
      ) : profiles.length === 0 ? (
        <div className="empty-state">
          <MicIcon size={30} />
          <h3>Create your singing profile first</h3>
          <p>
            Your portfolio builds directly on your Singing Profile. Add your singing style and
            genre first to unlock audio, video, and public portfolio features.
          </p>
          <Link className="btn btn-primary" to="/singer/profile" style={{ marginTop: 10 }}>
            <PlusIcon size={16} />
            <span>Create Singing Profile</span>
          </Link>
        </div>
      ) : (
        <div className="portfolio-manager-stack">
          {profiles.length > 1 && (
            <section className="panel portfolio-selector-bar">
              <div className="field" style={{ marginBottom: 0 }}>
                <label htmlFor="portfolio-profile-select">Select singing profile to edit</label>
                <select
                  id="portfolio-profile-select"
                  value={activeTalentId || ''}
                  onChange={(e) => handleSelectProfile(Number(e.target.value))}
                >
                  {profiles.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.talentName} ({p.category})
                    </option>
                  ))}
                </select>
              </div>
            </section>
          )}

          {portfolio && (
            <>
              <form onSubmit={handleSavePortfolio} className="portfolio-manager-stack">
                {/* Section 1: Profile Information */}
                <section className="panel portfolio-section">
                  <div className="panel-header-inline">
                    <div>
                      <p className="eyebrow">Section 1</p>
                      <h2>Profile Information</h2>
                    </div>
                    <span className="pill">{user?.fullName}</span>
                  </div>

                  <div className="portfolio-photo-row">
                    <PortfolioAvatar
                      photoUrl={portfolio.photoUrl}
                      name={portfolio.creatorName}
                      isPublic={portfolio.portfolioPublic}
                      className="portfolio-photo-preview"
                      fallbackClassName="portfolio-photo-fallback"
                    />
                    <div className="portfolio-photo-controls">
                      <h3>
                        <ImageIcon size={15} /> Profile Photo
                      </h3>
                      <p className="muted-note">
                        JPG, PNG, or WebP up to 5 MB. Shown on Discover Singers and your public
                        portfolio.
                      </p>
                      <div className="portal-card-actions">
                        <label className="btn btn-soft btn-sm" htmlFor="portfolio-photo-input">
                          <UploadIcon size={14} />
                          <span>{photoBusy ? 'Uploading...' : 'Upload photo'}</span>
                        </label>
                        <input
                          id="portfolio-photo-input"
                          type="file"
                          accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
                          onChange={handlePhotoUpload}
                          disabled={photoBusy}
                          style={{ display: 'none' }}
                        />
                        {portfolio.hasPhoto && (
                          <button
                            type="button"
                            className="text-btn danger"
                            onClick={handlePhotoDelete}
                            disabled={photoBusy}
                          >
                            <TrashIcon size={14} />
                            <span>Remove photo</span>
                          </button>
                        )}
                      </div>
                    </div>
                  </div>

                  <div className="form-two-col">
                    <div className="field">
                      <label htmlFor="pf-vocalStyle">Vocal style / primary title</label>
                      <input
                        id="pf-vocalStyle"
                        type="text"
                        maxLength={255}
                        value={form.vocalStyle}
                        onChange={(e) => setForm((prev) => ({ ...prev, vocalStyle: e.target.value }))}
                        placeholder="e.g. Hindustani Classical & Playback Vocalist"
                        required
                      />
                    </div>

                    <div className="field">
                      <label htmlFor="pf-city">City / location</label>
                      <input
                        id="pf-city"
                        type="text"
                        maxLength={120}
                        value={form.city}
                        onChange={(e) => setForm((prev) => ({ ...prev, city: e.target.value }))}
                        placeholder="e.g. Mumbai, Maharashtra"
                      />
                    </div>
                  </div>

                  <div className="field">
                    <label htmlFor="pf-headline">Short professional introduction</label>
                    <input
                      id="pf-headline"
                      type="text"
                      maxLength={300}
                      value={form.headline}
                      onChange={(e) => setForm((prev) => ({ ...prev, headline: e.target.value }))}
                      placeholder="e.g. Trained classical & studio vocalist available for playback, live shows, and ensembles"
                    />
                  </div>

                  <div className="form-two-col">
                    <div className="field">
                      <label htmlFor="pf-experienceLevel">Experience level</label>
                      <select
                        id="pf-experienceLevel"
                        value={form.experienceLevel}
                        onChange={(e) =>
                          setForm((prev) => ({ ...prev, experienceLevel: e.target.value }))
                        }
                      >
                        {EXPERIENCE_LEVELS.map((opt) => (
                          <option key={opt.value} value={opt.value}>
                            {opt.label}
                          </option>
                        ))}
                      </select>
                    </div>

                    <div className="field">
                      <label htmlFor="pf-availability">Availability for opportunities</label>
                      <select
                        id="pf-availability"
                        value={form.availability}
                        onChange={(e) =>
                          setForm((prev) => ({ ...prev, availability: e.target.value }))
                        }
                      >
                        {AVAILABILITY_OPTIONS.map((opt) => (
                          <option key={opt.value} value={opt.value}>
                            {opt.label}
                          </option>
                        ))}
                      </select>
                    </div>
                  </div>
                </section>

                {/* Section 2: About Me */}
                <section className="panel portfolio-section">
                  <p className="eyebrow">Section 2</p>
                  <h2>About Me</h2>
                  <p className="form-subtitle">
                    Tell organizers and listeners about your vocal journey, training, and musical
                    influences.
                  </p>
                  <div className="field" style={{ marginBottom: 0 }}>
                    <label htmlFor="pf-about">About your singing</label>
                    <textarea
                      id="pf-about"
                      maxLength={3000}
                      value={form.about}
                      onChange={(e) => setForm((prev) => ({ ...prev, about: e.target.value }))}
                      placeholder="Share your vocal range, guru/academy training, preferred styles, and performance strengths..."
                      style={{ minHeight: 130 }}
                      required
                    />
                  </div>
                </section>

                {/* Section 3: Singing Genres and Languages */}
                <section className="panel portfolio-section">
                  <p className="eyebrow">Section 3</p>
                  <h2>Singing Genres &amp; Languages</h2>
                  <p className="form-subtitle">
                    Select genres and languages you perform so organizers can match your voice.
                  </p>

                  <div className="field">
                    <label htmlFor="pf-genres">Singing genres</label>
                    <div className="genre-chips">
                      {SINGING_GENRE_OPTIONS.map((genre) => {
                        const active = selectedGenres.some(
                          (g) => g.toLowerCase() === genre.toLowerCase()
                        );
                        return (
                          <button
                            key={genre}
                            type="button"
                            className={`genre-chip ${active ? 'active' : ''}`}
                            onClick={() => toggleToken('genres', genre)}
                          >
                            {genre}
                          </button>
                        );
                      })}
                    </div>
                    <div className="inline-add-row">
                      <input
                        id="pf-genres"
                        type="text"
                        maxLength={500}
                        value={form.genres}
                        onChange={(e) => setForm((prev) => ({ ...prev, genres: e.target.value }))}
                        placeholder="Comma-separated genres (e.g. Classical, Bollywood, Ghazal)"
                        required
                      />
                      <div className="inline-custom-add">
                        <input
                          type="text"
                          value={customGenre}
                          onChange={(e) => setCustomGenre(e.target.value)}
                          placeholder="Add custom genre"
                          aria-label="Add custom singing genre"
                        />
                        <button
                          type="button"
                          className="btn btn-ghost btn-sm"
                          onClick={() => addCustomToken('genres', customGenre, setCustomGenre)}
                        >
                          Add
                        </button>
                      </div>
                    </div>
                  </div>

                  <div className="field" style={{ marginBottom: 0 }}>
                    <label htmlFor="pf-languages">Languages sung</label>
                    <div className="genre-chips">
                      {SINGING_LANGUAGE_OPTIONS.map((lang) => {
                        const active = selectedLanguages.some(
                          (l) => l.toLowerCase() === lang.toLowerCase()
                        );
                        return (
                          <button
                            key={lang}
                            type="button"
                            className={`genre-chip ${active ? 'active' : ''}`}
                            onClick={() => toggleToken('languages', lang)}
                          >
                            {lang}
                          </button>
                        );
                      })}
                    </div>
                    <div className="inline-add-row">
                      <input
                        id="pf-languages"
                        type="text"
                        maxLength={500}
                        value={form.languages}
                        onChange={(e) =>
                          setForm((prev) => ({ ...prev, languages: e.target.value }))
                        }
                        placeholder="Comma-separated languages (e.g. Hindi, English, Punjabi)"
                      />
                      <div className="inline-custom-add">
                        <input
                          type="text"
                          value={customLanguage}
                          onChange={(e) => setCustomLanguage(e.target.value)}
                          placeholder="Add custom language"
                          aria-label="Add custom language"
                        />
                        <button
                          type="button"
                          className="btn btn-ghost btn-sm"
                          onClick={() =>
                            addCustomToken('languages', customLanguage, setCustomLanguage)
                          }
                        >
                          Add
                        </button>
                      </div>
                    </div>
                  </div>
                </section>

                {/* Section 4: Experience & Achievements */}
                <section className="panel portfolio-section">
                  <p className="eyebrow">
                    <AwardIcon size={13} /> Section 4
                  </p>
                  <h2>Experience &amp; Achievements</h2>
                  <p className="form-subtitle">
                    Highlight live concerts, studio sessions, vocal competitions, and honors.
                  </p>

                  <div className="field">
                    <label htmlFor="pf-experienceSummary">
                      Singing experience &amp; performance history
                    </label>
                    <textarea
                      id="pf-experienceSummary"
                      maxLength={2000}
                      value={form.experienceSummary}
                      onChange={(e) =>
                        setForm((prev) => ({ ...prev, experienceSummary: e.target.value }))
                      }
                      placeholder="e.g. 5+ years of classical training under Pt. X; 20+ college & city concert performances..."
                    />
                  </div>

                  <div className="field" style={{ marginBottom: 0 }}>
                    <label htmlFor="pf-achievement">Achievements &amp; awards (optional)</label>
                    <input
                      id="pf-achievement"
                      type="text"
                      maxLength={500}
                      value={form.achievement}
                      onChange={(e) =>
                        setForm((prev) => ({ ...prev, achievement: e.target.value }))
                      }
                      placeholder="e.g. Winner — State Classical Vocal Youth Festival 2025"
                    />
                  </div>
                </section>

                {/* Save Action Bar */}
                <div className="portfolio-save-bar">
                  <span className="muted-note">
                    {isDirty
                      ? 'You have unsaved profile changes.'
                      : 'All profile text sections are saved.'}
                  </span>
                  <button type="submit" className="btn btn-primary" disabled={saving}>
                    {saving ? 'Saving portfolio...' : 'Save Portfolio Details'}
                  </button>
                </div>
              </form>

              {/* Section 5: Audio Recordings */}
              <PortfolioMediaSection
                talentId={portfolio.id}
                mediaType="AUDIO"
                isPublic={portfolio.portfolioPublic}
                items={audioItems}
                onMediaChanged={() => loadPortfolioDetails(portfolio.id)}
                onUnauthorized={handleUnauthorized}
              />

              {/* Section 6: Video Performances */}
              <PortfolioMediaSection
                talentId={portfolio.id}
                mediaType="VIDEO"
                isPublic={portfolio.portfolioPublic}
                items={videoItems}
                onMediaChanged={() => loadPortfolioDetails(portfolio.id)}
                onUnauthorized={handleUnauthorized}
              />

              {/* Section 7 & 8: Portfolio Visibility & Public Preview */}
              <section className="panel portfolio-section">
                <div className="panel-header-inline">
                  <div>
                    <p className="eyebrow">Sections 7 &amp; 8</p>
                    <h2>Portfolio Visibility &amp; Public Preview</h2>
                  </div>
                  <span
                    className={`status-badge ${
                      portfolio.portfolioPublic ? 'status-accepted' : 'status-withdrawn'
                    }`}
                  >
                    {portfolio.portfolioPublic ? <EyeIcon size={12} /> : <EyeOffIcon size={12} />}
                    {portfolio.portfolioPublic ? 'Public Portfolio' : 'Private Portfolio'}
                  </span>
                </div>

                <p className="form-subtitle">
                  Control whether visitors and organizers can discover your portfolio and play your
                  recordings. Private portfolios return access denied to everyone except you.
                </p>

                <div className="visibility-actions-row">
                  <div className="portal-card-actions">
                    <button
                      type="button"
                      className={`btn btn-sm ${
                        portfolio.portfolioPublic ? 'btn-primary' : 'btn-ghost'
                      }`}
                      disabled={visibilityBusy || portfolio.portfolioPublic}
                      onClick={() => handleVisibilityToggle(true)}
                    >
                      <EyeIcon size={15} />
                      <span>Make Public</span>
                    </button>
                    <button
                      type="button"
                      className={`btn btn-sm ${
                        !portfolio.portfolioPublic ? 'btn-primary' : 'btn-ghost'
                      }`}
                      disabled={visibilityBusy || !portfolio.portfolioPublic}
                      onClick={() => handleVisibilityToggle(false)}
                    >
                      <EyeOffIcon size={15} />
                      <span>Make Private</span>
                    </button>
                  </div>

                  <Link className="btn btn-soft btn-sm" to={`/singers/${portfolio.id}`}>
                    <ExternalLinkIcon size={15} />
                    <span>Preview Public Portfolio</span>
                  </Link>
                </div>
              </section>
            </>
          )}
        </div>
      )}
    </div>
  );
}

export default SingerPortfolio;
