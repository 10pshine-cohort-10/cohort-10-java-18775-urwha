import { useState } from 'react';
import { Link, useLocation } from 'react-router';
import { errorMessage } from '../api/errors';
import { useAuth } from '../auth/AuthContext';
import AuthCard from '../components/AuthCard';
import FormField from '../components/FormField';

export default function LoginPage() {
  const { login } = useAuth();
  const location = useLocation();
  const [form, setForm] = useState({ emailOrPhone: '', password: '' });
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const handleChange = (event) => setForm({ ...form, [event.target.name]: event.target.value });

  async function handleSubmit(event) {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(form.emailOrPhone, form.password); // GuestRoute redirects once logged in
    } catch (err) {
      setError(errorMessage(err));
      setSubmitting(false);
    }
  }

  // Keeps the page the user wanted when switching to register
  const footer = <>No account yet? <Link to="/register" state={location.state}>Create one</Link></>;

  return (
    <AuthCard title="Log in" footer={footer}>
      <form onSubmit={handleSubmit}>
        {error && <p className="form-error" role="alert">{error}</p>}
        <FormField label="Email or phone" name="emailOrPhone" value={form.emailOrPhone} onChange={handleChange}
                   autoComplete="username" required maxLength={254} autoFocus />
        <FormField label="Password" name="password" type="password" value={form.password} onChange={handleChange}
                   autoComplete="current-password" required maxLength={72} />
        <button type="submit" disabled={submitting}>{submitting ? 'Logging in…' : 'Log in'}</button>
      </form>
    </AuthCard>
  );
}
