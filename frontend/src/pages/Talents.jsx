import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { getApiErrorInfo } from '../utils/opportunityHelpers';
import {
  AlertCircleIcon,
  AwardIcon,
  CheckCircleIcon,
  EditIcon,
  MicIcon,
  MusicNoteIcon,
  TrashIcon
} from '../components/Icons';

const SINGING_GENRES = [
  'Classical',
  'Bollywood',
  'Playback',
  'Folk',
  'Ghazal',
  'Pop',
  'Rock',
  'Devotional'
];

const initialFormState = {
  talentName: '',
  category: '',
  description: '',
  achievement: ''
};

function Talents() {
  const { logout } = useAuth();
  const navigate = useNavigate();

  const [talents, setTalents] = useState([]);
  const [form, setForm] = useState(initialFormState);
  const [editing, setEditing] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState({ text: '', error: false });

  const loadTalents = useCallback(() => {
    return api
      .get('/talents/my')
      .then((res) => {
        setTalents(res.data || []);
      })
      .catch((error) => {
        const { isUnauthorized, message: errorMsg } = getApiErrorInfo(
          error,
          'Could not load your singing profiles.'
        );
        setMessage({ text: errorMsg, error: true });
        if (isUnauthorized) {
          logout();
          navigate('/auth/singer', { replace: true });
        }
      })
      .finally(() => {
        setLoading(false);
      });
  }, [logout, navigate]);

  useEffect(() => {
    loadTalents();
  }, [loadTalents]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({
      ...prev,
      [name]: value
    }));
  };

  const handleClear = () => {
    setForm(initialFormState);
    setEditing(null);
    setMessage({ text: '', error: false });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (!form.talentName.trim() || !form.category.trim() || !form.description.trim()) {
      setMessage({
        text: 'Please fill in all required fields (Singing Style / Genre, Singing Genre, About Your Singing).',
        error: true
      });
      return;
    }

    setSaving(true);
    setMessage({ text: '', error: false });

    const payload = {
      talentName: form.talentName.trim(),
      category: form.category.trim(),
      description: form.description.trim(),
      achievement: form.achievement ? form.achievement.trim() : ''
    };

    try {
      if (editing) {
        await api.put(`/talents/${editing}`, payload);
        setMessage({ text: 'Singing profile updated successfully.', error: false });
      } else {
        await api.post('/talents', payload);
        setMessage({ text: 'Singing Profile Added Successfully', error: false });
      }

      setForm(initialFormState);
      setEditing(null);
      await loadTalents();
    } catch (error) {
      const { isUnauthorized, message: errorMsg } = getApiErrorInfo(
        error,
        'Could not save this singing profile. Please check the details.'
      );
      setMessage({ text: errorMsg, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth/singer', { replace: true });
      }
    } finally {
      setSaving(false);
    }
  };

  const handleEdit = (item) => {
    setEditing(item.id);
    setForm({
      talentName: item.talentName || '',
      category: item.category || '',
      description: item.description || '',
      achievement: item.achievement || ''
    });
    setMessage({ text: '', error: false });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Delete this singing profile? This cannot be undone.')) {
      return;
    }

    try {
      await api.delete(`/talents/${id}`);
      setTalents((prev) => prev.filter((item) => item.id !== id));
      setMessage({ text: 'Singing profile deleted successfully.', error: false });

      if (editing === id) {
        setForm(initialFormState);
        setEditing(null);
      }
    } catch (error) {
      const { isUnauthorized, message: errorMsg } = getApiErrorInfo(
        error,
        'Could not delete this singing profile.'
      );
      setMessage({ text: errorMsg, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth/singer', { replace: true });
      }
    }
  };

  return (
    <div className="page-content">
      <div className="page-header">
        <div>
          <p className="eyebrow">
            <MicIcon size={13} />
            Your Singing Profile
          </p>
          <h1>My Singing Profile</h1>
          <p>Share your singing style, vocal genres, and musical milestones with organizers.</p>
        </div>
        <span className="pill">
          <MusicNoteIcon size={13} />
          {talents.length} {talents.length === 1 ? 'Profile' : 'Profiles'}
        </span>
      </div>

      {message.text && (
        <div className={message.error ? 'form-error' : 'form-success'} role="alert">
          {message.error ? <AlertCircleIcon size={17} /> : <CheckCircleIcon size={17} />}
          <span>{message.text}</span>
        </div>
      )}

      <div className="content-grid">
        <section className="panel">
          <h2>{editing ? 'Edit Singing Profile' : 'Create Your Singing Profile'}</h2>
          <p className="form-subtitle">
            Showcase your voice and let the world discover your singing talent.
          </p>
          <form onSubmit={handleSubmit}>
            <div className="field">
              <label htmlFor="talentName">Singing Style / Genre</label>
              <input
                id="talentName"
                name="talentName"
                type="text"
                value={form.talentName}
                onChange={handleChange}
                placeholder="e.g. Hindustani Classical Vocal, Bollywood Playback, Acoustic Indie"
                required
              />
            </div>

            <div className="field">
              <label htmlFor="category">Singing Genre</label>
              <input
                id="category"
                name="category"
                type="text"
                list="singing-genre-options"
                value={form.category}
                onChange={handleChange}
                placeholder="e.g. Classical, Bollywood, Playback, Folk, Ghazal, Pop, Rock, Devotional"
                required
              />
              <datalist id="singing-genre-options">
                {SINGING_GENRES.map((genre) => (
                  <option key={genre} value={genre} />
                ))}
              </datalist>
              <div className="genre-chips" aria-label="Quick genre suggestions">
                {SINGING_GENRES.map((genre) => (
                  <button
                    key={genre}
                    type="button"
                    className={`genre-chip ${
                      form.category.trim().toLowerCase() === genre.toLowerCase() ? 'active' : ''
                    }`}
                    onClick={() => setForm((prev) => ({ ...prev, category: genre }))}
                  >
                    {genre}
                  </button>
                ))}
              </div>
            </div>

            <div className="field">
              <label htmlFor="description">About Your Singing</label>
              <textarea
                id="description"
                name="description"
                value={form.description}
                onChange={handleChange}
                placeholder="Describe your vocal range, musical training, influences, and singing journey..."
                required
              />
            </div>

            <div className="field">
              <label htmlFor="achievement">Singing Achievements</label>
              <input
                id="achievement"
                name="achievement"
                type="text"
                value={form.achievement}
                onChange={handleChange}
                placeholder="e.g. Reality show finalist, stage concerts, studio recordings"
              />
            </div>

            <div className="form-actions">
              <button
                type="button"
                className="btn btn-ghost"
                onClick={handleClear}
                disabled={saving}
              >
                {editing ? 'Cancel edit' : 'Clear'}
              </button>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving
                  ? 'Saving...'
                  : editing
                    ? 'Update Singing Profile'
                    : 'Add Singing Profile'}
              </button>
            </div>
          </form>
        </section>

        <section>
          <div className="section-heading-row">
            <h2>Your singing profiles</h2>
          </div>

          {loading ? (
            <div className="empty-state">
              <span className="spinner" />
              <p>Loading your singing profiles...</p>
            </div>
          ) : talents.length === 0 ? (
            <div className="empty-state">
              <MicIcon size={28} />
              <p>
                No singing profiles added yet. Create your singing profile using the form to get
                discovered by organizers.
              </p>
            </div>
          ) : (
            <div className="cards-list">
              {talents.map((item) => (
                <article className="item-card" key={item.id}>
                  <div className="item-top">
                    <div>
                      <h3>{item.talentName}</h3>
                      <div className="meta">
                        <span className="pill">
                          <MusicNoteIcon size={12} />
                          {item.category}
                        </span>
                      </div>
                    </div>
                  </div>
                  <p>{item.description}</p>
                  {item.achievement && (
                    <div className="achievement-callout">
                      <AwardIcon size={16} />
                      <span>
                        <strong>Singing Achievements:</strong> {item.achievement}
                      </span>
                    </div>
                  )}
                  <div className="item-actions">
                    <button
                      type="button"
                      className="text-btn"
                      onClick={() => handleEdit(item)}
                    >
                      <EditIcon size={14} />
                      <span>Edit</span>
                    </button>
                    <button
                      type="button"
                      className="text-btn danger"
                      onClick={() => handleDelete(item.id)}
                    >
                      <TrashIcon size={14} />
                      <span>Delete</span>
                    </button>
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}

export default Talents;
