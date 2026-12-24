import { describe, it, before } from 'node:test';
import assert from 'node:assert/strict';
import request from 'supertest';

let app;

describe('Stage 1: HTTP, Validation, Security & Health (No-DB Smoke Tests)', () => {
  before(async () => {
    process.env.NODE_ENV = 'test';
    process.env.JWT_SECRET = 'test_jwt_secret_for_attendease_integration_tests_32chars';
    const mod = await import('../src/app.js');
    app = mod.default;
  });

  it('GET /api/health returns 200 with structured response', async () => {
    const res = await request(app).get('/api/health');
    assert.equal(res.status, 200);
    assert.equal(res.body.success, true);
    assert.equal(res.body.data.status, 'ok');
    assert.ok(['connected', 'connecting', 'disconnected'].includes(res.body.data.database));
  });

  it('POST /api/auth/register rejects invalid or incomplete payloads with 400', async () => {
    const res = await request(app).post('/api/auth/register').send({
      name: 'A',
      email: 'not-an-email',
      password: '123',
      confirmPassword: '456'
    });
    assert.equal(res.status, 400);
    assert.equal(res.body.success, false);
    assert.ok(Array.isArray(res.body.errors));
  });

  it('POST /api/auth/login rejects missing credentials with 400', async () => {
    const res = await request(app).post('/api/auth/login').send({
      identifier: '',
      password: ''
    });
    assert.equal(res.status, 400);
    assert.equal(res.body.success, false);
  });

  it('GET /api/auth/me rejects missing or malformed Bearer token with 401', async () => {
    const noAuth = await request(app).get('/api/auth/me');
    assert.equal(noAuth.status, 401);
    assert.equal(noAuth.body.success, false);

    const badToken = await request(app)
      .get('/api/auth/me')
      .set('Authorization', 'Bearer invalid.jwt.token');
    assert.equal(badToken.status, 401);
    assert.equal(badToken.body.success, false);
  });

  it('Unknown routes return 404 JSON response', async () => {
    const res = await request(app).get('/api/does-not-exist');
    assert.equal(res.status, 404);
    assert.equal(res.body.success, false);
  });
});
