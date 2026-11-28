import { useId } from 'react';

interface FileFieldProps {
  label: string;
  accept: string;
  onChange: (file: File | null) => void;
  error?: string;
}

// A file input with its label and, if there is one, the error message just below it
// (the same idea as FormField, but the value is a File instead of a text).
function FileField({ label, accept, onChange, error }: FileFieldProps) {
  const inputId = useId();
  const errorId = inputId + '-error';
  const hasError = error !== undefined;

  function handleChange(event: React.ChangeEvent<HTMLInputElement>) {
    const files = event.target.files;
    if (files !== null && files.length > 0) {
      onChange(files[0]);
    } else {
      onChange(null);
    }
  }

  return (
    <div className="mb-3">
      <label htmlFor={inputId} className="form-label">
        {label}
      </label>
      <input
        id={inputId}
        type="file"
        accept={accept}
        className={hasError ? 'form-control is-invalid' : 'form-control'}
        onChange={handleChange}
        aria-invalid={hasError}
        aria-describedby={hasError ? errorId : undefined}
      />
      {hasError && (
        <div id={errorId} className="invalid-feedback">
          {error}
        </div>
      )}
    </div>
  );
}

export default FileField;
