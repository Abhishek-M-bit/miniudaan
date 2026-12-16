export const BLANK_OPPORTUNITY = {
  title: '',
  description: '',
  category: '',
  eligibility: '',
  location: '',
  deadline: '',
  applicationLink: '',
  organizationName: ''
};

/**
 * Validates that a string is a valid http(s) URL.
 */
export function isValidHttpUrl(value) {
  if (!value || typeof value !== 'string') return false;
  try {
    const parsed = new URL(value.trim());
    return parsed.protocol === 'http:' || parsed.protocol === 'https:';
  } catch {
    return false;
  }
}

/**
 * Validates that a string is a safe https:// URL without embedded credentials.
 */
export function isValidHttpsUrl(value) {
  if (!value || typeof value !== 'string') return false;
  try {
    const parsed = new URL(value.trim());
    return (
      parsed.protocol === 'https:' &&
      Boolean(parsed.hostname) &&
      !parsed.username &&
      !parsed.password
    );
  } catch {
    return false;
  }
}

/**
 * Normalizes a YYYY-MM-DD date string for display while preserving clarity.
 */
export function formatDeadline(deadline) {
  if (!deadline) return 'Not specified';
  const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(String(deadline));
  if (!match) return String(deadline);
  const date = new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3]));
  if (Number.isNaN(date.getTime())) return String(deadline);
  return date.toLocaleDateString('en-US', {
    year: 'numeric',
    month: 'short',
    day: 'numeric'
  });
}

/**
 * Extracts a clear, user-friendly message from an Axios error without exposing tokens.
 */
export function getApiErrorInfo(error, fallbackMessage) {
  const status = error?.response?.status;
  if (status === 401) {
    return {
      isUnauthorized: true,
      message: 'Your session has expired or is unauthorized. Please sign in again.'
    };
  }
  if (status === 403) {
    return {
      isUnauthorized: false,
      message: 'You do not have permission to perform this action.'
    };
  }
  if (!error?.response) {
    return {
      isUnauthorized: false,
      message: 'Unable to reach the server. Please check that the backend is running.'
    };
  }

  const data = error.response.data;
  const serverMessage =
    data?.message || (typeof data === 'string' && data.trim() ? data : '');

  if (status === 404) {
    return {
      isUnauthorized: false,
      message: serverMessage || fallbackMessage || 'The requested resource could not be found.'
    };
  }

  return {
    isUnauthorized: false,
    message: serverMessage || fallbackMessage
  };
}
