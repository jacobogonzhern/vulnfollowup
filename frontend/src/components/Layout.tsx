import React from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';

interface LayoutProps {
  children: React.ReactNode;
}

export const Layout: React.FC<LayoutProps> = ({ children }) => {
  const navigate = useNavigate();
  const location = useLocation();
  const role = localStorage.getItem('user_role') || 'VIEWER';

  const handleLogout = () => {
    localStorage.removeItem('jwt_token');
    localStorage.removeItem('user_role');
    navigate('/login');
  };

  return (
    <div style={{ display: 'flex', minHeight: '100vh' }}>
      <aside
        aria-label="Menú principal"
        style={{ width: '240px', backgroundColor: '#0f172a', color: '#f8fafc', padding: '1.5rem' }}
      >
        <h1 style={{ fontSize: '1.25rem', marginBottom: '0.5rem' }}>VulnFollowUp</h1>
        <p style={{ fontSize: '0.85rem', color: '#cbd5e1', marginBottom: '2rem' }}>
          Rol activo: <strong>{role}</strong>
        </p>

        <nav>
          <ul style={{ listStyle: 'none', padding: 0, display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
            <li>
              <Link to="/dashboard" style={{ color: location.pathname === '/dashboard' ? '#38bdf8' : '#f8fafc', textDecoration: 'none' }}>
                Dashboard
              </Link>
            </li>
            <li>
              <Link to="/vulnerabilities" style={{ color: location.pathname === '/vulnerabilities' ? '#38bdf8' : '#f8fafc', textDecoration: 'none' }}>
                Vulnerabilidades
              </Link>
            </li>
            <li>
              <Link to="/assets" style={{ color: location.pathname === '/assets' ? '#38bdf8' : '#f8fafc', fontWeight: 'bold', textDecoration: 'none' }}>
                Activos
              </Link>
            </li>
            <li>
              <Link to="/providers" style={{ color: location.pathname === '/providers' ? '#38bdf8' : '#f8fafc', textDecoration: 'none' }}>
                Proveedores TIC
              </Link>
            </li>
          </ul>
        </nav>

        <button
          onClick={handleLogout}
          style={{
            marginTop: '3rem', width: '100%', padding: '0.6rem',
            backgroundColor: '#334155', color: '#f8fafc', border: '1px solid #475569',
            borderRadius: '4px', cursor: 'pointer'
          }}
        >
          Cerrar sesión
        </button>
      </aside>

      <main style={{ flex: 1, padding: '2rem', backgroundColor: '#f8fafc', color: '#0f172a' }}>
        {children}
      </main>
    </div>
  );
};