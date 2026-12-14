import { useEffect, useState } from 'react';
import { getWorkspace, updateWorkspace } from '../../api/workspaceApi';
import { createUser, listUsers, updateUser } from '../../api/userApi';
import { AuthErrorAlert } from '../../components/ui/AuthErrorAlert';
import { InputField } from '../../components/ui/InputField';

const inputClassName =
  'w-full rounded bg-surface-container-lowest border border-outline-variant px-gutter-md py-gutter-sm font-body text-body-md text-on-surface placeholder:text-outline focus:border-primary focus:ring-1 focus:ring-primary';

export function SettingsPage() {
  const [workspace, setWorkspace] = useState(null);
  const [workspaceForm, setWorkspaceForm] = useState({
    name: '',
    environmentLabel: '',
    regionLabel: '',
    registrationEnabled: false,
  });
  const [users, setUsers] = useState([]);
  const [newUser, setNewUser] = useState({
    fullName: '',
    email: '',
    password: '',
    role: 'VIEWER',
  });
  const [error, setError] = useState(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;

    Promise.all([getWorkspace(), listUsers()])
      .then(([workspaceResult, usersResult]) => {
        if (cancelled) return;
        setWorkspace(workspaceResult);
        setWorkspaceForm({
          name: workspaceResult.name,
          environmentLabel: workspaceResult.environmentLabel,
          regionLabel: workspaceResult.regionLabel,
          registrationEnabled: workspaceResult.registrationEnabled,
        });
        setUsers(usersResult);
      })
      .catch((requestError) => {
        if (!cancelled) setError(requestError);
      })
      .finally(() => {
        if (!cancelled) setIsLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, []);

  const setWorkspaceField = (field) => (event) => {
    const value = event.target.type === 'checkbox'
      ? event.target.checked
      : event.target.value;
    setWorkspaceForm((current) => ({ ...current, [field]: value }));
  };

  const saveWorkspace = async (event) => {
    event.preventDefault();
    setError(null);
    try {
      const result = await updateWorkspace(workspaceForm);
      setWorkspace(result);
    } catch (requestError) {
      setError(requestError);
    }
  };

  const setNewUserField = (field) => (event) => {
    setNewUser((current) => ({ ...current, [field]: event.target.value }));
  };

  const provisionUser = async (event) => {
    event.preventDefault();
    setError(null);
    try {
      const created = await createUser(newUser);
      setUsers((current) => [created, ...current]);
      setNewUser({ fullName: '', email: '', password: '', role: 'VIEWER' });
    } catch (requestError) {
      setError(requestError);
    }
  };

  const changeUser = async (userId, field, value) => {
    setError(null);
    try {
      const updated = await updateUser(userId, { [field]: value });
      setUsers((current) => current.map((user) => user.id === userId ? updated : user));
    } catch (requestError) {
      setError(requestError);
    }
  };

  if (isLoading) {
    return (
      <div className="p-gutter-xl">
        <p className="font-body text-body-md text-on-surface-variant">Loading workspace settings</p>
      </div>
    );
  }

  return (
    <div className="max-w-5xl p-gutter-xl flex flex-col gap-gutter-xl">
      <header>
        <h1 className="font-headline text-headline-lg text-on-surface">Workspace settings</h1>
        <p className="font-body text-body-md text-on-surface-variant">
          Manage this PulseOps AI installation and its users.
        </p>
      </header>

      <AuthErrorAlert error={error} />

      <section className="rounded-md border border-outline-variant bg-surface-container p-gutter-xl">
        <h2 className="font-title text-title-lg text-on-surface mb-gutter-lg">Workspace</h2>
        <form onSubmit={saveWorkspace} className="grid grid-cols-2 gap-gutter-md">
          <InputField label="Workspace name" id="workspace-name">
            <input
              id="workspace-name"
              type="text"
              value={workspaceForm.name}
              onChange={setWorkspaceField('name')}
              className={inputClassName}
            />
          </InputField>
          <InputField label="Environment" id="workspace-environment">
            <input
              id="workspace-environment"
              type="text"
              value={workspaceForm.environmentLabel}
              onChange={setWorkspaceField('environmentLabel')}
              className={inputClassName}
            />
          </InputField>
          <InputField label="Region" id="workspace-region">
            <input
              id="workspace-region"
              type="text"
              value={workspaceForm.regionLabel}
              onChange={setWorkspaceField('regionLabel')}
              className={inputClassName}
            />
          </InputField>
          <label className="flex items-center gap-gutter-sm self-end pb-gutter-sm">
            <input
              type="checkbox"
              checked={workspaceForm.registrationEnabled}
              onChange={setWorkspaceField('registrationEnabled')}
              className="rounded border-outline-variant bg-surface-container-lowest text-primary"
            />
            <span className="font-label text-label-md text-on-surface">
              Allow public registration
            </span>
          </label>
          <button
            type="submit"
            className="col-span-2 justify-self-start rounded bg-primary px-gutter-lg py-gutter-sm text-on-primary font-label text-label-md"
          >
            Save workspace
          </button>
        </form>
      </section>

      <section className="rounded-md border border-outline-variant bg-surface-container p-gutter-xl">
        <h2 className="font-title text-title-lg text-on-surface mb-gutter-lg">Users</h2>

        <form onSubmit={provisionUser} className="grid grid-cols-4 gap-gutter-sm mb-gutter-xl">
          <input
            aria-label="New user full name"
            type="text"
            value={newUser.fullName}
            onChange={setNewUserField('fullName')}
            placeholder="Full name"
            className={inputClassName}
          />
          <input
            aria-label="New user email"
            type="email"
            value={newUser.email}
            onChange={setNewUserField('email')}
            placeholder="Email"
            className={inputClassName}
          />
          <input
            aria-label="New user password"
            type="password"
            value={newUser.password}
            onChange={setNewUserField('password')}
            placeholder="Temporary password"
            className={inputClassName}
          />
          <select
            aria-label="New user role"
            value={newUser.role}
            onChange={setNewUserField('role')}
            className={inputClassName}
          >
            <option value="VIEWER">Viewer</option>
            <option value="ENGINEER">Engineer</option>
            <option value="ADMIN">Admin</option>
          </select>
          <button
            type="submit"
            className="col-span-4 justify-self-start rounded bg-primary px-gutter-lg py-gutter-sm text-on-primary font-label text-label-md"
          >
            Add user
          </button>
        </form>

        <div className="overflow-x-auto">
          <table className="w-full border-collapse font-body text-body-md">
            <thead>
              <tr className="border-b border-outline-variant text-left text-on-surface-variant">
                <th className="py-gutter-sm pr-gutter-md">User</th>
                <th className="py-gutter-sm pr-gutter-md">Role</th>
                <th className="py-gutter-sm">Status</th>
              </tr>
            </thead>
            <tbody>
              {users.map((user) => (
                <tr key={user.id} className="border-b border-outline-variant">
                  <td className="py-gutter-md pr-gutter-md">
                    <p className="text-on-surface">{user.fullName}</p>
                    <p className="font-mono text-mono-sm text-outline">{user.email}</p>
                  </td>
                  <td className="py-gutter-md pr-gutter-md">
                    <select
                      aria-label={`Role for ${user.fullName}`}
                      value={user.role}
                      onChange={(event) => changeUser(user.id, 'role', event.target.value)}
                      className="rounded bg-surface-container-lowest border border-outline-variant px-gutter-sm py-gutter-xs text-on-surface"
                    >
                      <option value="VIEWER">Viewer</option>
                      <option value="ENGINEER">Engineer</option>
                      <option value="ADMIN">Admin</option>
                    </select>
                  </td>
                  <td className="py-gutter-md">
                    <select
                      aria-label={`Status for ${user.fullName}`}
                      value={user.status}
                      onChange={(event) => changeUser(user.id, 'status', event.target.value)}
                      className="rounded bg-surface-container-lowest border border-outline-variant px-gutter-sm py-gutter-xs text-on-surface"
                    >
                      <option value="ACTIVE">Active</option>
                      <option value="DISABLED">Disabled</option>
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      {workspace && (
        <p className="font-mono text-mono-sm text-outline">
          Setup completed: {workspace.setupCompleted ? 'Yes' : 'No'}
        </p>
      )}
    </div>
  );
}
