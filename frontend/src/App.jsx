import { Navigate, Route, Routes } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { apiFetch } from './api/apiClient';
import { ProtectedRoute } from './components/layout/ProtectedRoute';
import { PublicOnlyRoute } from './components/layout/PublicOnlyRoute';
import { AppShell } from './components/layout/AppShell';
import { RoleGuard } from './components/layout/RoleGuard';
import { SetupPage } from './features/setup/SetupPage';
import { LoginPage } from './features/auth/LoginPage';
import { SettingsPage } from './features/settings/SettingsPage';

function FoundationStatusPage() {
  const { data, isLoading, isError } = useQuery({
    queryKey: ['system', 'status'],
    queryFn: () => apiFetch('/system/status'),
  });

  return (
    <main className="min-h-screen bg-surface text-on-surface flex items-center justify-center p-page-margin">
      <div className="w-full max-w-lg rounded-lg bg-surface-container border border-outline-variant p-gutter-xl flex flex-col gap-gutter-lg">
        <header className="flex items-center justify-between gap-gutter-md pb-gutter-md border-b border-outline-variant">
          <div className="flex items-center gap-gutter-sm">
            <div className="w-9 h-9 rounded bg-primary-container text-on-primary-container flex items-center justify-center">
              <span className="material-symbols-outlined text-[20px]" aria-hidden="true">
                query_stats
              </span>
            </div>
            <div>
              <h1 className="font-headline text-headline-md text-on-surface">PulseOps AI</h1>
              <p className="font-mono text-mono-sm text-outline">Phase 1 · Foundation Shell</p>
            </div>
          </div>

          <span className="inline-flex items-center gap-gutter-xs px-gutter-sm py-gutter-xs rounded-full bg-surface-container-high border border-outline-variant font-label text-label-sm">
            <span
              className={`w-2 h-2 rounded-full ${
                isLoading ? 'bg-warning' : isError ? 'bg-error' : 'bg-success'
              }`}
              aria-hidden="true"
            />
            <span>{isLoading ? 'Connecting' : isError ? 'API Offline' : 'Backend UP'}</span>
          </span>
        </header>

        <section className="flex flex-col gap-gutter-sm">
          <p className="font-body text-body-md text-on-surface-variant">
            Vite + React (JavaScript) + Tailwind CSS foundation initialized using the PulseOps AI Stitch design tokens.
          </p>

          {data && (
            <dl className="grid grid-cols-2 gap-gutter-md rounded bg-surface-container-lowest border border-outline-variant p-gutter-md font-mono text-mono-sm">
              <div>
                <dt className="text-outline">Setup Required</dt>
                <dd className="text-on-surface tabular-nums">{String(data.setupRequired)}</dd>
              </div>
              <div>
                <dt className="text-outline">Demo Mode</dt>
                <dd className="text-on-surface tabular-nums">{String(data.demoMode)}</dd>
              </div>
              <div>
                <dt className="text-outline">Registration</dt>
                <dd className="text-on-surface tabular-nums">{String(data.registrationEnabled)}</dd>
              </div>
              <div>
                <dt className="text-outline">AI Integration</dt>
                <dd className="text-on-surface tabular-nums">
                  {String(data.integrations?.aiEnabled ?? false)}
                </dd>
              </div>
            </dl>
          )}
        </section>
      </div>
    </main>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/setup" element={<SetupPage />} />
      <Route element={<PublicOnlyRoute />}>
        <Route path="/login" element={<LoginPage />} />
      </Route>
      <Route element={<ProtectedRoute />}>
        <Route element={<AppShell />}>
          <Route path="/" element={<Navigate to="/overview" replace />} />
          <Route path="/overview" element={<FoundationStatusPage />} />
          <Route element={<RoleGuard allowedRoles={['ADMIN']} />}>
            <Route path="/settings" element={<SettingsPage />} />
          </Route>
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
