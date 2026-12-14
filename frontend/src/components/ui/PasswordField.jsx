import { useState } from 'react';
import { InputField } from './InputField';

export function PasswordField({
  id,
  label,
  value,
  onChange,
  placeholder = '••••••••••••',
  error,
  autoComplete = 'current-password',
}) {
  const [isVisible, setIsVisible] = useState(false);

  return (
    <InputField label={label} id={id} error={error}>
      <div className="relative flex items-center">
        <input
          id={id}
          type={isVisible ? 'text' : 'password'}
          value={value}
          onChange={onChange}
          autoComplete={autoComplete}
          placeholder={placeholder}
          className="w-full rounded bg-surface-container-lowest border border-outline-variant px-gutter-md py-gutter-sm pr-10 font-body text-body-md text-on-surface placeholder:text-outline focus:border-primary focus:ring-1 focus:ring-primary"
        />
        <button
          type="button"
          onClick={() => setIsVisible((current) => !current)}
          aria-label={isVisible ? 'Hide password' : 'Show password'}
          className="absolute right-gutter-sm text-outline hover:text-on-surface"
        >
          <span className="material-symbols-outlined text-[18px]" aria-hidden="true">
            {isVisible ? 'visibility_off' : 'visibility'}
          </span>
        </button>
      </div>
    </InputField>
  );
}
