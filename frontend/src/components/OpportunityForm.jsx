import { useState } from 'react';
import { BLANK_OPPORTUNITY, isValidHttpUrl } from '../utils/opportunityHelpers';
import { AlertCircleIcon } from './Icons';

function OpportunityForm({
  initialValues = BLANK_OPPORTUNITY,
  isEditing = false,
  saving = false,
  onSubmit,
  onCancel
}) {
  const [form, setForm] = useState(() => ({
    title: initialValues.title || '',
    description: initialValues.description || '',
    category: initialValues.category || '',
    eligibility: initialValues.eligibility || '',
    location: initialValues.location || '',
    deadline: initialValues.deadline || '',
    applicationLink: initialValues.applicationLink || '',
    organizationName: initialValues.organizationName || ''
  }));
  const [validationError, setValidationError] = useState('');

  const updateField = (key, value) => {
    setForm((prev) => ({ ...prev, [key]: value }));
    if (validationError) setValidationError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (saving) return;

    const payload = {
      title: form.title.trim(),
      description: form.description.trim(),
      category: form.category.trim(),
      eligibility: form.eligibility.trim(),
      location: form.location.trim(),
      deadline: form.deadline.trim(),
      applicationLink: form.applicationLink.trim(),
      organizationName: form.organizationName.trim()
    };

    const requiredFields = [
      ['title', 'Title'],
      ['organizationName', 'Organization name'],
      ['category', 'Category'],
      ['location', 'Location'],
      ['deadline', 'Deadline'],
      ['eligibility', 'Eligibility'],
      ['applicationLink', 'Application link'],
      ['description', 'Description']
    ];

    for (const [key, label] of requiredFields) {
      if (!payload[key]) {
        setValidationError(`${label} is required.`);
        return;
      }
    }

    if (!/^\d{4}-\d{2}-\d{2}$/.test(payload.deadline)) {
      setValidationError('Deadline must use YYYY-MM-DD format.');
      return;
    }

    if (!isValidHttpUrl(payload.applicationLink)) {
      setValidationError(
        'Please enter a valid application URL starting with http:// or https://.'
      );
      return;
    }

    setValidationError('');
    await onSubmit(payload);
  };

  return (
    <form onSubmit={handleSubmit} noValidate>
      {validationError && (
        <div className="form-error" role="alert">
          <AlertCircleIcon size={17} />
          <span>{validationError}</span>
        </div>
      )}

      <div className="form-two-col">
        <div>
          <div className="field">
            <label htmlFor="opp-title">Title</label>
            <input
              id="opp-title"
              name="title"
              type="text"
              value={form.title}
              onChange={(e) => updateField('title', e.target.value)}
              placeholder="e.g. National Classical Vocal Competition"
              required
            />
          </div>

          <div className="field">
            <label htmlFor="opp-organizationName">Organization name</label>
            <input
              id="opp-organizationName"
              name="organizationName"
              type="text"
              value={form.organizationName}
              onChange={(e) => updateField('organizationName', e.target.value)}
              placeholder="e.g. Sangeet Kala Foundation"
              required
            />
          </div>

          <div className="field">
            <label htmlFor="opp-description">Description</label>
            <textarea
              id="opp-description"
              name="description"
              value={form.description}
              onChange={(e) => updateField('description', e.target.value)}
              placeholder="Describe the singing opportunity, audition format, and what singers can expect..."
              required
            />
          </div>

          <div className="field">
            <label htmlFor="opp-eligibility">Eligibility</label>
            <textarea
              id="opp-eligibility"
              name="eligibility"
              value={form.eligibility}
              onChange={(e) => updateField('eligibility', e.target.value)}
              placeholder="e.g. Singers aged 15-28"
              required
            />
          </div>
        </div>

        <div>
          <div className="field">
            <label htmlFor="opp-category">Category</label>
            <input
              id="opp-category"
              name="category"
              type="text"
              value={form.category}
              onChange={(e) => updateField('category', e.target.value)}
              placeholder="e.g. Singing Competition, Audition, Playback, Scholarship, Live Gig"
              required
            />
          </div>

          <div className="field">
            <label htmlFor="opp-location">Location</label>
            <input
              id="opp-location"
              name="location"
              type="text"
              value={form.location}
              onChange={(e) => updateField('location', e.target.value)}
              placeholder="e.g. New Delhi or Remote"
              required
            />
          </div>

          <div className="field">
            <label htmlFor="opp-deadline">Deadline</label>
            <input
              id="opp-deadline"
              name="deadline"
              type="date"
              value={form.deadline}
              onChange={(e) => updateField('deadline', e.target.value)}
              required
            />
          </div>

          <div className="field">
            <label htmlFor="opp-applicationLink">Application link</label>
            <input
              id="opp-applicationLink"
              name="applicationLink"
              type="url"
              value={form.applicationLink}
              onChange={(e) => updateField('applicationLink', e.target.value)}
              placeholder="https://example.com/apply"
              required
            />
          </div>
        </div>
      </div>

      <div className="form-actions">
        {onCancel && (
          <button
            type="button"
            className="btn btn-ghost"
            onClick={onCancel}
            disabled={saving}
          >
            Cancel
          </button>
        )}
        <button type="submit" className="btn btn-primary" disabled={saving}>
          {saving
            ? isEditing
              ? 'Updating...'
              : 'Publishing...'
            : isEditing
              ? 'Update opportunity'
              : 'Publish opportunity'}
        </button>
      </div>
    </form>
  );
}

export default OpportunityForm;
