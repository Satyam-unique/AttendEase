import { describe, it, before, after, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import request from 'supertest';
import {
  setupTestDatabase,
  clearTestDatabase,
  teardownTestDatabase
} from './helpers/testDb.js';

let app;

describe('Stage 1: Health & Authentication APIs', () => {
  before(async () => {
    await setupTestDatabase();
    const mod = await import('../src/app.js');
    app = mod.default;
  });

  beforeEach(async () => {
    await clearTestDatabase();
  });

  after(async () => {
    await teardownTestDatabase();
  });

  const validStudent = {
    name: 'Aarav Sharma',
    email: 'aarav.sharma@college.edu',
    studentId: 'CS2026001',
    password: 'StrongPassword123',
    confirmPassword: 'StrongPassword123',
    college: 'National Institute of Technology',
    course: 'B.Tech Computer Science'
  };

  it('GET /api/health returns 200 and connected status', async () => {
    const res = await request(app).get('/api/health');
    assert.equal(res.status, 200);
    assert.equal(res.body.success, true);
    assert.equal(res.body.data.status, 'ok');
    assert.equal(res.body.data.database, 'connected');
  });

  it('POST /api/auth/register creates user, returns JWT, and never exposes passwordHash', async () => {
    const res = await request(app).post('/api/auth/register').send(validStudent);

    assert.equal(res.status, 201);
    assert.equal(res.body.success, true);
    assert.ok(res.body.data.token);
    assert.equal(res.body.data.user.email, validStudent.email.toLowerCase());
    assert.equal(res.body.data.user.studentId, validStudent.studentId);
    assert.equal(res.body.data.user.attendanceTarget, 75);
    assert.equal(res.body.data.user.passwordHash, undefined);
    assert.equal(res.body.data.user.password, undefined);
  });

  it('POST /api/auth/register rejects duplicate email or studentId and mismatched passwords', async () => {
    await request(app).post('/api/auth/register').send(validStudent);

    const dupEmailRes = await request(app)
      .post('/api/auth/register')
      .send({ ...validStudent, studentId: 'CS2026002' });
    assert.equal(dupEmailRes.status, 409);
    assert.equal(dupEmailRes.body.success, false);

    const dupIdRes = await request(app)
      .post('/api/auth/register')
      .send({ ...validStudent, email: 'other@college.edu' });
    assert.equal(dupIdRes.status, 409);
    assert.equal(dupIdRes.body.success, false);

    const mismatchRes = await request(app)
      .post('/api/auth/register')
      .send({
        ...validStudent,
        email: 'new@college.edu',
        studentId: 'CS2026003',
        confirmPassword: 'DifferentPassword'
      });
    assert.equal(mismatchRes.status, 400);
    assert.equal(mismatchRes.body.success, false);
  });

  it('POST /api/auth/login supports both email and studentId identifiers', async () => {
    await request(app).post('/api/auth/register').send(validStudent);

    const emailLogin = await request(app).post('/api/auth/login').send({
      identifier: validStudent.email,
      password: validStudent.password
    });
    assert.equal(emailLogin.status, 200);
    assert.ok(emailLogin.body.data.token);
    assert.equal(emailLogin.body.data.user.passwordHash, undefined);

    const idLogin = await request(app).post('/api/auth/login').send({
      identifier: validStudent.studentId,
      password: validStudent.password
    });
    assert.equal(idLogin.status, 200);
    assert.ok(idLogin.body.data.token);
    assert.equal(idLogin.body.data.user.studentId, validStudent.studentId);

    const badPass = await request(app).post('/api/auth/login').send({
      identifier: validStudent.studentId,
      password: 'WrongPassword'
    });
    assert.equal(badPass.status, 401);
    assert.equal(badPass.body.success, false);
  });

  it('GET /api/auth/me and /api/users/profile require valid JWT and allow profile updates', async () => {
    const unauthRes = await request(app).get('/api/auth/me');
    assert.equal(unauthRes.status, 401);

    const regRes = await request(app).post('/api/auth/register').send(validStudent);
    const token = regRes.body.data.token;

    const meRes = await request(app)
      .get('/api/auth/me')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(meRes.status, 200);
    assert.equal(meRes.body.data.user.email, validStudent.email);

    const updateRes = await request(app)
      .put('/api/users/profile')
      .set('Authorization', `Bearer ${token}`)
      .send({ attendanceTarget: 80, course: 'M.Tech AI' });
    assert.equal(updateRes.status, 200);
    assert.equal(updateRes.body.data.user.attendanceTarget, 80);
    assert.equal(updateRes.body.data.user.course, 'M.Tech AI');
  });
});
