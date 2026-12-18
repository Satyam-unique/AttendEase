import { describe, it, before, after, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import request from 'supertest';
import {
  setupTestDatabase,
  clearTestDatabase,
  teardownTestDatabase
} from './helpers/testDb.js';

let app;

async function registerStudent(overrides = {}) {
  const res = await request(app)
    .post('/api/auth/register')
    .send({
      name: 'Student',
      email: `s_${Date.now()}_${Math.random().toString(36).slice(2)}@college.edu`,
      studentId: `S_${Date.now()}_${Math.random().toString(36).slice(2)}`,
      password: 'Password123',
      confirmPassword: 'Password123',
      college: 'State University',
      course: 'B.Tech CSE',
      ...overrides
    });
  return res.body.data;
}

describe('Stage 6: Multi-User Isolation, Historical Semesters & Edge Cases', () => {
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

  it('ignores client-supplied userId in request bodies and derives ownership solely from JWT', async () => {
    const victim = await registerStudent({ email: 'victim@college.edu', studentId: 'VIC01' });
    const attacker = await registerStudent({ email: 'attacker@college.edu', studentId: 'ATT01' });

    // Attacker tries to forge userId in semester creation body
    const semRes = await request(app)
      .post('/api/semesters')
      .set('Authorization', `Bearer ${attacker.token}`)
      .send({
        userId: victim.user._id,
        semesterNumber: 1,
        academicYear: '2026-2027'
      });
    assert.equal(semRes.status, 201);
    assert.equal(semRes.body.data.semester.userId, attacker.user._id);

    // Victim still has 0 semesters
    const victimSemesters = await request(app)
      .get('/api/semesters')
      .set('Authorization', `Bearer ${victim.token}`);
    assert.equal(victimSemesters.body.data.semesters.length, 0);
  });

  it('preserves historical semester subjects and attendance when switching active semester', async () => {
    const { token } = await registerStudent();

    // Create Semester 1 and mark 2/2 Present
    const sem1Res = await request(app)
      .post('/api/semesters')
      .set('Authorization', `Bearer ${token}`)
      .send({ semesterNumber: 1, academicYear: '2025-2026' });
    const sem1Id = sem1Res.body.data.semester._id;

    const sub1Res = await request(app)
      .post('/api/subjects')
      .set('Authorization', `Bearer ${token}`)
      .send({
        semesterId: sem1Id,
        subjectName: 'Calculus I',
        subjectCode: 'MA101',
        subjectType: 'Theory'
      });
    const sub1Id = sub1Res.body.data.subject._id;

    await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${token}`)
      .send({
        subjectId: sub1Id,
        date: '2026-01-15',
        classes: [
          { classNumber: 1, status: 'Present' },
          { classNumber: 2, status: 'Present' }
        ]
      });

    // Create and activate Semester 2
    const sem2Res = await request(app)
      .post('/api/semesters')
      .set('Authorization', `Bearer ${token}`)
      .send({ semesterNumber: 2, academicYear: '2025-2026', isActive: true });
    const sem2Id = sem2Res.body.data.semester._id;

    // Active dashboard now shows Semester 2 with 0 subjects
    const activeDash = await request(app)
      .get('/api/dashboard')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(activeDash.body.data.activeSemester._id, sem2Id);
    assert.equal(activeDash.body.data.subjects.length, 0);
    assert.equal(activeDash.body.data.overall.totalClasses, 0);

    // Historical Semester 1 data remains intact
    const oldDash = await request(app)
      .get(`/api/dashboard?semesterId=${sem1Id}`)
      .set('Authorization', `Bearer ${token}`);
    assert.equal(oldDash.body.data.subjects.length, 1);
    assert.equal(oldDash.body.data.overall.presentClasses, 2);
    assert.equal(oldDash.body.data.overall.attendancePercentage, 100);
  });

  it('rejects invalid calendar dates and empty batch arrays cleanly', async () => {
    const { token } = await registerStudent();
    const sem = await request(app)
      .post('/api/semesters')
      .set('Authorization', `Bearer ${token}`)
      .send({ semesterNumber: 1, academicYear: '2026-2027' });
    const sub = await request(app)
      .post('/api/subjects')
      .set('Authorization', `Bearer ${token}`)
      .send({
        semesterId: sem.body.data.semester._id,
        subjectName: 'Physics',
        subjectCode: 'PH101',
        subjectType: 'Theory'
      });

    const badDate = await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${token}`)
      .send({
        subjectId: sub.body.data.subject._id,
        date: '2026-02-31',
        classNumber: 1,
        status: 'Present'
      });
    assert.equal(badDate.status, 400);

    const emptyBatch = await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${token}`)
      .send({
        subjectId: sub.body.data.subject._id,
        date: '2026-12-11',
        classes: []
      });
    assert.equal(emptyBatch.status, 400);
  });
});
