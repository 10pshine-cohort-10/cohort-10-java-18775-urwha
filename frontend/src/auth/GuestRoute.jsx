import { Navigate, Outlet, useLocation } from 'react-router';
import { useAuth } from './AuthContext';

/** Login and register. Once logged in, go to the page the user wanted, or the contact list. */
export default function GuestRoute() {
  const { user } = useAuth();
  const location = useLocation();
  return user ? <Navigate to={location.state?.from ?? '/contacts'} replace /> : <Outlet />;
}
