import { useAuth } from '../auth/AuthContext';

/** Placeholder until the contact list screen (next PR). */
export default function ContactsPage() {
  const { user } = useAuth();
  return (
    <section className="card">
      <h1>Contacts</h1>
      <p>Welcome, {user.firstName}. Your contacts will appear here.</p>
    </section>
  );
}
