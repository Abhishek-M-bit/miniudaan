import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import TalentDetailsModal from '../components/TalentDetailsModal';
import { PortfolioAvatar } from '../components/PortfolioMediaPlayer';
import { getApiErrorInfo } from '../utils/opportunityHelpers';
import {
  AVAILABILITY_OPTIONS,
  EXPERIENCE_LEVELS,
  getAvailabilityLabel,
  getExperienceLabel,
  parseCommaList
} from '../utils/portfolioHelpers';
import {
  AlertCircleIcon,
  ArrowRightIcon,
  AwardIcon,
  CompassIcon,
  ExternalLinkIcon,
  GlobeIcon,
  HeadphonesIcon,
  MapPinIcon,
  MicIcon,
  MusicNoteIcon,
  PlusIcon,
  SearchIcon,
  VideoIcon
} from '../components/Icons';

function TalentDiscovery() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const [talents, setTalents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState('');

  const [searchQuery, setSearchQuery] = useState('');
  const [selectedGenre, setSelectedGenre] = useState('');
  const [selectedLanguage, setSelectedLanguage] = useState('');
  const [selectedLocation, setSelectedLocation] = useState('');
  const [selectedExperience, setSelectedExperience] = useState('');
  const [selectedAvailability, setSelectedAvailability] = useState('');
  const [selectedTalent, setSelectedTalent] = useState(null);

  const isSinger = user?.role !== 'ORGANIZER';

  const loadTalents = useCallback(() => {
    return api
      .get('/talents')
      .then(({ data }) => {
        setTalents(Array.isArray(data) ? data : []);
        setErrorMessage('');
      })
      .catch((error) => {
        const { isUnauthorized, message } = getApiErrorInfo(
          error,
          'Could not load singers right now.'
        );
        setErrorMessage(message);
        if (isUnauthorized) {
          logout();
          navigate('/auth', { replace: true });
        }
      })
      .finally(() => {
        setLoading(false);
      });
  }, [logout, navigate]);

  useEffect(() => {
    loadTalents();
  }, [loadTalents]);

  const genres = useMemo(() => {
    const unique = new Set();
    talents.forEach((item) => {
      parseCommaList(item.genres || item.category).forEach((g) => unique.add(g));
    });
    return Array.from(unique).sort((a, b) => a.localeCompare(b));
  }, [talents]);

  const languages = useMemo(() => {
    const unique = new Set();
    talents.forEach((item) => {
      parseCommaList(item.languages).forEach((l) => unique.add(l));
    });
    return Array.from(unique).sort((a, b) => a.localeCompare(b));
  }, [talents]);

  const locations = useMemo(() => {
    const unique = new Set(talents.map((item) => item.city?.trim()).filter(Boolean));
    return Array.from(unique).sort((a, b) => a.localeCompare(b));
  }, [talents]);

  const filteredTalents = useMemo(() => {
    const query = searchQuery.trim().toLowerCase();
    return talents.filter((item) => {
      const itemGenres = parseCommaList(item.genres || item.category);
      const itemLanguages = parseCommaList(item.languages);

      const matchesSearch =
        !query ||
        item.creatorName?.toLowerCase().includes(query) ||
        item.vocalStyle?.toLowerCase().includes(query) ||
        item.talentName?.toLowerCase().includes(query) ||
        item.headline?.toLowerCase().includes(query) ||
        item.genres?.toLowerCase().includes(query) ||
        item.category?.toLowerCase().includes(query) ||
        item.languages?.toLowerCase().includes(query) ||
        item.city?.toLowerCase().includes(query) ||
        item.description?.toLowerCase().includes(query);

      const matchesGenre =
        !selectedGenre ||
        itemGenres.some((g) => g.toLowerCase() === selectedGenre.toLowerCase());

      const matchesLanguage =
        !selectedLanguage ||
        itemLanguages.some((l) => l.toLowerCase() === selectedLanguage.toLowerCase());

      const matchesLocation =
        !selectedLocation ||
        item.city?.trim().toLowerCase() === selectedLocation.toLowerCase();

      const matchesExperience =
        !selectedExperience || item.experienceLevel === selectedExperience;

      const matchesAvailability =
        !selectedAvailability || item.availability === selectedAvailability;

      return (
        matchesSearch &&
        matchesGenre &&
        matchesLanguage &&
        matchesLocation &&
        matchesExperience &&
        matchesAvailability
      );
    });
  }, [
    talents,
    searchQuery,
    selectedGenre,
    selectedLanguage,
    selectedLocation,
    selectedExperience,
    selectedAvailability
  ]);

  const hasActiveFilters = Boolean(
    searchQuery.trim() ||
      selectedGenre ||
      selectedLanguage ||
      selectedLocation ||
      selectedExperience ||
      selectedAvailability
  );

  const clearFilters = () => {
    setSearchQuery('');
    setSelectedGenre('');
    setSelectedLanguage('');
    setSelectedLocation('');
    setSelectedExperience('');
    setSelectedAvailability('');
  };

  return (
    <div className="page-content">
      <div className="page-header">
        <div>
          <p className="eyebrow">
            <CompassIcon size={13} />
            Singer Directory
          </p>
          <h1>Discover Singers</h1>
          <p>
            Explore public singer portfolios, vocal styles, genres, languages, and recordings across
            UDAAN.
          </p>
        </div>
        {isSinger && (
          <Link className="btn btn-primary" to="/singer/portfolio">
            <PlusIcon size={16} />
            <span>Manage My Portfolio</span>
          </Link>
        )}
      </div>

      {errorMessage && (
        <div className="form-error" role="alert">
          <AlertCircleIcon size={17} />
          <span>{errorMessage}</span>
        </div>
      )}

      <section className="panel filter-panel" aria-label="Search and filter singers">
        <div className="field">
          <label htmlFor="talent-search">
            Search by singer name, vocal style, genre, language, or location
          </label>
          <div className="input-with-icon">
            <SearchIcon size={16} />
            <input
              id="talent-search"
              type="search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="e.g. Classical, Playback, Hindi, Mumbai, Ghazal..."
            />
          </div>
        </div>

        <div className="discovery-filter-row">
          <div className="field filter-field">
            <label htmlFor="talent-filter-genre">Genre</label>
            <select
              id="talent-filter-genre"
              value={selectedGenre}
              onChange={(e) => setSelectedGenre(e.target.value)}
            >
              <option value="">All genres</option>
              {genres.map((genre) => (
                <option key={genre} value={genre}>
                  {genre}
                </option>
              ))}
            </select>
          </div>

          <div className="field filter-field">
            <label htmlFor="talent-filter-language">Language</label>
            <select
              id="talent-filter-language"
              value={selectedLanguage}
              onChange={(e) => setSelectedLanguage(e.target.value)}
            >
              <option value="">All languages</option>
              {languages.map((lang) => (
                <option key={lang} value={lang}>
                  {lang}
                </option>
              ))}
            </select>
          </div>

          <div className="field filter-field">
            <label htmlFor="talent-filter-location">Location</label>
            <select
              id="talent-filter-location"
              value={selectedLocation}
              onChange={(e) => setSelectedLocation(e.target.value)}
            >
              <option value="">All locations</option>
              {locations.map((loc) => (
                <option key={loc} value={loc}>
                  {loc}
                </option>
              ))}
            </select>
          </div>

          <div className="field filter-field">
            <label htmlFor="talent-filter-experience">Experience</label>
            <select
              id="talent-filter-experience"
              value={selectedExperience}
              onChange={(e) => setSelectedExperience(e.target.value)}
            >
              <option value="">All levels</option>
              {EXPERIENCE_LEVELS.map((lvl) => (
                <option key={lvl.value} value={lvl.value}>
                  {lvl.label}
                </option>
              ))}
            </select>
          </div>

          <div className="field filter-field">
            <label htmlFor="talent-filter-availability">Availability</label>
            <select
              id="talent-filter-availability"
              value={selectedAvailability}
              onChange={(e) => setSelectedAvailability(e.target.value)}
            >
              <option value="">Any availability</option>
              {AVAILABILITY_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="filter-footer">
          <span className="filter-count">
            {loading
              ? 'Loading singers...'
              : `Showing ${filteredTalents.length} of ${talents.length} ${
                  talents.length === 1 ? 'singer' : 'singers'
                }`}
          </span>
          {hasActiveFilters && (
            <button type="button" className="text-btn" onClick={clearFilters}>
              Clear filters
            </button>
          )}
        </div>
      </section>

      {loading ? (
        <div className="empty-state">
          <span className="spinner" />
          <p>Loading singers...</p>
        </div>
      ) : talents.length === 0 ? (
        <div className="empty-state">
          <MicIcon size={28} />
          <p>
            No public singer portfolios are available yet.
            {isSinger
              ? ' Set your portfolio to Public to showcase your voice!'
              : ' Public singer profiles will appear here.'}
          </p>
          {isSinger && (
            <Link className="btn btn-primary" to="/singer/portfolio" style={{ marginTop: 8 }}>
              Build Your Portfolio
            </Link>
          )}
        </div>
      ) : filteredTalents.length === 0 ? (
        <div className="empty-state">
          <SearchIcon size={26} />
          <p>No singers match your search or selected filters.</p>
          <button
            type="button"
            className="btn btn-ghost"
            onClick={clearFilters}
            style={{ marginTop: 8 }}
          >
            Reset filters
          </button>
        </div>
      ) : (
        <div className="talent-discovery-grid">
          {filteredTalents.map((item) => {
            const itemGenres = parseCommaList(item.genres || item.category);
            const itemLanguages = parseCommaList(item.languages);
            const mediaTotal = (item.audioCount || 0) + (item.videoCount || 0);

            return (
              <article key={item.id} className="item-card talent-discovery-card">
                <div className="item-top">
                  <div className="singer-card-head">
                    <PortfolioAvatar
                      photoUrl={item.photoUrl}
                      name={item.creatorName || item.talentName}
                      isPublic
                      className="singer-avatar-img"
                      fallbackClassName="singer-avatar"
                    />
                    <div>
                      <h3>{item.creatorName || 'UDAAN Singer'}</h3>
                      <p className="talent-creator">
                        {item.vocalStyle || item.talentName}
                      </p>
                    </div>
                  </div>
                  {item.experienceLevel && (
                    <span className="pill">{getExperienceLabel(item.experienceLevel)}</span>
                  )}
                </div>

                {item.headline && <p className="discovery-headline">{item.headline}</p>}

                <p className="talent-card-desc">{item.description}</p>

                <div className="discovery-meta-row">
                  {item.city && (
                    <span className="opportunity-detail-item">
                      <MapPinIcon size={14} />
                      <span>{item.city}</span>
                    </span>
                  )}
                  {itemLanguages.length > 0 && (
                    <span className="opportunity-detail-item">
                      <GlobeIcon size={14} />
                      <span>{itemLanguages.slice(0, 3).join(', ')}</span>
                    </span>
                  )}
                  {item.availability && (
                    <span className="availability-pill">
                      {getAvailabilityLabel(item.availability)}
                    </span>
                  )}
                </div>

                <div className="discovery-tags-row">
                  {itemGenres.slice(0, 4).map((genre) => (
                    <span key={genre} className="pill">
                      <MusicNoteIcon size={11} />
                      {genre}
                    </span>
                  ))}
                  {item.audioCount > 0 && (
                    <span className="lang-pill">
                      <HeadphonesIcon size={11} />
                      {item.audioCount} Audio
                    </span>
                  )}
                  {item.videoCount > 0 && (
                    <span className="lang-pill">
                      <VideoIcon size={11} />
                      {item.videoCount} Video
                    </span>
                  )}
                  {mediaTotal === 0 && null}
                </div>

                {item.achievement && (
                  <div className="achievement-callout">
                    <AwardIcon size={15} />
                    <span>
                      <strong>Achievements:</strong> {item.achievement}
                    </span>
                  </div>
                )}

                <div className="item-actions discovery-card-actions">
                  <Link className="btn btn-primary btn-sm" to={`/singers/${item.id}`}>
                    <span>View Portfolio</span>
                    <ExternalLinkIcon size={14} />
                  </Link>
                  <button
                    type="button"
                    className="text-btn"
                    onClick={() => setSelectedTalent(item)}
                  >
                    <span>Quick Preview</span>
                    <ArrowRightIcon size={14} />
                  </button>
                </div>
              </article>
            );
          })}
        </div>
      )}

      <TalentDetailsModal
        talent={selectedTalent}
        onClose={() => setSelectedTalent(null)}
      />
    </div>
  );
}

export default TalentDiscovery;
