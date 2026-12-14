import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../../app/authContext.js';

export function AppShell() {
  const { user, workspace, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = async () => {
    try {
      await logout();
    } finally {
      navigate('/login', { replace: true });
    }
  };

  return (
    <div className="min-h-screen bg-surface text-on-surface flex">
      <aside className="w-60 shrink-0 border-r border-outline-variant bg-surface-container-low p-gutter-lg flex flex-col">
        <div className="flex items-center gap-gutter-sm pb-gutter-lg border-b border-outline-variant">
          <div className="w-9 h-9 rounded bg-primary-container text-on-primary-container flex items-center justify-center">
            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
              query_stats
            </span>
          </div>
          <div>
            <p className="font-headline text-headline-md text-on-surface">PulseOps AI</p>
            <p className="font-mono text-mono-sm text-outline">
              {workspace?.environmentLabel || 'Production'}
            </p>
          </div>
        </div>

        <nav className="flex-1 flex flex-col gap-gutter-xs pt-gutter-lg" aria-label="Primary">
          <NavLink
            to="/overview"
            className={({ isActive }) =>
              `px-gutter-md py-gutter-sm rounded font-label text-label-md ${
                isActive
                  ? 'bg-surface-container-high text-primary'
                  : 'text-on-surface-variant hover:bg-surface-container hover:text-on-surface'
              }`
            }
          >
            Overview
          </NavLink>
          {user?.role === 'ADMIN' && (
            <NavLink
              to="/settings"
              className={({ isActive }) =>
                `px-gutter-md py-gutter-sm rounded font-label text-label-md ${
                  isActive
                    ? 'bg-surface-container-high text-primary'
                    : 'text-on-surface-variant hover:bg-surface-container hover:text-on-surface'
                }`
              }
            >
              Settings
            </NavLink>
          )}
        </nav>

        <div className="pt-gutter-lg border-t border-outline-variant">
          <p className="font-label text-label-md text-on-surface">{user?.fullName}</p>
          <p className="font-mono text-mono-sm text-outline">{user?.role}</p>
          <button
            type="button"
            onClick={handleLogout}
            className="mt-gutter-md w-full rounded border border-outline-variant px-gutter-md py-gutter-sm font-label text-label-md text-on-surface-variant hover:bg-surface-container-high"
          >
            Sign out
          </button>
        </div>
      </aside>

      <div className="min-w-0 flex-1">
        <header className="h-16 px-gutter-xl border-b border-outline-variant bg-surface flex items-center justify-between">
          <div>
            <p className="font-label text-label-md text-on-surface">
              {workspace?.name || 'PulseOps AI'}
            </p>
            <p className="font-mono text-mono-sm text-outline">
              {workspace?.regionLabel || 'Region unavailable'}
            </p>
          </div>
        </header>
        <main>
          <Outlet />
        </main>
      </div>
    </div>
  );
}
