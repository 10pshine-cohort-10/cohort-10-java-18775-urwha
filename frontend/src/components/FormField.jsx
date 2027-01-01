import { useId } from 'react';

/** Labeled input with an optional hint and an error message, linked for screen readers. */
export default function FormField({ label, error, hint, ...inputProps }) {
  const id = useId();
  const noteId = `${id}-note`;
  const note = error ?? hint;
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <input id={id} aria-invalid={Boolean(error)} aria-describedby={note ? noteId : undefined} {...inputProps} />
      {note && <small id={noteId} className={error ? 'field-error' : 'field-hint'}>{note}</small>}
    </div>
  );
}
