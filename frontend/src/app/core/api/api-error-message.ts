import { HttpErrorResponse } from '@angular/common/http';

export function getApiErrorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const body: unknown = error.error;
    if (typeof body === 'string' && body.trim()) {
      return body;
    }
    if (typeof body === 'object' && body !== null && 'message' in body) {
      const message = body.message;
      if (typeof message === 'string' && message.trim()) {
        return message;
      }
    }
    if (error.status === 0) {
      return 'Unable to reach SlotMind. Check that the backend is running at http://localhost:8081.';
    }
    return `The request failed (HTTP ${error.status}). Please try again.`;
  }
  return 'An unexpected error occurred. Please try again.';
}
