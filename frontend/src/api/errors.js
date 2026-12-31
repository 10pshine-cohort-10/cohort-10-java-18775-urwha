/** Message to show for a failed API call, using the backend's ErrorResponse when there is one. */
export function errorMessage(error) {
  if (!error.response) {
    return 'Cannot reach the server. Check your connection and try again.';
  }
  return error.response.data?.message ?? 'Something went wrong. Please try again.';
}

/** The backend's field errors as { field: message }, e.g. { email: 'must be a well-formed email address' }. */
export function fieldErrors(error) {
  const errors = error.response?.data?.fieldErrors ?? [];
  return Object.fromEntries(errors.map(({ field, message }) => [field, message]));
}
