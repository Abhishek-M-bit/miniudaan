import { useEffect, useRef, useState } from 'react';
import api from '../services/api';
import {
  buildApiMediaUrl,
  formatDuration,
  formatFileSize,
  getExternalVideoEmbedUrl,
  getInitials
} from '../utils/portfolioHelpers';
import {
  AlertCircleIcon,
  HeadphonesIcon,
  PauseIcon,
  PlayIcon
} from './Icons';

function useProtectedStreamSrc(streamUrl, isPublic) {
  const directUrl = isPublic && streamUrl ? buildApiMediaUrl(streamUrl) : null;
  const [blobResult, setBlobResult] = useState({ url: '', loading: false, error: '' });

  useEffect(() => {
    if (!streamUrl || isPublic) return undefined;

    let active = true;
    let objectUrl = '';

    const apiPath = streamUrl.startsWith('/api/') ? streamUrl.slice(4) : streamUrl;

    Promise.resolve()
      .then(() => {
        if (active) setBlobResult({ url: '', loading: true, error: '' });
        return api.get(apiPath, { responseType: 'blob' });
      })
      .then(({ data }) => {
        if (!active) return;
        objectUrl = URL.createObjectURL(data);
        setBlobResult({ url: objectUrl, loading: false, error: '' });
      })
      .catch(() => {
        if (active) {
          setBlobResult({ url: '', loading: false, error: 'Unable to load private media.' });
        }
      });

    return () => {
      active = false;
      if (objectUrl) {
        URL.revokeObjectURL(objectUrl);
      }
    };
  }, [streamUrl, isPublic]);

  if (directUrl) {
    return { src: directUrl, loading: false, error: '' };
  }
  return { src: blobResult.url, loading: blobResult.loading, error: blobResult.error };
}

export function PortfolioAvatar({
  photoUrl,
  name,
  isPublic = true,
  className = 'portfolio-avatar-img',
  fallbackClassName = 'portfolio-avatar-fallback'
}) {
  const { src, error } = useProtectedStreamSrc(photoUrl, isPublic);
  const [failedSrc, setFailedSrc] = useState('');
  const imgFailed = Boolean(src) && failedSrc === src;

  if (!photoUrl || error || imgFailed || !src) {
    return (
      <div className={fallbackClassName} aria-label={name || 'Singer avatar'}>
        {getInitials(name)}
      </div>
    );
  }

  return (
    <img
      src={src}
      alt={name ? `${name} profile` : 'Singer profile'}
      className={className}
      onError={() => setFailedSrc(src)}
    />
  );
}

export function PortfolioAudioPlayer({ item, isPublic = true }) {
  const audioRef = useRef(null);
  const { src, loading, error: loadError } = useProtectedStreamSrc(item.streamUrl, isPublic);

  const [playing, setPlaying] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(item.durationSeconds || 0);
  const [playbackError, setPlaybackError] = useState('');

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (!active) return;
      setPlaying(false);
      setCurrentTime(0);
      setPlaybackError('');
      setDuration(item.durationSeconds || 0);
    });
    return () => {
      active = false;
    };
  }, [src, item.durationSeconds]);

  const togglePlay = async () => {
    const audio = audioRef.current;
    if (!audio || !src) return;
    setPlaybackError('');

    if (playing) {
      audio.pause();
      setPlaying(false);
      return;
    }

    try {
      await audio.play();
      setPlaying(true);
    } catch {
      setPlaybackError('Could not play this audio format in your browser.');
      setPlaying(false);
    }
  };

  const handleSeek = (event) => {
    const audio = audioRef.current;
    const nextTime = Number(event.target.value);
    setCurrentTime(nextTime);
    if (audio && Number.isFinite(nextTime)) {
      audio.currentTime = nextTime;
    }
  };

  const displayError = loadError || playbackError;

  return (
    <div className="udaan-audio-player">
      {src && (
        <audio
          ref={audioRef}
          src={src}
          preload="metadata"
          onLoadedMetadata={(e) => {
            const metaDuration = e.currentTarget.duration;
            if (Number.isFinite(metaDuration) && metaDuration > 0) {
              setDuration(Math.round(metaDuration));
            }
          }}
          onTimeUpdate={(e) => setCurrentTime(e.currentTarget.currentTime)}
          onEnded={() => setPlaying(false)}
          onPause={() => setPlaying(false)}
          onPlay={() => setPlaying(true)}
          onError={() => {
            setPlaying(false);
            setPlaybackError('Audio format could not be loaded or played.');
          }}
        />
      )}

      <button
        type="button"
        className="audio-play-btn"
        onClick={togglePlay}
        disabled={loading || !src}
        aria-label={playing ? `Pause ${item.title}` : `Play ${item.title}`}
      >
        {loading ? (
          <span className="spinner" />
        ) : playing ? (
          <PauseIcon size={16} />
        ) : (
          <PlayIcon size={16} />
        )}
      </button>

      <div className="audio-track-body">
        <div className="audio-track-meta">
          <span className="audio-track-label">
            <HeadphonesIcon size={13} />
            {item.originalFilename || 'Audio Recording'}
          </span>
          <span className="audio-time">
            {formatDuration(currentTime)}
            {duration > 0 ? ` / ${formatDuration(duration)}` : ''}
            {item.fileSize ? ` · ${formatFileSize(item.fileSize)}` : ''}
          </span>
        </div>

        <input
          type="range"
          className="audio-seek-slider"
          min={0}
          max={duration > 0 ? duration : 100}
          step={0.5}
          value={duration > 0 ? Math.min(currentTime, duration) : 0}
          onChange={handleSeek}
          disabled={!src || duration <= 0}
          aria-label={`Seek position in ${item.title}`}
        />

        {displayError && (
          <div className="media-inline-error" role="alert">
            <AlertCircleIcon size={14} />
            <span>{displayError}</span>
          </div>
        )}
      </div>
    </div>
  );
}

export function PortfolioVideoPlayer({ item, isPublic = true }) {
  const isExternal = item.sourceType === 'EXTERNAL_URL';
  const embedUrl = isExternal ? getExternalVideoEmbedUrl(item.externalUrl) : null;
  const { src, loading, error: loadError } = useProtectedStreamSrc(
    isExternal ? null : item.streamUrl,
    isPublic
  );
  const [videoError, setVideoError] = useState('');

  if (isExternal) {
    return (
      <div className="udaan-video-frame">
        {embedUrl ? (
          <iframe
            src={embedUrl}
            title={item.title}
            className="video-embed-iframe"
            allow="accelerometer; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
            allowFullScreen
            referrerPolicy="strict-origin-when-cross-origin"
          />
        ) : (
          <div className="video-fallback-box" role="alert">
            <AlertCircleIcon size={22} />
            <span>This external video link is unavailable or unsupported for safe playback.</span>
          </div>
        )}
      </div>
    );
  }

  return (
    <div className="udaan-video-frame">
      {loading ? (
        <div className="video-fallback-box">
          <span className="spinner" />
          <span>Loading video performance...</span>
        </div>
      ) : loadError || videoError ? (
        <div className="video-fallback-box" role="alert">
          <AlertCircleIcon size={22} />
          <span>{loadError || videoError}</span>
        </div>
      ) : src ? (
        <video
          controls
          preload="metadata"
          playsInline
          className="video-player-element"
          src={src}
          onError={() => setVideoError('This video format is not supported by your browser.')}
        />
      ) : null}
    </div>
  );
}
