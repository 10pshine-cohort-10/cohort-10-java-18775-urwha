import { useState } from 'react';
import { Link, useLocation } from 'react-router';
import { errorMessage, fieldErrors } from '../api/errors';
import { useAuth } from '../auth/AuthContext';
import AuthCard from '../components/AuthCard';
import FormField from '../components/FormField';

const EMPTY = { firstName: '', lastName: '', email: '', phone: '', password: '', confirmPassword: '' };

/** Checks the browser can't express with input attributes. */
function validate(form) {
  const errors = {};
  if (!form.email.trim() && !form.phone.trim()) {
    errors.email = 'Enter an email, a phone number, or both';
  }
  if (form.password !== form.confirmPassword) {
    errors.confirmPassword = 'Passwords do not match';
  }
  return errors;
}

export default function RegisterPage() {
  const { register } = useAuth();
  const location = useLocation();
  const [form, setForm] = useState(EMPTY);
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const handleChange = (event) => setForm({ ...form, [event.target.name]: event.target.value });

  async function handleSubmit(event) {
    event.preventDefault();
    setError(null);
    const found = validate(form);
    setErrors(found);
    if (Object.keys(found).length > 0) {
      return;
    }
    setSubmitting(true);
    try {
      const { firstName, lastName, email, phone, password } = form;
      await register({ firstName, lastName, email, phone, password }); // GuestRoute redirects once logged in
    } catch (err) {
      const fromServer = fieldErrors(err);
      // The backend reports "neither email nor phone" as emailOrPhoneProvided; show it under email
      setErrors({ email: fromServer.emailOrPhoneProvided, ...fromServer });
      setError(Object.keys(fromServer).length > 0 ? null : errorMessage(err));
      setSubmitting(false);
    }
  }

  const field = (name) => ({ name, value: form[name], onChange: handleChange, error: errors[name] });

  // Keeps the page the user wanted when switching to login
  const footer = <>Already registered? <Link to="/login" state={location.state}>Log in</Link></>;

  return (
    <AuthCard title="Create account" footer={footer}>
      <form onSubmit={handleSubmit}>
        {error && <p className="form-error" role="alert">{error}</p>}
        <div className="field-row">
          <FormField label="First name" {...field('firstName')} autoComplete="given-name" required maxLength={50}
                     autoFocus />
          <FormField label="Last name" {...field('lastName')} autoComplete="family-name" required maxLength={50} />
        </div>
        <FormField label="Email" type="email" {...field('email')} autoComplete="email" maxLength={254}
                   hint="Email, phone or both; you can log in with either" />
        <FormField label="Phone" type="tel" {...field('phone')} autoComplete="tel" pattern="\+?\d{7,15}"
                   title="7 to 15 digits, optionally starting with +" placeholder="+923001234567" />
        <FormField label="Password" type="password" {...field('password')} autoComplete="new-password" required
                   minLength={8} hint="At least 8 characters, with a letter and a digit" />
        <FormField label="Confirm password" type="password" {...field('confirmPassword')}
                   autoComplete="new-password" required />
        <button type="submit" disabled={submitting}>{submitting ? 'Creating account…' : 'Create account'}</button>
      </form>
    </AuthCard>
  );
}
