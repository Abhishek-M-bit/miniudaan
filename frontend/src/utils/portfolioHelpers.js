import { API_BASE_URL } from '../services/api';

export const SINGING_GENRE_OPTIONS = [
  'Classical',
  'Semi-Classical',
  'Bollywood',
  'Playback',
  'Folk',
  'Ghazal',
  'Sufi',
  'Pop',
  'Rock',
  'Indie',
  'Devotional'
];

export const SINGING_LANGUAGE_OPTIONS = [
  'Hindi',
  'English',
  'Punjabi',
  'Marathi',
  'Bengali',
  'Tamil',
  'Telugu',
  'Urdu',
  'Gujarati',
  'Malayalam',
  'Kannada'
];

export const EXPERIENCE_LEVELS = [
  { value: 'BEGINNER', label: 'Beginner' },
  { value: 'EMERGING', label: 'Emerging' },
  { value: 'PROFESSIONAL', label: 'Professional' }
];

export const AVAILABILITY_OPTIONS = [
  { value: 'AVAILABLE', label: 'Available for Opportunities' },
  { value: 'OPEN_TO_COLLABORATION', label: 'Open to Collaborations' },
  { value: 'CURRENTLY_BOOKED', label: 'Currently Booked' }
];

export const AUDIO_MAX_BYTES = 20 * 1024 * 1024; // 20 MB
export const VIDEO_MAX_BYTES = 100 * 1024 * 1024; // 100 MB
export const PHOTO_MAX_BYTES = 5 * 1024 * 1024; // 5 MB

export function getBackendOrigin() {
  const base = API_BASE_URL || '/api';
  return base.replace(/\/api\/?$/, '');
}

export function buildApiMediaUrl(path) {
  if (!path) return '';
  if (/^https?:\/\//i.test(path)) return path;
  return `${getBackendOrigin()}${path.startsWith('/') ? '' : '/'}${path}`;
}

export function parseCommaList(value) {
  if (!value || typeof value !== 'string') return [];
  return value
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean);
}

export function joinCommaList(items) {
  const unique = [];
  const seen = new Set();
  for (const item of items) {
    const trimmed = String(item || '').trim();
    if (!trimmed) continue;
    const key = trimmed.toLowerCase();
    if (!seen.has(key)) {
      seen.add(key);
      unique.push(trimmed);
    }
  }
  return unique.join(', ');
}

export function getExperienceLabel(level) {
  const match = EXPERIENCE_LEVELS.find((item) => item.value === level);
  return match ? match.label : level || '';
}

export function getAvailabilityLabel(status) {
  const match = AVAILABILITY_OPTIONS.find((item) => item.value === status);
  return match ? match.label : 'Available for Opportunities';
}

export function formatFileSize(bytes) {
  if (!bytes || bytes <= 0) return '';
  if (bytes < 1024 * 1024) {
    return `${Math.max(1, Math.round(bytes / 1024))} KB`;
  }
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export function formatDuration(seconds) {
  if (seconds === null || seconds === undefined || Number.isNaN(Number(seconds))) {
    return '';
  }
  const total = Math.max(0, Math.floor(Number(seconds)));
  const mins = Math.floor(total / 60);
  const secs = total % 60;
  return `${mins}:${secs.toString().padStart(2, '0')}`;
}

export function validateAudioFile(file) {
  if (!file) return 'Please choose an audio file.';
  const ext = file.name.toLowerCase().slice(file.name.lastIndexOf('.'));
  if (!['.mp3', '.wav', '.m4a'].includes(ext)) {
    return 'Unsupported audio format. Please upload MP3, WAV, or M4A.';
  }
  if (file.size > AUDIO_MAX_BYTES) {
    return 'Audio file exceeds the 20 MB limit.';
  }
  return '';
}

export function validateVideoFile(file) {
  if (!file) return 'Please choose a video file.';
  const ext = file.name.toLowerCase().slice(file.name.lastIndexOf('.'));
  if (!['.mp4', '.webm', '.mov'].includes(ext)) {
    return 'Unsupported video format. Please upload MP4, WebM, or MOV.';
  }
  if (file.size > VIDEO_MAX_BYTES) {
    return 'Video file exceeds the 100 MB limit.';
  }
  return '';
}

export function validatePhotoFile(file) {
  if (!file) return 'Please choose an image file.';
  const ext = file.name.toLowerCase().slice(file.name.lastIndexOf('.'));
  if (!['.jpg', '.jpeg', '.png', '.webp'].includes(ext)) {
    return 'Unsupported image format. Please upload JPG, PNG, or WebP.';
  }
  if (file.size > PHOTO_MAX_BYTES) {
    return 'Profile photo exceeds the 5 MB limit.';
  }
  return '';
}

export function getExternalVideoEmbedUrl(rawUrl) {
  if (!rawUrl || typeof rawUrl !== 'string') return null;
  try {
    const parsed = new URL(rawUrl.trim());
    if (parsed.protocol !== 'https:') return null;
    if (parsed.username || parsed.password) return null;
    if (parsed.port && parsed.port !== '443') return null;
    const host = parsed.hostname.toLowerCase();

    if (host === 'youtu.be') {
      const match = /^\/([a-zA-Z0-9_-]{6,20})\/?$/.exec(parsed.pathname);
      return match ? `https://www.youtube.com/embed/${match[1]}` : null;
    }

    if (host === 'youtube.com' || host === 'www.youtube.com' || host === 'm.youtube.com') {
      if (parsed.pathname === '/watch') {
        const videoId = parsed.searchParams.get('v');
        return videoId && /^[a-zA-Z0-9_-]{6,20}$/.test(videoId)
          ? `https://www.youtube.com/embed/${videoId}`
          : null;
      }
      const match = /^\/(?:embed|shorts)\/([a-zA-Z0-9_-]{6,20})\/?$/.exec(parsed.pathname);
      return match ? `https://www.youtube.com/embed/${match[1]}` : null;
    }

    if (host === 'vimeo.com' || host === 'www.vimeo.com') {
      const match = /^\/(\d{5,15})\/?$/.exec(parsed.pathname);
      return match ? `https://player.vimeo.com/video/${match[1]}` : null;
    }

    if (host === 'player.vimeo.com') {
      const match = /^\/video\/(\d{5,15})\/?$/.exec(parsed.pathname);
      return match ? `https://player.vimeo.com/video/${match[1]}` : null;
    }

    return null;
  } catch {
    return null;
  }
}

export function getInitials(name) {
  if (!name) return 'S';
  const parts = name.trim().split(/\s+/);
  return parts
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() || '')
    .join('');
}
