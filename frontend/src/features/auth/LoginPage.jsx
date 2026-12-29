import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../app/authContext.js';
import { AuthLayout } from '../../components/layout/AuthLayout';
import { AuthErrorAlert } from '../../components/ui/AuthErrorAlert';
import { PasswordField } from '../../components/ui/PasswordField';
import { InputField } from '../../components/ui/InputField';

const inputClassName =
  'w-full rounded bg-surface-container-lowest border border-outline-variant px-gutter-md py-gutter-sm font-body text-body-md text-on-surface placeholder:text-outline focus:border-primary focus:ring-1 focus:ring-primary';

export function LoginPage() {
  const { login, register, systemStatus, initializationError } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [mode, setMode] = useState('signin');
  const [form, setForm] = useState({ fullName: '', email: '', password: '' });
  const [error, setError] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const setField = (field) => (event) => {
    setForm((current) => ({ ...current, [field]: event.target.value }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError(null);
    setIsSubmitting(true);
    try {
      if (mode === 'register') {
        await register({
          fullName: form.fullName,
          email: form.email,
          password: form.password,
        });
      } else {
        await login({
          email: form.email,
          password: form.password,
        });
      }
      const destination = location.state?.from?.pathname || '/overview';
      navigate(destination, { replace: true });
    } catch (requestError) {
      setError(requestError);
    } finally {
      setIsSubmitting(false);
    }
  };

  const fieldError = (field) => error?.errors?.[field];
  const registrationEnabled = systemStatus?.registrationEnabled === true;

  return (
    <AuthLayout subtitle="Enterprise application monitoring & AI incident response">
      {registrationEnabled && (
        <div
          role="tablist"
          aria-label="Authentication mode"
          className="grid grid-cols-2 rounded bg-surface-container-lowest border border-outline-variant p-gutter-xs gap-gutter-xs"
        >
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'signin'}
            onClick={() => {
              setMode('signin');
              setError(null);
            }}
            className={`py-gutter-sm rounded font-label text-label-lg transition-colors duration-state-change ${
              mode === 'signin'
                ? 'bg-surface-container-high text-primary'
                : 'text-on-surface-variant hover:text-on-surface'
            }`}
          >
            Sign in
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'register'}
            onClick={() => {
              setMode('register');
              setError(null);
            }}
            className={`py-gutter-sm rounded font-label text-label-lg transition-colors duration-state-change ${
              mode === 'register'
                ? 'bg-surface-container-high text-primary'
                : 'text-on-surface-variant hover:text-on-surface'
            }`}
          >
            Create account
          </button>
        </div>
      )}

      <form onSubmit={handleSubmit} className="flex flex-col gap-gutter-md">
        <AuthErrorAlert error={error || initializationError} />

        {mode === 'register' && (
          <InputField label="Full name" id="register-full-name" error={fieldError('fullName')}>
            <input
              id="register-full-name"
              type="text"
              value={form.fullName}
              onChange={setField('fullName')}
              autoComplete="name"
              placeholder="Elena Vance"
              className={inputClassName}
            />
          </InputField>
        )}

        <InputField label="Work email" id="login-email" error={fieldError('email')}>
          <input
            id="login-email"
            type="email"
            value={form.email}
            onChange={setField('email')}
            autoComplete="email"
            placeholder="elena.vance@acme-cloud.io"
            className={inputClassName}
          />
        </InputField>

        <PasswordField
          id="login-password"
          label="Password"
          value={form.password}
          onChange={setField('password')}
          placeholder={mode === 'register' ? 'Minimum 12 characters' : '••••••••••••'}
          error={fieldError('password')}
          autoComplete={mode === 'register' ? 'new-password' : 'current-password'}
        />

        <button
          type="submit"
          disabled={isSubmitting}
          className="w-full inline-flex items-center justify-center px-gutter-lg py-gutter-sm rounded bg-primary text-on-primary font-label text-label-lg disabled:opacity-60 transition-colors duration-state-change"
        >
          {isSubmitting
            ? (mode === 'register' ? 'Creating account...' : 'Signing in...')
            : (mode === 'register' ? 'Create account' : 'Sign in to workspace')}
        </button>
      </form>
    </AuthLayout>
  );
}
