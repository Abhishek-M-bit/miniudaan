import { Link } from 'react-router-dom';
import { useEffect, useState } from 'react';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';

function Dashboard() {
  const { user } = useAuth(); const [counts, setCounts] = useState({ talents: 0, opportunities: 0 }); const [error, setError] = useState('');
  useEffect(() => { Promise.all([api.get('/talents/my'), api.get('/opportunities/my')]).then(([talents, opportunities]) => setCounts({ talents: talents.data.length, opportunities: opportunities.data.length })).catch(() => setError('We could not load your overview right now.')); }, []);
  return <div className="page-content"><div className="page-header"><div><p className="eyebrow">SINGER WORKSPACE</p><h1>Good to see you, {user.fullName.split(' ')[0]}.</h1><p>Keep building towards your next stage and singing opportunity.</p></div></div>{error && <div className="notice">{error}</div>}<div className="stats-grid"><div className="stat-card"><div><span>Singing profiles showcased</span><strong>{counts.talents}</strong></div><span className="stat-mark">✦</span></div><div className="stat-card"><div><span>Singing opportunities posted</span><strong>{counts.opportunities}</strong></div><span className="stat-mark">↗</span></div><div className="stat-card"><div><span>Singer status</span><strong>Live</strong></div><span className="stat-mark">●</span></div></div><div className="section-heading"><p className="eyebrow">QUICK ACTIONS</p><h2>Where will your voice go next?</h2></div><div className="quick-grid"><Link className="quick-card" to="/talents"><span className="feature-icon">✦</span><h3>Add Singing Profile</h3><p>Share your singing style, genre, and achievements.</p></Link><Link className="quick-card" to="/opportunities"><span className="feature-icon">◌</span><h3>Browse singing opportunities</h3><p>Find auditions, competitions, and stages to take flight.</p></Link><Link className="quick-card" to="/opportunities/post"><span className="feature-icon">+</span><h3>Post an opportunity</h3><p>Help another singer take the stage.</p></Link></div></div>;
}
export default Dashboard;
