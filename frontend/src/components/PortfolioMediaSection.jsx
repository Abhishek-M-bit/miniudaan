import { useEffect, useState } from 'react';
import api from '../services/api';
import { getApiErrorInfo } from '../utils/opportunityHelpers';
import {
  formatDuration,
  formatFileSize,
  getExternalVideoEmbedUrl,
  validateAudioFile,
  validateVideoFile
} from '../utils/portfolioHelpers';
import { PortfolioAudioPlayer, PortfolioVideoPlayer } from './PortfolioMediaPlayer';
import {
  AlertCircleIcon,
  ArrowDownIcon,
  ArrowUpIcon,
  CheckCircleIcon,
  EditIcon,
  HeadphonesIcon,
  StarIcon,
  TrashIcon,
  UploadIcon,
  VideoIcon
} from './Icons';

function PortfolioMediaSection({
  talentId,
  mediaType,
  isPublic,
  items = [],
  onMediaChanged,
  onUnauthorized
}) {
  const isAudio = mediaType === 'AUDIO';

  const [videoMode, setVideoMode] = useState('UPLOAD'); // UPLOAD | EXTERNAL
  const [selectedFile, setSelectedFile] = useState(null);
  const [previewUrl, setPreviewUrl] = useState('');
  const [detectedDuration, setDetectedDuration] = useState(null);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [externalUrl, setExternalUrl] = useState('');
  const [featured, setFeatured] = useState(false);

  const [uploading, setUploading] = useState(false);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [feedback, setFeedback] = useState({ text: '', error: false });

  const [editingId, setEditingId] = useState(null);
  const [editTitle, setEditTitle] = useState('');
  const [editDescription, setEditDescription] = useState('');
  const [busyId, setBusyId] = useState(null);

  useEffect(() => {
    return () => {
      if (previewUrl) URL.revokeObjectURL(previewUrl);
    };
  }, [previewUrl]);

  const clearForm = () => {
    if (previewUrl) URL.revokeObjectURL(previewUrl);
    setSelectedFile(null);
    setPreviewUrl('');
    setDetectedDuration(null);
    setTitle('');
    setDescription('');
    setExternalUrl('');
    setFeatured(false);
    setUploadProgress(0);
  };

  const handleFileChange = (event) => {
    const file = event.target.files?.[0];
    setFeedback({ text: '', error: false });

    if (!file) {
      clearForm();
      return;
    }

    const validationError = isAudio ? validateAudioFile(file) : validateVideoFile(file);
    if (validationError) {
      setFeedback({ text: validationError, error: true });
      event.target.value = '';
      return;
    }

    if (previewUrl) URL.revokeObjectURL(previewUrl);
    const nextUrl = URL.createObjectURL(file);
    setSelectedFile(file);
    setPreviewUrl(nextUrl);
    setDetectedDuration(null);

    if (!title.trim()) {
      const base = file.name.replace(/\.[^.]+$/, '');
      setTitle(base);
    }
  };

  const handleUploadSubmit = async (event) => {
    event.preventDefault();
    if (uploading) return;
    setFeedback({ text: '', error: false });

    if (!title.trim()) {
      setFeedback({
        text: `Please enter a title for your ${isAudio ? 'audio recording' : 'video performance'}.`,
        error: true
      });
      return;
    }

    if (!isAudio && videoMode === 'EXTERNAL') {
      if (!externalUrl.trim() || !getExternalVideoEmbedUrl(externalUrl)) {
        setFeedback({
          text: 'Please enter a valid YouTube or Vimeo HTTPS video link (watch, shorts, embed, youtu.be, or vimeo.com/<id>).',
          error: true
        });
        return;
      }
      setUploading(true);
      try {
        await api.post(`/talents/${talentId}/portfolio/media/external`, {
          title: title.trim(),
          description: description.trim() || null,
          externalUrl: externalUrl.trim(),
          featured
        });
        clearForm();
        setFeedback({ text: 'External video added to your portfolio.', error: false });
        await onMediaChanged();
      } catch (error) {
        const { isUnauthorized, message } = getApiErrorInfo(
          error,
          'Could not add external video link.'
        );
        setFeedback({ text: message, error: true });
        if (isUnauthorized && onUnauthorized) onUnauthorized();
      } finally {
        setUploading(false);
      }
      return;
    }

    if (!selectedFile) {
      setFeedback({
        text: `Please select ${isAudio ? 'an MP3, WAV, or M4A audio file' : 'an MP4, WebM, or MOV video file'}.`,
        error: true
      });
      return;
    }

    const validationError = isAudio
      ? validateAudioFile(selectedFile)
      : validateVideoFile(selectedFile);
    if (validationError) {
      setFeedback({ text: validationError, error: true });
      return;
    }

    const formData = new FormData();
    formData.append('file', selectedFile);
    formData.append('mediaType', mediaType);
    formData.append('title', title.trim());
    if (description.trim()) {
      formData.append('description', description.trim());
    }
    formData.append('featured', String(featured));
    if (detectedDuration !== null) {
      formData.append('durationSeconds', String(detectedDuration));
    }

    setUploading(true);
    setUploadProgress(0);

    try {
      await api.post(`/talents/${talentId}/portfolio/media`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
        onUploadProgress: (progressEvent) => {
          if (progressEvent.total) {
            const pct = Math.round((progressEvent.loaded * 100) / progressEvent.total);
            setUploadProgress(Math.min(100, pct));
          }
        }
      });
      clearForm();
      setFeedback({
        text: `${isAudio ? 'Audio recording' : 'Video performance'} uploaded successfully.`,
        error: false
      });
      await onMediaChanged();
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        `Could not upload ${isAudio ? 'audio recording' : 'video performance'}.`
      );
      setFeedback({ text: message, error: true });
      if (isUnauthorized && onUnauthorized) onUnauthorized();
    } finally {
      setUploading(false);
      setUploadProgress(0);
    }
  };

  const handleToggleFeatured = async (item) => {
    setBusyId(item.id);
    setFeedback({ text: '', error: false });
    try {
      await api.put(`/talents/${talentId}/portfolio/media/${item.id}/featured`, {
        featured: !item.featured
      });
      setFeedback({
        text: !item.featured ? `"${item.title}" marked as featured.` : 'Removed featured status.',
        error: false
      });
      await onMediaChanged();
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(error, 'Could not update featured status.');
      setFeedback({ text: message, error: true });
      if (isUnauthorized && onUnauthorized) onUnauthorized();
    } finally {
      setBusyId(null);
    }
  };

  const handleReorder = async (index, direction) => {
    const targetIndex = index + direction;
    if (targetIndex < 0 || targetIndex >= items.length) return;

    const reordered = [...items];
    const [moved] = reordered.splice(index, 1);
    reordered.splice(targetIndex, 0, moved);

    setBusyId(moved.id);
    setFeedback({ text: '', error: false });
    try {
      await api.put(`/talents/${talentId}/portfolio/media/reorder`, {
        mediaIds: reordered.map((item) => item.id)
      });
      await onMediaChanged();
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(error, 'Could not reorder items.');
      setFeedback({ text: message, error: true });
      if (isUnauthorized && onUnauthorized) onUnauthorized();
    } finally {
      setBusyId(null);
    }
  };

  const startEdit = (item) => {
    setEditingId(item.id);
    setEditTitle(item.title || '');
    setEditDescription(item.description || '');
    setFeedback({ text: '', error: false });
  };

  const handleEditSave = async (item) => {
    if (!editTitle.trim()) {
      setFeedback({ text: 'Title cannot be empty.', error: true });
      return;
    }
    setBusyId(item.id);
    setFeedback({ text: '', error: false });
    try {
      await api.put(`/talents/${talentId}/portfolio/media/${item.id}`, {
        title: editTitle.trim(),
        description: editDescription.trim() || null
      });
      setEditingId(null);
      setFeedback({ text: 'Media details updated.', error: false });
      await onMediaChanged();
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(error, 'Could not update media details.');
      setFeedback({ text: message, error: true });
      if (isUnauthorized && onUnauthorized) onUnauthorized();
    } finally {
      setBusyId(null);
    }
  };

  const handleDelete = async (item) => {
    if (!window.confirm(`Delete "${item.title}"? This permanently removes the recording.`)) {
      return;
    }
    setBusyId(item.id);
    setFeedback({ text: '', error: false });
    try {
      await api.delete(`/talents/${talentId}/portfolio/media/${item.id}`);
      if (editingId === item.id) setEditingId(null);
      setFeedback({ text: `"${item.title}" deleted.`, error: false });
      await onMediaChanged();
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(error, 'Could not delete media item.');
      setFeedback({ text: message, error: true });
      if (isUnauthorized && onUnauthorized) onUnauthorized();
    } finally {
      setBusyId(null);
    }
  };

  return (
    <section className="panel portfolio-section">
      <div className="panel-header-inline">
        <div>
          <p className="eyebrow">
            {isAudio ? <HeadphonesIcon size={13} /> : <VideoIcon size={13} />}
            {isAudio ? 'Section 5 · Audio Portfolio' : 'Section 6 · Video Portfolio'}
          </p>
          <h2>{isAudio ? 'Audio Recordings' : 'Video Performances'}</h2>
        </div>
        <span className="pill">
          {items.length} {isAudio ? 'Audio' : 'Video'}
        </span>
      </div>

      <p className="form-subtitle">
        {isAudio
          ? 'Upload MP3, WAV, or M4A vocal recordings (max 20 MB each). Never autoplayed.'
          : 'Upload MP4, WebM, or MOV singing performances (max 100 MB) or attach a YouTube/Vimeo link.'}
      </p>

      {feedback.text && (
        <div className={feedback.error ? 'form-error' : 'form-success'} role="alert">
          {feedback.error ? <AlertCircleIcon size={17} /> : <CheckCircleIcon size={17} />}
          <span>{feedback.text}</span>
        </div>
      )}

      {!isAudio && (
        <div className="role-toggle media-mode-toggle" role="group" aria-label="Video source">
          <button
            type="button"
            className={`role-tab ${videoMode === 'UPLOAD' ? 'active' : ''}`}
            onClick={() => {
              setVideoMode('UPLOAD');
              setFeedback({ text: '', error: false });
            }}
          >
            Upload Video File
          </button>
          <button
            type="button"
            className={`role-tab ${videoMode === 'EXTERNAL' ? 'active' : ''}`}
            onClick={() => {
              setVideoMode('EXTERNAL');
              setFeedback({ text: '', error: false });
            }}
          >
            Add YouTube / Vimeo Link
          </button>
        </div>
      )}

      <form onSubmit={handleUploadSubmit} className="media-upload-box">
        <div className="form-two-col">
          <div className="field">
            <label htmlFor={`media-title-${mediaType}`}>
              {isAudio ? 'Recording title' : 'Performance title'}
            </label>
            <input
              id={`media-title-${mediaType}`}
              type="text"
              maxLength={200}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder={
                isAudio
                  ? 'e.g. Raag Yaman Bandish (Live Studio)'
                  : 'e.g. Unplugged Sufi Performance at Campus Fest'
              }
              required
            />
          </div>

          {isAudio || videoMode === 'UPLOAD' ? (
            <div className="field">
              <label htmlFor={`media-file-${mediaType}`}>
                {isAudio ? 'Audio file (MP3, WAV, M4A · max 20 MB)' : 'Video file (MP4, WebM, MOV · max 100 MB)'}
              </label>
              <input
                id={`media-file-${mediaType}`}
                type="file"
                accept={isAudio ? '.mp3,.wav,.m4a,audio/mpeg,audio/wav,audio/mp4' : '.mp4,.webm,.mov,video/mp4,video/webm,video/quicktime'}
                onChange={handleFileChange}
              />
            </div>
          ) : (
            <div className="field">
              <label htmlFor="video-external-url">YouTube or Vimeo HTTPS URL</label>
              <input
                id="video-external-url"
                type="url"
                maxLength={500}
                value={externalUrl}
                onChange={(e) => setExternalUrl(e.target.value)}
                placeholder="https://www.youtube.com/watch?v=..."
                required
              />
            </div>
          )}
        </div>

        <div className="field">
          <label htmlFor={`media-desc-${mediaType}`}>Description (optional)</label>
          <textarea
            id={`media-desc-${mediaType}`}
            maxLength={1000}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="Share context about the raga, song, accompaniment, or venue..."
            style={{ minHeight: 74 }}
          />
        </div>

        {previewUrl && isAudio && (
          <div className="upload-preview-box">
            <p className="preview-caption">Preview before uploading ({selectedFile?.name}):</p>
            <audio
              controls
              preload="metadata"
              src={previewUrl}
              onLoadedMetadata={(e) => {
                if (Number.isFinite(e.currentTarget.duration)) {
                  setDetectedDuration(Math.round(e.currentTarget.duration));
                }
              }}
              style={{ width: '100%' }}
            />
          </div>
        )}

        {previewUrl && !isAudio && videoMode === 'UPLOAD' && (
          <div className="upload-preview-box">
            <p className="preview-caption">Preview before uploading ({selectedFile?.name}):</p>
            <video
              controls
              preload="metadata"
              playsInline
              src={previewUrl}
              className="video-player-element"
              onLoadedMetadata={(e) => {
                if (Number.isFinite(e.currentTarget.duration)) {
                  setDetectedDuration(Math.round(e.currentTarget.duration));
                }
              }}
            />
          </div>
        )}

        {uploading && uploadProgress > 0 && (
          <div className="upload-progress-wrap" aria-live="polite">
            <div className="upload-progress-bar">
              <div className="upload-progress-fill" style={{ width: `${uploadProgress}%` }} />
            </div>
            <span>Uploading... {uploadProgress}%</span>
          </div>
        )}

        <div className="media-upload-footer">
          <label className="checkbox-inline">
            <input
              type="checkbox"
              checked={featured}
              onChange={(e) => setFeatured(e.target.checked)}
            />
            <span>Mark as featured {isAudio ? 'audio' : 'video'}</span>
          </label>

          <button type="submit" className="btn btn-primary btn-sm" disabled={uploading}>
            <UploadIcon size={15} />
            <span>
              {uploading
                ? 'Uploading...'
                : !isAudio && videoMode === 'EXTERNAL'
                  ? 'Add video link'
                  : isAudio
                    ? 'Upload audio'
                    : 'Upload video'}
            </span>
          </button>
        </div>
      </form>

      {items.length === 0 ? (
        <div className="empty-state" style={{ marginTop: 18 }}>
          {isAudio ? <HeadphonesIcon size={26} /> : <VideoIcon size={26} />}
          <p>
            {isAudio
              ? 'No audio recordings uploaded yet. Upload your first vocal sample above.'
              : 'No video performances added yet. Upload a clip or add a YouTube/Vimeo link above.'}
          </p>
        </div>
      ) : (
        <div className="portfolio-media-list">
          {items.map((item, idx) => (
            <article
              key={item.id}
              className={`portfolio-media-item ${item.featured ? 'is-featured' : ''}`}
            >
              <div className="media-item-head">
                <div>
                  <div className="media-badges-row">
                    {item.featured && (
                      <span className="pill featured-pill">
                        <StarIcon size={12} filled />
                        Featured
                      </span>
                    )}
                    {item.fileSize && (
                      <span className="muted-note">{formatFileSize(item.fileSize)}</span>
                    )}
                    {item.durationSeconds > 0 && (
                      <span className="muted-note">{formatDuration(item.durationSeconds)}</span>
                    )}
                  </div>

                  {editingId === item.id ? (
                    <div className="inline-media-edit">
                      <input
                        type="text"
                        maxLength={200}
                        value={editTitle}
                        onChange={(e) => setEditTitle(e.target.value)}
                        aria-label="Edit media title"
                      />
                      <textarea
                        maxLength={1000}
                        value={editDescription}
                        onChange={(e) => setEditDescription(e.target.value)}
                        placeholder="Optional description"
                        style={{ minHeight: 62 }}
                        aria-label="Edit media description"
                      />
                      <div className="form-actions">
                        <button
                          type="button"
                          className="btn btn-ghost btn-sm"
                          onClick={() => setEditingId(null)}
                        >
                          Cancel
                        </button>
                        <button
                          type="button"
                          className="btn btn-primary btn-sm"
                          disabled={busyId === item.id}
                          onClick={() => handleEditSave(item)}
                        >
                          Save
                        </button>
                      </div>
                    </div>
                  ) : (
                    <>
                      <h3>{item.title}</h3>
                      {item.description && <p className="media-item-desc">{item.description}</p>}
                    </>
                  )}
                </div>

                <div className="media-item-controls">
                  <button
                    type="button"
                    className={`btn btn-sm ${item.featured ? 'btn-soft' : 'btn-ghost'}`}
                    onClick={() => handleToggleFeatured(item)}
                    disabled={busyId === item.id}
                    title={item.featured ? 'Unfeature' : 'Mark as featured'}
                  >
                    <StarIcon size={14} filled={item.featured} />
                    <span>{item.featured ? 'Featured' : 'Feature'}</span>
                  </button>

                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    disabled={idx === 0 || busyId === item.id}
                    onClick={() => handleReorder(idx, -1)}
                    aria-label={`Move ${item.title} up`}
                  >
                    <ArrowUpIcon size={14} />
                  </button>

                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    disabled={idx === items.length - 1 || busyId === item.id}
                    onClick={() => handleReorder(idx, 1)}
                    aria-label={`Move ${item.title} down`}
                  >
                    <ArrowDownIcon size={14} />
                  </button>

                  <button
                    type="button"
                    className="text-btn"
                    onClick={() => startEdit(item)}
                    disabled={busyId === item.id}
                  >
                    <EditIcon size={14} />
                    <span>Edit</span>
                  </button>

                  <button
                    type="button"
                    className="text-btn danger"
                    onClick={() => handleDelete(item)}
                    disabled={busyId === item.id}
                  >
                    <TrashIcon size={14} />
                    <span>Delete</span>
                  </button>
                </div>
              </div>

              {isAudio ? (
                <PortfolioAudioPlayer item={item} isPublic={isPublic} />
              ) : (
                <PortfolioVideoPlayer item={item} isPublic={isPublic} />
              )}
            </article>
          ))}
        </div>
      )}
    </section>
  );
}

export default PortfolioMediaSection;
