export function AuthLayout({ children, title, subtitle }) {
  return (
    <main className="min-h-screen flex flex-col items-center justify-center p-page-margin bg-surface text-on-surface">
      <div className="w-full max-w-md flex flex-col gap-gutter-xl">
        <header className="flex flex-col items-center text-center gap-gutter-sm">
          <div className="w-11 h-11 rounded-md bg-primary-container text-on-primary-container flex items-center justify-center">
            <span className="material-symbols-outlined text-[24px]" aria-hidden="true">
              query_stats
            </span>
          </div>
          <h1 className="font-headline text-headline-lg text-on-surface">PulseOps AI</h1>
          {subtitle && (
            <p className="font-body text-body-md text-on-surface-variant">{subtitle}</p>
          )}
          {title && (
            <h2 className="font-title text-title-lg text-on-surface">{title}</h2>
          )}
        </header>

        <section
          aria-label="Authentication"
          className="rounded-lg bg-surface-container border border-outline-variant p-gutter-xl flex flex-col gap-gutter-lg"
        >
          {children}
        </section>

        <footer className="text-center">
          <p className="font-mono text-mono-sm text-outline">
            SOC 2 Type II · 99.99% Uptime SLA · TLS 1.3 Encrypted
          </p>
        </footer>
      </div>
    </main>
  );
}
