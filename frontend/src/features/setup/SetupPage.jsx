import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../../app/authContext.js';
import { AuthLayout } from '../../components/layout/AuthLayout';
import { AuthErrorAlert } from '../../components/ui/AuthErrorAlert';
import { PasswordField } from '../../components/ui/PasswordField';
import { InputField } from '../../components/ui/InputField';

const inputClassName =
  'w-full rounded bg-surface-container-lowest border border-outline-variant px-gutter-md py-gutter-sm font-body text-body-md text-on-surface placeholder:text-outline focus:border-primary focus:ring-1 focus:ring-primary';

export function SetupPage() {
  const { systemStatus, isLoading, setupAdmin } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    workspaceName: 'PulseOps AI',
    environmentLabel: 'Production',
    regionLabel: 'prod · us-east-1',
  });
  const [error, setError] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  if (isLoading) {
    return (
      <AuthLayout subtitle="Initializing workspace">
        <p className="font-body text-body-md text-on-surface-variant">Loading setup status</p>
      </AuthLayout>
    );
  }

  if (!systemStatus?.setupRequired) {
    return <Navigate to="/login" replace />;
  }

  const setField = (field) => (event) => {
    setForm((current) => ({ ...current, [field]: event.target.value }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError(null);
    setIsSubmitting(true);
    try {
      await setupAdmin(form);
      navigate('/overview', { replace: true });
    } catch (requestError) {
      setError(requestError);
    } finally {
      setIsSubmitting(false);
    }
  };

  const fieldError = (field) => error?.errors?.[field];

  return (
    <AuthLayout
      subtitle="Enterprise application monitoring & AI incident response"
      title="Create the first administrator"
    >
      <form onSubmit={handleSubmit} className="flex flex-col gap-gutter-md">
        <AuthErrorAlert error={error} />

        <InputField label="Full name" id="setup-full-name" error={fieldError('fullName')}>
          <input
            id="setup-full-name"
            type="text"
            value={form.fullName}
            onChange={setField('fullName')}
            autoComplete="name"
            placeholder="Elena Vance"
            className={inputClassName}
          />
        </InputField>

        <InputField label="Work email" id="setup-email" error={fieldError('email')}>
          <input
            id="setup-email"
            type="email"
            value={form.email}
            onChange={setField('email')}
            autoComplete="email"
            placeholder="elena.vance@acme-cloud.io"
            className={inputClassName}
          />
        </InputField>

        <PasswordField
          id="setup-password"
          label="Password"
          value={form.password}
          onChange={setField('password')}
          placeholder="Minimum 12 characters"
          error={fieldError('password')}
          autoComplete="new-password"
        />

        <InputField label="Workspace name" id="setup-workspace" error={fieldError('workspaceName')}>
          <input
            id="setup-workspace"
            type="text"
            value={form.workspaceName}
            onChange={setField('workspaceName')}
            className={inputClassName}
          />
        </InputField>

        <div className="grid grid-cols-2 gap-gutter-sm">
          <InputField label="Environment" id="setup-environment" error={fieldError('environmentLabel')}>
            <input
              id="setup-environment"
              type="text"
              value={form.environmentLabel}
              onChange={setField('environmentLabel')}
              className={inputClassName}
            />
          </InputField>

          <InputField label="Region" id="setup-region" error={fieldError('regionLabel')}>
            <input
              id="setup-region"
              type="text"
              value={form.regionLabel}
              onChange={setField('regionLabel')}
              className={inputClassName}
            />
          </InputField>
        </div>

        <button
          type="submit"
          disabled={isSubmitting}
          className="w-full inline-flex items-center justify-center px-gutter-lg py-gutter-sm rounded bg-primary text-on-primary font-label text-label-lg disabled:opacity-60 transition-colors duration-state-change"
        >
          {isSubmitting ? 'Creating workspace...' : 'Create workspace'}
        </button>
      </form>
    </AuthLayout>
  );
}
