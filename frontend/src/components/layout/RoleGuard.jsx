import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../../app/authContext';

export function RoleGuard({ allowedRoles }) {
  const { user } = useAuth();

  if (!user || !allowedRoles.includes(user.role)) {
    return <Navigate to="/overview" replace />;
  }

  return <Outlet />;
}
