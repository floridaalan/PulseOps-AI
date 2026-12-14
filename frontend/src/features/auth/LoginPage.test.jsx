import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { LoginPage } from './LoginPage';

const authMocks = vi.hoisted(() => ({
  useAuth: vi.fn(),
}));

vi.mock('../../app/authContext.js', () => ({
  useAuth: authMocks.useAuth,
}));

describe('LoginPage', () => {
  it('logs in with email and password', async () => {
    const login = vi.fn().mockResolvedValue({ accessToken: 'token' });
    authMocks.useAuth.mockReturnValue({
      login,
      register: vi.fn(),
      systemStatus: { registrationEnabled: false },
    });

    render(
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/overview" element={<div>Overview page</div>} />
        </Routes>
      </MemoryRouter>,
    );

    expect(screen.queryByRole('tab', { name: 'Create account' })).not.toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Work email'), {
      target: { value: 'elena@pulseops.io' },
    });
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'StrongPassword!123' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Sign in to workspace' }));

    await waitFor(() => expect(login).toHaveBeenCalledWith({
      email: 'elena@pulseops.io',
      password: 'StrongPassword!123',
    }));
    expect(await screen.findByText('Overview page')).toBeInTheDocument();
  });

  it('shows registration only when workspace policy enables it', async () => {
    const register = vi.fn().mockResolvedValue({ accessToken: 'token' });
    authMocks.useAuth.mockReturnValue({
      login: vi.fn(),
      register,
      systemStatus: { registrationEnabled: true },
    });

    render(
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/overview" element={<div>Overview page</div>} />
        </Routes>
      </MemoryRouter>,
    );

    fireEvent.click(screen.getByRole('tab', { name: 'Create account' }));

    fireEvent.change(screen.getByLabelText('Full name'), {
      target: { value: 'Marcus Chen' },
    });
    fireEvent.change(screen.getByLabelText('Work email'), {
      target: { value: 'marcus@pulseops.io' },
    });
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'ViewerPassword!1234' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Create account' }));

    await waitFor(() => expect(register).toHaveBeenCalledWith({
      fullName: 'Marcus Chen',
      email: 'marcus@pulseops.io',
      password: 'ViewerPassword!1234',
    }));
  });
});
