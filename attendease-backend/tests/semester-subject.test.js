import { describe, it, before, after, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import request from 'supertest';
import {
  setupTestDatabase,
  clearTestDatabase,
  teardownTestDatabase
} from './helpers/testDb.js';

let app;

async function registerUser(overrides = {}) {
  const payload = {
    name: 'Test Student',
    email: `student_${Date.now()}_${Math.random().toString(36).slice(2)}@college.edu`,
    studentId: `ID_${Date.now()}_${Math.random().toString(36).slice(2)}`,
    password: 'Password123',
    confirmPassword: 'Password123',
    college: 'Tech University',
    course: 'B.Tech CSE',
    ...overrides
  };
  const res = await request(app).post('/api/auth/register').send(payload);
  return res.body.data;
}

describe('Stage 2: Semesters & Subjects CRUD + Ownership', () => {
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

  it('creates semesters, enforces single active semester per user, edits, and deletes', async () => {
    const { token } = await registerUser();

    // First semester auto-activates
    const sem1Res = await request(app)
      .post('/api/semesters')
      .set('Authorization', `Bearer ${token}`)
      .send({ semesterNumber: 3, academicYear: '2026-2027' });
    assert.equal(sem1Res.status, 201);
    assert.equal(sem1Res.body.data.semester.isActive, true);
    const sem1Id = sem1Res.body.data.semester._id;

    // Second semester with isActive: true deactivates first
    const sem2Res = await request(app)
      .post('/api/semesters')
      .set('Authorization', `Bearer ${token}`)
      .send({ semesterNumber: 4, academicYear: '2026-2027', isActive: true });
    assert.equal(sem2Res.status, 201);
    assert.equal(sem2Res.body.data.semester.isActive, true);
    const sem2Id = sem2Res.body.data.semester._id;

    // Verify only sem2 is active
    const listRes = await request(app)
      .get('/api/semesters')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(listRes.status, 200);
    assert.equal(listRes.body.data.semesters.length, 2);
    const activeOnes = listRes.body.data.semesters.filter((s) => s.isActive);
    assert.equal(activeOnes.length, 1);
    assert.equal(activeOnes[0]._id, sem2Id);

    // Activate sem1 via PATCH
    const actRes = await request(app)
      .patch(`/api/semesters/${sem1Id}/activate`)
      .set('Authorization', `Bearer ${token}`);
    assert.equal(actRes.status, 200);
    assert.equal(actRes.body.data.semester.isActive, true);

    // Edit sem1
    const editRes = await request(app)
      .put(`/api/semesters/${sem1Id}`)
      .set('Authorization', `Bearer ${token}`)
      .send({ academicYear: '2026-27' });
    assert.equal(editRes.status, 200);
    assert.equal(editRes.body.data.semester.academicYear, '2026-27');

    // Delete sem1 -> sem2 becomes active fallback
    const delRes = await request(app)
      .delete(`/api/semesters/${sem1Id}`)
      .set('Authorization', `Bearer ${token}`);
    assert.equal(delRes.status, 200);

    const listAfterDel = await request(app)
      .get('/api/semesters')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(listAfterDel.body.data.semesters.length, 1);
    assert.equal(listAfterDel.body.data.semesters[0]._id, sem2Id);
    assert.equal(listAfterDel.body.data.semesters[0].isActive, true);
  });

  it('creates, lists, updates, and deletes subjects scoped to semesters', async () => {
    const { token } = await registerUser();

    // Cannot create subject without any semester
    const noSemRes = await request(app)
      .post('/api/subjects')
      .set('Authorization', `Bearer ${token}`)
      .send({ subjectName: 'Mathematics', subjectCode: 'MA101', subjectType: 'Theory' });
    assert.equal(noSemRes.status, 400);

    const semRes = await request(app)
      .post('/api/semesters')
      .set('Authorization', `Bearer ${token}`)
      .send({ semesterNumber: 1, academicYear: '2026-2027' });
    const semId = semRes.body.data.semester._id;

    // Create Theory and Practical with same code
    const sub1 = await request(app)
      .post('/api/subjects')
      .set('Authorization', `Bearer ${token}`)
      .send({
        semesterId: semId,
        subjectName: 'Data Structures',
        subjectCode: 'CS201',
        subjectType: 'Theory'
      });
    assert.equal(sub1.status, 201);
    assert.equal(sub1.body.data.subject.subjectCode, 'CS201');
    assert.equal(sub1.body.data.subject.attendancePercentage, null);

    const sub2 = await request(app)
      .post('/api/subjects')
      .set('Authorization', `Bearer ${token}`)
      .send({
        subjectName: 'Data Structures Lab',
        subjectCode: 'CS201',
        subjectType: 'Practical'
      });
    assert.equal(sub2.status, 201);

    // Duplicate same code + same type in same semester fails with 409
    const dupSub = await request(app)
      .post('/api/subjects')
      .set('Authorization', `Bearer ${token}`)
      .send({
        subjectName: 'Data Structures Duplicate',
        subjectCode: 'CS201',
        subjectType: 'Theory'
      });
    assert.equal(dupSub.status, 409);

    // List subjects
    const listRes = await request(app)
      .get('/api/subjects')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(listRes.status, 200);
    assert.equal(listRes.body.data.subjects.length, 2);

    // Update subject
    const sub1Id = sub1.body.data.subject._id;
    const updRes = await request(app)
      .put(`/api/subjects/${sub1Id}`)
      .set('Authorization', `Bearer ${token}`)
      .send({ subjectName: 'Algorithms & Data Structures' });
    assert.equal(updRes.status, 200);
    assert.equal(updRes.body.data.subject.subjectName, 'Algorithms & Data Structures');

    // Delete subject
    const delRes = await request(app)
      .delete(`/api/subjects/${sub1Id}`)
      .set('Authorization', `Bearer ${token}`);
    assert.equal(delRes.status, 200);

    const afterDel = await request(app)
      .get('/api/subjects')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(afterDel.body.data.subjects.length, 1);
  });

  it('enforces strict user ownership on semesters and subjects', async () => {
    const userA = await registerUser({ email: 'a@college.edu', studentId: 'STU-A' });
    const userB = await registerUser({ email: 'b@college.edu', studentId: 'STU-B' });

    const semA = await request(app)
      .post('/api/semesters')
      .set('Authorization', `Bearer ${userA.token}`)
      .send({ semesterNumber: 5, academicYear: '2026-2027' });
    const semAId = semA.body.data.semester._id;

    const subA = await request(app)
      .post('/api/subjects')
      .set('Authorization', `Bearer ${userA.token}`)
      .send({
        semesterId: semAId,
        subjectName: 'Operating Systems',
        subjectCode: 'CS301',
        subjectType: 'Theory'
      });
    const subAId = subA.body.data.subject._id;

    // User B tries to mutate or read User A's semester/subject
    const bListSem = await request(app)
      .get('/api/semesters')
      .set('Authorization', `Bearer ${userB.token}`);
    assert.equal(bListSem.body.data.semesters.length, 0);

    const bUpdateSem = await request(app)
      .put(`/api/semesters/${semAId}`)
      .set('Authorization', `Bearer ${userB.token}`)
      .send({ semesterNumber: 8 });
    assert.equal(bUpdateSem.status, 404);

    const bAddToSemA = await request(app)
      .post('/api/subjects')
      .set('Authorization', `Bearer ${userB.token}`)
      .send({
        semesterId: semAId,
        subjectName: 'Hacked Subject',
        subjectCode: 'HACK101',
        subjectType: 'Theory'
      });
    assert.equal(bAddToSemA.status, 404);

    const bDelSubA = await request(app)
      .delete(`/api/subjects/${subAId}`)
      .set('Authorization', `Bearer ${userB.token}`);
    assert.equal(bDelSubA.status, 404);
  });
});
