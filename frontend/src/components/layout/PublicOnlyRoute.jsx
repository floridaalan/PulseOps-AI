import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../../app/authContext';

export function PublicOnlyRoute({ authenticatedTo = '/overview' }) {
  const { isAuthenticated, isLoading, systemStatus } = useAuth();

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-surface text-on-surface">
        Loading session
      </div>
    );
  }

  if (systemStatus?.setupRequired) {
    return <Navigate to="/setup" replace />;
  }

  if (isAuthenticated) {
    return <Navigate to={authenticatedTo} replace />;
  }

  return <Outlet />;
}
