/** What the interface reads from the token to decide what to show. The server still checks everything: this only avoids offering buttons that would answer 403. */
export interface Session {
  login: string;
  companyId: number | null;
  roles: string[];
}

export function parseToken(token: string | null): Session | null {
  if (!token) return null;
  const payload = token.split('.')[1];
  if (!payload) return null;
  try {
    const base64 = payload.replace(/-/g, '+').replace(/_/g, '/');
    const claims = JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(base64), c => c.charCodeAt(0))));
    return {
      login: String(claims.sub ?? ''),
      companyId: typeof claims.tenant === 'number' ? claims.tenant : null,
      roles: typeof claims.auth === 'string' ? claims.auth.split(' ').filter(Boolean) : [],
    };
  } catch {
    return null;
  }
}
