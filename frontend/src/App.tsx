import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { Login } from './pages/login';
import { AssetsPage } from './pages/AssetPage';
import { VulnerabilitiesPage } from './pages/VulnerabilitiesPage';
import { VulnerabilityCreatePage } from './pages/VulnerabilityCreatePage';
import { VulnerabilityDetailPage } from './pages/VulnerabilityDetailPage';

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/assets" element={<AssetsPage />} />
        <Route path="/vulnerabilities" element={<VulnerabilitiesPage />} />
        <Route path="/vulnerabilities/new" element={<VulnerabilityCreatePage />} />
        <Route path="/vulnerabilities/:id" element={<VulnerabilityDetailPage />} />
        <Route path="*" element={<Navigate to="/vulnerabilities" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;