import { describe, expect, it } from 'vitest';
import { parseToken } from './token';

const jwt = (claims: object) => `header.${btoa(JSON.stringify(claims)).replace(/=+$/, '').replace(/\+/g, '-').replace(/\//g, '_')}.signature`;

describe('token claims', () => {
  it('reads the user, the company and the roles the server put in the token', () => {
    const session = parseToken(jwt({ sub: 'dueno-norte', tenant: 7, auth: 'ROLE_USER ROLE_OWNER' }));

    expect(session).toEqual({ login: 'dueno-norte', companyId: 7, roles: ['ROLE_USER', 'ROLE_OWNER'] });
  });

  it('has no company when the token carries no tenant', () => {
    expect(parseToken(jwt({ sub: 'admin', auth: 'ROLE_ADMIN ROLE_USER' }))?.companyId).toBeNull();
  });

  it('returns null for anything that is not a token', () => {
    expect(parseToken('not-a-token')).toBeNull();
    expect(parseToken('a.@@@.c')).toBeNull();
    expect(parseToken(null)).toBeNull();
  });
});
