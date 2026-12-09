import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { Login } from './pages/login';
import { AssetsPage } from './pages/AssetPage';
import { VulnerabilitiesPage } from './pages/VulnerabilitiesPage';

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/assets" element={<AssetsPage />} />
        <Route path="/vulnerabilities" element={<VulnerabilitiesPage />} />
        <Route path="*" element={<Navigate to="/vulnerabilities" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;