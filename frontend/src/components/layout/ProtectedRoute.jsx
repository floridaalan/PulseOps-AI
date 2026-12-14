import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../../app/authContext';

export function ProtectedRoute({ redirectTo = '/login' }) {
  const { isAuthenticated, isLoading, systemStatus } = useAuth();
  const location = useLocation();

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

  if (!isAuthenticated) {
    return <Navigate to={redirectTo} replace state={{ from: location }} />;
  }

  return <Outlet />;
}
