import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { ProtectedRoute } from './ProtectedRoute';
import { RoleGuard } from './RoleGuard';

const authMocks = vi.hoisted(() => ({
  useAuth: vi.fn(),
}));

vi.mock('../../app/authContext', () => ({
  useAuth: authMocks.useAuth,
}));

describe('authentication route guards', () => {
  it('redirects unauthenticated users to login', () => {
    authMocks.useAuth.mockReturnValue({
      isLoading: false,
      isAuthenticated: false,
      systemStatus: { setupRequired: false },
    });

    render(
      <MemoryRouter initialEntries={['/overview']}>
        <Routes>
          <Route element={<ProtectedRoute />}>
            <Route path="/overview" element={<div>Overview</div>} />
          </Route>
          <Route path="/login" element={<div>Login page</div>} />
        </Routes>
      </MemoryRouter>,
    );

    expect(screen.getByText('Login page')).toBeInTheDocument();
  });

  it('redirects setup-required installations to setup', () => {
    authMocks.useAuth.mockReturnValue({
      isLoading: false,
      isAuthenticated: false,
      systemStatus: { setupRequired: true },
    });

    render(
      <MemoryRouter initialEntries={['/overview']}>
        <Routes>
          <Route element={<ProtectedRoute />}>
            <Route path="/overview" element={<div>Overview</div>} />
          </Route>
          <Route path="/setup" element={<div>Setup page</div>} />
        </Routes>
      </MemoryRouter>,
    );

    expect(screen.getByText('Setup page')).toBeInTheDocument();
  });

  it('blocks routes for insufficient roles', () => {
    authMocks.useAuth.mockReturnValue({
      user: { role: 'VIEWER' },
    });

    render(
      <MemoryRouter initialEntries={['/settings']}>
        <Routes>
          <Route element={<RoleGuard allowedRoles={['ADMIN']} />}>
            <Route path="/settings" element={<div>Settings page</div>} />
          </Route>
          <Route path="/overview" element={<div>Overview page</div>} />
        </Routes>
      </MemoryRouter>,
    );

    expect(screen.getByText('Overview page')).toBeInTheDocument();
  });
});
