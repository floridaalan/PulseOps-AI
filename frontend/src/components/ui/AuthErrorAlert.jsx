export function AuthErrorAlert({ error }) {
  if (!error) {
    return null;
  }

  return (
    <div
      role="alert"
      className="rounded border border-error-container bg-error-container px-gutter-md py-gutter-sm text-on-error-container font-body text-body-md"
    >
      {error.detail || error.message || 'The request could not be completed.'}
    </div>
  );
}
