export function InputField({
  label,
  id,
  error,
  children,
  className = '',
}) {
  return (
    <label htmlFor={id} className={`flex flex-col gap-gutter-xs ${className}`}>
      <span className="font-label text-label-md text-on-surface">{label}</span>
      {children}
      {error && (
        <span role="alert" className="font-body text-body-md text-error">
          {error}
        </span>
      )}
    </label>
  );
}
