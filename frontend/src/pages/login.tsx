import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import { api } from '../services/api';

interface LoginResponse {
  token: string;
  tokenType?: string;
  expiresIn?: number;
  role?: string;
  user?: {
    id: number;
    username: string;
    fullName?: string;
    email?: string;
    role: string;
    active?: boolean;
  };
}

export const Login: React.FC = () => {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');

    if (!username.trim() || !password.trim()) {
      setError('Por favor, rellenar todos los campos.');
      return;
    }

    setLoading(true);
    try {
      const response = await api.post<LoginResponse>('/auth/login', {
        username: username.trim(),
        password,
      });

      const { token } = response.data;
      const resolvedRole = response.data.user?.role || response.data.role || 'VIEWER';

      if (!token) {
        throw new Error('Respuesta de autenticación incompleta.');
      }

      localStorage.setItem('jwt_token', token);
      localStorage.setItem('user_role', resolvedRole);
      if (response.data.user?.username) {
        localStorage.setItem('username', response.data.user.username);
      }

      navigate('/dashboard');
    } catch (err) {
      if (axios.isAxiosError(err)) {
        if (err.response?.status === 401) {
          setError('Usuario o contraseña incorrectos.');
        } else if (err.response?.data?.message) {
          setError(err.response.data.message);
        } else {
          setError('No se pudo conectar con el servidor de autenticación.');
        }
      } else {
        setError('Ha ocurrido un error inesperado al iniciar sesión.');
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <main
      style={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        backgroundColor: '#0f172a',
        color: '#f8fafc',
        padding: '1rem',
      }}
    >
      <section
        aria-labelledby="login-title"
        style={{
          width: '100%',
          maxWidth: '400px',
          backgroundColor: '#1e293b',
          padding: '2rem',
          borderRadius: '8px',
          border: '1px solid #334155',
          boxShadow: '0 10px 25px rgba(0, 0, 0, 0.35)',
        }}
      >
        <h1
          id="login-title"
          style={{
            fontSize: '1.5rem',
            fontWeight: 700,
            textAlign: 'center',
            marginBottom: '1.5rem',
            color: '#ffffff',
          }}
        >
          VulnFollowUp - Iniciar Sesión
        </h1>

        {error && (
          <div
            role="alert"
            style={{
              backgroundColor: '#7f1d1d',
              color: '#fecaca',
              border: '1px solid #ef4444',
              padding: '0.75rem',
              borderRadius: '6px',
              marginBottom: '1rem',
              fontSize: '0.9rem',
              textAlign: 'center',
            }}
          >
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} noValidate>
          <div style={{ marginBottom: '1rem' }}>
            <label
              htmlFor="username"
              style={{ display: 'block', marginBottom: '0.4rem', fontWeight: 600, color: '#e2e8f0' }}
            >
              Usuario:
            </label>
            <input
              id="username"
              name="username"
              type="text"
              autoComplete="username"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              disabled={loading}
              aria-invalid={Boolean(error && !username.trim())}
              style={{
                width: '100%',
                padding: '0.65rem',
                borderRadius: '6px',
                border: '1px solid #475569',
                backgroundColor: '#0f172a',
                color: '#ffffff',
                fontSize: '1rem',
                boxSizing: 'border-box',
              }}
            />
          </div>

          <div style={{ marginBottom: '1.5rem' }}>
            <label
              htmlFor="password"
              style={{ display: 'block', marginBottom: '0.4rem', fontWeight: 600, color: '#e2e8f0' }}
            >
              Contraseña:
            </label>
            <input
              id="password"
              name="password"
              type="password"
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              disabled={loading}
              aria-invalid={Boolean(error && !password.trim())}
              style={{
                width: '100%',
                padding: '0.65rem',
                borderRadius: '6px',
                border: '1px solid #475569',
                backgroundColor: '#0f172a',
                color: '#ffffff',
                fontSize: '1rem',
                boxSizing: 'border-box',
              }}
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            style={{
              width: '100%',
              padding: '0.75rem',
              borderRadius: '6px',
              border: 'none',
              backgroundColor: loading ? '#1d4ed8' : '#2563eb',
              color: '#ffffff',
              fontWeight: 700,
              fontSize: '1rem',
              cursor: loading ? 'not-allowed' : 'pointer',
            }}
          >
            {loading ? 'Iniciando sesión...' : 'Entrar'}
          </button>
        </form>
      </section>
    </main>
  );
};

export default Login;