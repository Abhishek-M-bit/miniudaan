import { useEffect, useState } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import api from './services/api';
import { AuthContext, useAuth } from './context/AuthContext';
import Landing from './pages/Landing';
import Auth from './pages/Auth';
import SingerDashboard from './pages/SingerDashboard';
import OrganizerDashboard from './pages/OrganizerDashboard';
import Talents from './pages/Talents';
import SingerPortfolio from './pages/SingerPortfolio';
import PublicSingerPortfolio from './pages/PublicSingerPortfolio';
import TalentDiscovery from './pages/TalentDiscovery';
import Opportunities from './pages/Opportunities';
import MyOpportunities from './pages/MyOpportunities';
import PostOpportunity from './pages/PostOpportunity';
import MyApplications from './pages/MyApplications';
import SavedOpportunities from './pages/SavedOpportunities';
import OrganizationProfile from './pages/OrganizationProfile';
import ApplicationsReceived from './pages/ApplicationsReceived';
import AccountSettings from './pages/AccountSettings';
import NotFound from './pages/NotFound';
import AppLayout from './components/AppLayout';
import './App.css';

function getPortalHome(role) {
  return role === 'ORGANIZER' ? '/organizer/dashboard' : '/singer/dashboard';
}

function RoleProtectedRoute({ allowedRoles, children }) {
  const { user, checking } = useAuth();
  if (checking) {
    return (
      <div className="loading-screen">
        <span className="spinner" />
        Loading your UDAAN...
      </div>
    );
  }
  if (!user) {
    return <Navigate to="/auth" replace />;
  }
  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to={getPortalHome(user.role)} replace />;
  }
  return children;
}

function LegacyRedirect({ organizerPath, singerPath }) {
  const { user, checking } = useAuth();
  if (checking) {
    return (
      <div className="loading-screen">
        <span className="spinner" />
        Loading your UDAAN...
      </div>
    );
  }
  if (!user) return <Navigate to="/auth" replace />;
  const target = user.role === 'ORGANIZER' ? organizerPath : singerPath;
  return <Navigate to={target} replace />;
}

function AppRoutes() {
  const { user } = useAuth();
  return (
    <Routes>
      <Route path="/" element={user ? <Navigate to={getPortalHome(user.role)} replace /> : <Landing />} />
      <Route path="/auth" element={user ? <Navigate to={getPortalHome(user.role)} replace /> : <Auth />} />
      <Route path="/auth/:portal" element={user ? <Navigate to={getPortalHome(user.role)} replace /> : <Auth />} />
      <Route path="/singers/:id" element={<PublicSingerPortfolio />} />

      <Route
        element={
          <RoleProtectedRoute allowedRoles={['SINGER']}>
            <AppLayout />
          </RoleProtectedRoute>
        }
      >
        <Route path="/singer/dashboard" element={<SingerDashboard />} />
        <Route path="/singer/profile" element={<Talents />} />
        <Route path="/singer/portfolio" element={<SingerPortfolio />} />
        <Route path="/singer/discover" element={<TalentDiscovery />} />
        <Route path="/singer/opportunities" element={<Opportunities />} />
        <Route path="/singer/applications" element={<MyApplications />} />
        <Route path="/singer/saved" element={<SavedOpportunities />} />
        <Route path="/singer/settings" element={<AccountSettings />} />
      </Route>

      <Route
        element={
          <RoleProtectedRoute allowedRoles={['ORGANIZER']}>
            <AppLayout />
          </RoleProtectedRoute>
        }
      >
        <Route path="/organizer/dashboard" element={<OrganizerDashboard />} />
        <Route path="/organizer/profile" element={<OrganizationProfile />} />
        <Route path="/organizer/discover" element={<TalentDiscovery />} />
        <Route path="/organizer/opportunities" element={<MyOpportunities />} />
        <Route path="/organizer/opportunities/post" element={<PostOpportunity />} />
        <Route path="/organizer/applications" element={<ApplicationsReceived />} />
        <Route path="/organizer/settings" element={<AccountSettings />} />
      </Route>

      <Route
        path="/dashboard"
        element={<LegacyRedirect singerPath="/singer/dashboard" organizerPath="/organizer/dashboard" />}
      />
      <Route
        path="/talents"
        element={<LegacyRedirect singerPath="/singer/profile" organizerPath="/organizer/discover" />}
      />
      <Route
        path="/talents/discover"
        element={<LegacyRedirect singerPath="/singer/discover" organizerPath="/organizer/discover" />}
      />
      <Route
        path="/opportunities"
        element={<LegacyRedirect singerPath="/singer/opportunities" organizerPath="/organizer/opportunities" />}
      />
      <Route
        path="/opportunities/my"
        element={<LegacyRedirect singerPath="/singer/opportunities" organizerPath="/organizer/opportunities" />}
      />
      <Route
        path="/opportunities/post"
        element={<LegacyRedirect singerPath="/singer/opportunities" organizerPath="/organizer/opportunities/post" />}
      />
      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}

function App() {
  const [user, setUser] = useState(null);
  const [checking, setChecking] = useState(true);

  useEffect(() => {
    const checkProfile = async () => {
      if (!localStorage.getItem('token')) {
        setChecking(false);
        return;
      }
      try {
        const { data } = await api.get('/users/profile');
        setUser(data);
      } catch (error) {
        if (error.response?.status === 401 || !error.response) localStorage.removeItem('token');
      } finally {
        setChecking(false);
      }
    };
    checkProfile();
  }, []);

  const login = (nextUser, token) => {
    localStorage.setItem('token', token);
    setUser(nextUser);
  };
  const updateUser = (nextUser) => {
    setUser(nextUser);
  };
  const logout = () => {
    localStorage.removeItem('token');
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, login, updateUser, logout, checking }}>
      <BrowserRouter><AppRoutes /></BrowserRouter>
    </AuthContext.Provider>
  );
}

export default App;
