import { Link, Outlet } from 'react-router';
import { useAuth } from '../auth/AuthContext';

/** Header and page frame for logged-in pages. */
export default function AppLayout() {
  const { user, logout } = useAuth();
  return (
    <>
      <header className="app-header">
        <Link to="/contacts" className="brand">Contact Management</Link>
        <div className="header-user">
          <span>{user.firstName} {user.lastName}</span>
          <button type="button" className="button-secondary" onClick={logout}>Log out</button>
        </div>
      </header>
      <main className="app-main">
        <Outlet />
      </main>
    </>
  );
}
