import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { getApiErrorInfo } from '../utils/opportunityHelpers';
import {
  AlertCircleIcon,
  CheckCircleIcon,
  SettingsIcon,
  ShieldIcon
} from '../components/Icons';

function AccountSettings() {
  const { user, updateUser, logout } = useAuth();
  const navigate = useNavigate();

  const [fullName, setFullName] = useState(user?.fullName || '');
  const [profileSaving, setProfileSaving] = useState(false);
  const [profileFeedback, setProfileFeedback] = useState({ text: '', error: false });

  const [passwords, setPasswords] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: ''
  });
  const [passwordSaving, setPasswordSaving] = useState(false);
  const [passwordFeedback, setPasswordFeedback] = useState({ text: '', error: false });

  const roleLabel = user?.role === 'ORGANIZER' ? 'Opportunity Provider (Organizer)' : 'Singer';

  const handleProfileSave = async (e) => {
    e.preventDefault();
    if (profileSaving) return;

    if (!fullName.trim()) {
      setProfileFeedback({ text: 'Full name is required.', error: true });
      return;
    }

    setProfileSaving(true);
    setProfileFeedback({ text: '', error: false });

    try {
      const { data } = await api.put('/users/profile', { fullName: fullName.trim() });
      updateUser(data);
      setFullName(data.fullName);
      setProfileFeedback({ text: 'Account name updated successfully.', error: false });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not update account details.'
      );
      setProfileFeedback({ text: message, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth', { replace: true });
      }
    } finally {
      setProfileSaving(false);
    }
  };

  const handlePasswordSave = async (e) => {
    e.preventDefault();
    if (passwordSaving) return;

    if (!passwords.currentPassword || !passwords.newPassword) {
      setPasswordFeedback({ text: 'Please fill in both password fields.', error: true });
      return;
    }
    if (passwords.newPassword.length < 6) {
      setPasswordFeedback({ text: 'New password must be at least 6 characters.', error: true });
      return;
    }
    if (passwords.newPassword !== passwords.confirmPassword) {
      setPasswordFeedback({ text: 'New password and confirmation do not match.', error: true });
      return;
    }

    setPasswordSaving(true);
    setPasswordFeedback({ text: '', error: false });

    try {
      await api.put('/users/password', {
        currentPassword: passwords.currentPassword,
        newPassword: passwords.newPassword
      });
      setPasswords({ currentPassword: '', newPassword: '', confirmPassword: '' });
      setPasswordFeedback({ text: 'Password updated successfully.', error: false });
    } catch (error) {
      const { isUnauthorized, message } = getApiErrorInfo(
        error,
        'Could not update password.'
      );
      setPasswordFeedback({ text: message, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth', { replace: true });
      }
    } finally {
      setPasswordSaving(false);
    }
  };

  return (
    <div className="page-content">
      <div className="page-header">
        <div>
          <p className="eyebrow">
            <SettingsIcon size={13} />
            Account Preferences
          </p>
          <h1>Account Settings</h1>
          <p>Manage your UDAAN account identity and security credentials.</p>
        </div>
        <span className="pill">
          <ShieldIcon size={13} />
          {roleLabel}
        </span>
      </div>

      <div className="form-two-col">
        <section className="panel">
          <h2>Account details</h2>
          <p className="form-subtitle">Your role and email identify your portal access.</p>

          {profileFeedback.text && (
            <div className={profileFeedback.error ? 'form-error' : 'form-success'} role="alert">
              {profileFeedback.error ? <AlertCircleIcon size={17} /> : <CheckCircleIcon size={17} />}
              <span>{profileFeedback.text}</span>
            </div>
          )}

          <form onSubmit={handleProfileSave}>
            <div className="field">
              <label htmlFor="settings-name">Full name</label>
              <input
                id="settings-name"
                type="text"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                required
              />
            </div>

            <div className="field">
              <label htmlFor="settings-email">Email address</label>
              <input id="settings-email" type="email" value={user?.email || ''} disabled />
            </div>

            <div className="field">
              <label htmlFor="settings-role">Portal role</label>
              <input id="settings-role" type="text" value={roleLabel} disabled />
            </div>

            <div className="form-actions">
              <button type="submit" className="btn btn-primary" disabled={profileSaving}>
                {profileSaving ? 'Saving...' : 'Save changes'}
              </button>
            </div>
          </form>
        </section>

        <section className="panel">
          <h2>Change password</h2>
          <p className="form-subtitle">Use a strong password of at least 6 characters.</p>

          {passwordFeedback.text && (
            <div className={passwordFeedback.error ? 'form-error' : 'form-success'} role="alert">
              {passwordFeedback.error ? (
                <AlertCircleIcon size={17} />
              ) : (
                <CheckCircleIcon size={17} />
              )}
              <span>{passwordFeedback.text}</span>
            </div>
          )}

          <form onSubmit={handlePasswordSave}>
            <div className="field">
              <label htmlFor="current-password">Current password</label>
              <input
                id="current-password"
                type="password"
                value={passwords.currentPassword}
                onChange={(e) =>
                  setPasswords((prev) => ({ ...prev, currentPassword: e.target.value }))
                }
                required
              />
            </div>

            <div className="field">
              <label htmlFor="new-password">New password</label>
              <input
                id="new-password"
                type="password"
                minLength="6"
                value={passwords.newPassword}
                onChange={(e) =>
                  setPasswords((prev) => ({ ...prev, newPassword: e.target.value }))
                }
                required
              />
            </div>

            <div className="field">
              <label htmlFor="confirm-password">Confirm new password</label>
              <input
                id="confirm-password"
                type="password"
                minLength="6"
                value={passwords.confirmPassword}
                onChange={(e) =>
                  setPasswords((prev) => ({ ...prev, confirmPassword: e.target.value }))
                }
                required
              />
            </div>

            <div className="form-actions">
              <button type="submit" className="btn btn-primary" disabled={passwordSaving}>
                {passwordSaving ? 'Updating...' : 'Update password'}
              </button>
            </div>
          </form>
        </section>
      </div>
    </div>
  );
}

export default AccountSettings;
