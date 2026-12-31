/** Centered card used by the login and register pages. */
export default function AuthCard({ title, children, footer }) {
  return (
    <main className="auth-page">
      <section className="card auth-card">
        <h1>{title}</h1>
        {children}
        <p className="auth-footer">{footer}</p>
      </section>
    </main>
  );
}
