const baseUrl = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/+$/, '');

export function token() {
  return sessionStorage.getItem('skatecross.token');
}
export function saveToken(value: string | null) {
  if (value) sessionStorage.setItem('skatecross.token', value);
  else sessionStorage.removeItem('skatecross.token');
}

export async function api<T>(
  path: string,
  method = 'GET',
  body?: unknown,
  signal?: AbortSignal,
): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  const accessToken = token();
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const response = await fetch(`${baseUrl}${path}`, {
    method,
    headers,
    signal,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!response.ok) {
    if (response.status === 401 && accessToken) {
      saveToken(null);
      window.dispatchEvent(new Event('session-expired'));
    }
    const error = (await response.json().catch(() => ({}))) as {
      message?: string;
      fieldErrors?: Record<string, string>;
    };
    throw new Error(
      error.fieldErrors
        ? Object.values(error.fieldErrors).join('. ')
        : (error.message ?? `Permintaan gagal (${response.status})`),
    );
  }
  return response.status === 204 || response.headers.get('content-length') === '0'
    ? (undefined as T)
    : await response.text().then((text) => (text ? (JSON.parse(text) as T) : (undefined as T)));
}
