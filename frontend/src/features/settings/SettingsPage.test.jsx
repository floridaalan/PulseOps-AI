import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { SettingsPage } from './SettingsPage';

const workspaceMocks = vi.hoisted(() => ({
  getWorkspace: vi.fn(),
  updateWorkspace: vi.fn(),
}));

const userMocks = vi.hoisted(() => ({
  createUser: vi.fn(),
  listUsers: vi.fn(),
  updateUser: vi.fn(),
}));

vi.mock('../../api/workspaceApi', () => ({
  getWorkspace: workspaceMocks.getWorkspace,
  updateWorkspace: workspaceMocks.updateWorkspace,
}));

vi.mock('../../api/userApi', () => ({
  createUser: userMocks.createUser,
  listUsers: userMocks.listUsers,
  updateUser: userMocks.updateUser,
}));

describe('SettingsPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('loads and updates workspace settings', async () => {
    workspaceMocks.getWorkspace.mockResolvedValue({
      name: 'PulseOps AI',
      environmentLabel: 'Production',
      regionLabel: 'prod · us-east-1',
      registrationEnabled: false,
      setupCompleted: true,
    });
    userMocks.listUsers.mockResolvedValue([]);
    workspaceMocks.updateWorkspace.mockResolvedValue({
      name: 'Acme SRE',
      environmentLabel: 'Production',
      regionLabel: 'prod · us-east-1',
      registrationEnabled: true,
      setupCompleted: true,
    });

    render(<SettingsPage />);

    const workspaceName = await screen.findByLabelText('Workspace name');
    fireEvent.change(workspaceName, { target: { value: 'Acme SRE' } });
    fireEvent.click(screen.getByRole('checkbox', { name: 'Allow public registration' }));
    fireEvent.click(screen.getByRole('button', { name: 'Save workspace' }));

    await waitFor(() => expect(workspaceMocks.updateWorkspace).toHaveBeenCalledWith({
      name: 'Acme SRE',
      environmentLabel: 'Production',
      regionLabel: 'prod · us-east-1',
      registrationEnabled: true,
    }));
  });

  it('provisions a user and appends it to the table', async () => {
    workspaceMocks.getWorkspace.mockResolvedValue({
      name: 'PulseOps AI',
      environmentLabel: 'Production',
      regionLabel: 'prod · us-east-1',
      registrationEnabled: false,
      setupCompleted: true,
    });
    userMocks.listUsers.mockResolvedValue([]);
    userMocks.createUser.mockResolvedValue({
      id: 'user-1',
      fullName: 'Marcus Chen',
      email: 'marcus@pulseops.io',
      role: 'ENGINEER',
      status: 'ACTIVE',
    });

    render(<SettingsPage />);

    fireEvent.change(await screen.findByLabelText('New user full name'), {
      target: { value: 'Marcus Chen' },
    });
    fireEvent.change(screen.getByLabelText('New user email'), {
      target: { value: 'marcus@pulseops.io' },
    });
    fireEvent.change(screen.getByLabelText('New user password'), {
      target: { value: 'EngineerPassword!123' },
    });
    fireEvent.change(screen.getByLabelText('New user role'), {
      target: { value: 'ENGINEER' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Add user' }));

    await waitFor(() => expect(userMocks.createUser).toHaveBeenCalledWith({
      fullName: 'Marcus Chen',
      email: 'marcus@pulseops.io',
      password: 'EngineerPassword!123',
      role: 'ENGINEER',
    }));
    expect(await screen.findByText('Marcus Chen')).toBeInTheDocument();
  });
});
