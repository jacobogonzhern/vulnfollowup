import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { Login } from './pages/login';
import { AssetsPage } from './pages/AssetPage';
import { DashboardPage } from './pages/DashboardPage';
import { ProvidersPage } from './pages/ProvidersPage';
import { VulnerabilitiesPage } from './pages/VulnerabilitiesPage';
import { VulnerabilityCreatePage } from './pages/VulnerabilityCreatePage';
import { VulnerabilityDetailPage } from './pages/VulnerabilityDetailPage';

const AnalystOrAdminRoute: React.FC<{ children: React.ReactElement }> = ({ children }) => {
  const role = (localStorage.getItem('user_role') || 'VIEWER').trim().toUpperCase();
  if (role !== 'ADMIN' && role !== 'ANALYST') {
    return <Navigate to="/vulnerabilities" replace />;
  }
  return children;
};

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/dashboard" element={<DashboardPage />} />
        <Route path="/assets" element={<AssetsPage />} />
        <Route path="/providers" element={<ProvidersPage />} />
        <Route path="/vulnerabilities" element={<VulnerabilitiesPage />} />
        <Route
          path="/vulnerabilities/new"
          element={
            <AnalystOrAdminRoute>
              <VulnerabilityCreatePage />
            </AnalystOrAdminRoute>
          }
        />
        <Route path="/vulnerabilities/:id" element={<VulnerabilityDetailPage />} />
        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;