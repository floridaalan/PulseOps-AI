import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { SetupPage } from './SetupPage';

const authMocks = vi.hoisted(() => ({
  useAuth: vi.fn(),
}));

vi.mock('../../app/authContext.js', () => ({
  useAuth: authMocks.useAuth,
}));

describe('SetupPage', () => {
  it('submits first-administrator setup and navigates to overview', async () => {
    const setupAdmin = vi.fn().mockResolvedValue({ accessToken: 'token' });
    authMocks.useAuth.mockReturnValue({
      isLoading: false,
      systemStatus: { setupRequired: true },
      setupAdmin,
    });

    render(
      <MemoryRouter initialEntries={['/setup']}>
        <Routes>
          <Route path="/setup" element={<SetupPage />} />
          <Route path="/overview" element={<div>Overview page</div>} />
        </Routes>
      </MemoryRouter>,
    );

    fireEvent.change(screen.getByLabelText('Full name'), {
      target: { value: 'Elena Vance' },
    });
    fireEvent.change(screen.getByLabelText('Work email'), {
      target: { value: 'elena@pulseops.io' },
    });
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'StrongAdminPassword!123' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Create workspace' }));

    await waitFor(() => expect(setupAdmin).toHaveBeenCalledWith(expect.objectContaining({
      fullName: 'Elena Vance',
      email: 'elena@pulseops.io',
      password: 'StrongAdminPassword!123',
      workspaceName: 'PulseOps AI',
    })));
    expect(await screen.findByText('Overview page')).toBeInTheDocument();
  });

  it('redirects installations that have completed setup', () => {
    authMocks.useAuth.mockReturnValue({
      isLoading: false,
      systemStatus: { setupRequired: false },
      setupAdmin: vi.fn(),
    });

    render(
      <MemoryRouter initialEntries={['/setup']}>
        <Routes>
          <Route path="/setup" element={<SetupPage />} />
          <Route path="/login" element={<div>Login page</div>} />
        </Routes>
      </MemoryRouter>,
    );

    expect(screen.getByText('Login page')).toBeInTheDocument();
  });
});
