import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import OpportunityCard from '../components/OpportunityCard';
import OpportunityDetailsModal from '../components/OpportunityDetailsModal';
import OpportunityForm from '../components/OpportunityForm';
import { getApiErrorInfo } from '../utils/opportunityHelpers';
import {
  AlertCircleIcon,
  BriefcaseIcon,
  CheckCircleIcon,
  PlusIcon
} from '../components/Icons';

function MyOpportunities() {
  const { logout } = useAuth();
  const navigate = useNavigate();

  const [opportunities, setOpportunities] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [deletingId, setDeletingId] = useState(null);
  const [editingItem, setEditingItem] = useState(null);
  const [selectedOpportunity, setSelectedOpportunity] = useState(null);
  const [message, setMessage] = useState({ text: '', error: false });

  const loadMyOpportunities = useCallback(() => {
    return api
      .get('/opportunities/my')
      .then(({ data }) => {
        setOpportunities(Array.isArray(data) ? data : []);
      })
      .catch((error) => {
        const { isUnauthorized, message: errorMsg } = getApiErrorInfo(
          error,
          'Could not load your posted opportunities.'
        );
        setMessage({ text: errorMsg, error: true });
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
    loadMyOpportunities();
  }, [loadMyOpportunities]);

  const handleEdit = (item) => {
    setEditingItem(item);
    setMessage({ text: '', error: false });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleUpdate = async (payload) => {
    if (!editingItem || saving) return;
    setSaving(true);
    setMessage({ text: '', error: false });

    try {
      await api.put(`/opportunities/${editingItem.id}`, payload);
      setEditingItem(null);
      setMessage({ text: 'Opportunity updated successfully.', error: false });
      await loadMyOpportunities();
    } catch (error) {
      const { isUnauthorized, message: errorMsg } = getApiErrorInfo(
        error,
        'Could not update this opportunity. Please check the details.'
      );
      setMessage({ text: errorMsg, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth', { replace: true });
      }
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Delete this opportunity? This cannot be undone.')) {
      return;
    }

    setDeletingId(id);
    setMessage({ text: '', error: false });

    try {
      await api.delete(`/opportunities/${id}`);
      if (editingItem?.id === id) {
        setEditingItem(null);
      }
      if (selectedOpportunity?.id === id) {
        setSelectedOpportunity(null);
      }
      setMessage({ text: 'Opportunity deleted successfully.', error: false });
      await loadMyOpportunities();
    } catch (error) {
      const { isUnauthorized, message: errorMsg } = getApiErrorInfo(
        error,
        'Could not delete this opportunity.'
      );
      setMessage({ text: errorMsg, error: true });
      if (isUnauthorized) {
        logout();
        navigate('/auth', { replace: true });
      }
    } finally {
      setDeletingId(null);
    }
  };

  return (
    <div className="page-content">
      <div className="page-header">
        <div>
          <p className="eyebrow">
            <BriefcaseIcon size={13} />
            Manage Postings
          </p>
          <h1>Manage Opportunities</h1>
          <p>
            Review, update, or remove singing opportunities you have shared with UDAAN singers.
          </p>
        </div>
        <Link className="btn btn-primary" to="/organizer/opportunities/post">
          <PlusIcon size={16} />
          <span>Post Opportunity</span>
        </Link>
      </div>

      {message.text && (
        <div
          className={message.error ? 'form-error' : 'form-success'}
          role="alert"
        >
          {message.error ? <AlertCircleIcon size={17} /> : <CheckCircleIcon size={17} />}
          <span>{message.text}</span>
        </div>
      )}

      {editingItem && (
        <section className="panel" style={{ marginBottom: 24 }}>
          <div className="panel-header-inline">
            <h2>Edit opportunity</h2>
            <span className="pill">{editingItem.category}</span>
          </div>
          <OpportunityForm
            key={editingItem.id}
            initialValues={editingItem}
            isEditing
            saving={saving}
            onSubmit={handleUpdate}
            onCancel={() => setEditingItem(null)}
          />
        </section>
      )}

      {loading ? (
        <div className="empty-state">
          <span className="spinner" />
          <p>Loading your opportunities...</p>
        </div>
      ) : opportunities.length === 0 ? (
        <div className="empty-state">
          <BriefcaseIcon size={28} />
          <p>You have not posted any singing opportunities yet.</p>
          <Link
            className="btn btn-primary"
            to="/organizer/opportunities/post"
            style={{ marginTop: 8 }}
          >
            Post your first opportunity
          </Link>
        </div>
      ) : (
        <div className="opportunity-list">
          {opportunities.map((item) => (
            <OpportunityCard
              key={item.id}
              opportunity={item}
              isOwned
              onViewDetails={setSelectedOpportunity}
              onEdit={handleEdit}
              onDelete={handleDelete}
              deletingId={deletingId}
            />
          ))}
        </div>
      )}

      <OpportunityDetailsModal
        opportunity={selectedOpportunity}
        isOwned
        onClose={() => setSelectedOpportunity(null)}
      />
    </div>
  );
}

export default MyOpportunities;
