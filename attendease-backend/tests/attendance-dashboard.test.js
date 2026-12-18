import { describe, it, before, after, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import request from 'supertest';
import { calculateAttendanceMetrics } from '../src/services/attendanceCalculationService.js';
import {
  setupTestDatabase,
  clearTestDatabase,
  teardownTestDatabase
} from './helpers/testDb.js';

let app;

async function setupUserWithSemesterAndSubjects(overrides = {}) {
  const regRes = await request(app)
    .post('/api/auth/register')
    .send({
      name: 'Student One',
      email: `stu_${Date.now()}_${Math.random().toString(36).slice(2)}@college.edu`,
      studentId: `STU_${Date.now()}_${Math.random().toString(36).slice(2)}`,
      password: 'Password123',
      confirmPassword: 'Password123',
      college: 'Engineering College',
      course: 'CSE',
      ...overrides
    });
  const { token, user } = regRes.body.data;

  const semRes = await request(app)
    .post('/api/semesters')
    .set('Authorization', `Bearer ${token}`)
    .send({ semesterNumber: 5, academicYear: '2026-2027' });
  const semester = semRes.body.data.semester;

  const subARes = await request(app)
    .post('/api/subjects')
    .set('Authorization', `Bearer ${token}`)
    .send({
      semesterId: semester._id,
      subjectName: 'Mathematics',
      subjectCode: 'MA301',
      subjectType: 'Theory'
    });
  const subBRes = await request(app)
    .post('/api/subjects')
    .set('Authorization', `Bearer ${token}`)
    .send({
      semesterId: semester._id,
      subjectName: 'Physics Lab',
      subjectCode: 'PH302',
      subjectType: 'Practical'
    });

  return {
    token,
    user,
    semester,
    subjectA: subARes.body.data.subject,
    subjectB: subBRes.body.data.subject
  };
}

describe('Stage 3: Attendance, Duplicate Prevention, Calculations & Dashboard', () => {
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

  it('Smart Attendance Calculator handles target achieved, deficit, 0 classes, and 100% edge cases', () => {
    // 0 classes
    const empty = calculateAttendanceMetrics(0, 0, 75);
    assert.equal(empty.attendancePercentage, null);
    assert.equal(empty.status, 'NO_CLASSES');

    // 5/10 = 50%, target 75% -> need 10 consecutive (15/20 = 75%)
    const below = calculateAttendanceMetrics(5, 10, 75);
    assert.equal(below.attendancePercentage, 50);
    assert.equal(below.calculator.classesNeeded, 10);
    assert.equal(below.calculator.canMiss, 0);
    assert.equal(below.calculator.isTargetAchieved, false);

    // 9/10 = 90%, target 75% -> can miss 2 (9/12 = 75%)
    const above = calculateAttendanceMetrics(9, 10, 75);
    assert.equal(above.attendancePercentage, 90);
    assert.equal(above.calculator.classesNeeded, 0);
    assert.equal(above.calculator.canMiss, 2);
    assert.equal(above.calculator.isTargetAchieved, true);

    // 9/10 with 100% target -> unreachable
    const unreachable = calculateAttendanceMetrics(9, 10, 100);
    assert.equal(unreachable.calculator.isTargetAchieved, false);
    assert.equal(unreachable.calculator.isTargetReachable, false);
    assert.equal(unreachable.calculator.classesNeeded, null);

    // 10/10 with 100% target -> achieved, 0 can miss
    const perfect = calculateAttendanceMetrics(10, 10, 100);
    assert.equal(perfect.calculator.isTargetAchieved, true);
    assert.equal(perfect.calculator.canMiss, 0);
  });

  it('marks multiple classes on the same day, prevents duplicates atomically, and filters history', async () => {
    const { token, subjectA } = await setupUserWithSemesterAndSubjects();

    const markRes = await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${token}`)
      .send({
        subjectId: subjectA._id,
        date: '2026-12-11',
        classes: [
          { classNumber: 1, status: 'Present' },
          { classNumber: 2, status: 'Present' },
          { classNumber: 3, status: 'Absent' }
        ]
      });
    assert.equal(markRes.status, 201);
    assert.equal(markRes.body.data.records.length, 3);

    // Duplicate attempt (Class 2 already exists, Class 4 is new -> entire batch rejected atomically)
    const dupRes = await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${token}`)
      .send({
        subjectId: subjectA._id,
        date: '2026-12-11',
        classes: [
          { classNumber: 2, status: 'Absent' },
          { classNumber: 4, status: 'Present' }
        ]
      });
    assert.equal(dupRes.status, 409);

    // Confirm Class 4 was NOT partially inserted
    const histRes = await request(app)
      .get(`/api/attendance?month=2026-12&subjectId=${subjectA._id}`)
      .set('Authorization', `Bearer ${token}`);
    assert.equal(histRes.status, 200);
    assert.equal(histRes.body.data.records.length, 3);
  });

  it('computes weighted overall attendance and updates immediately on edit and delete', async () => {
    const { token, subjectA, subjectB } = await setupUserWithSemesterAndSubjects();

    // Empty dashboard check (no divide by zero)
    const emptyDash = await request(app)
      .get('/api/dashboard')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(emptyDash.status, 200);
    assert.equal(emptyDash.body.data.overall.attendancePercentage, null);
    assert.equal(emptyDash.body.data.subjects[0].attendancePercentage, null);

    // Subject A: 9 Present, 1 Absent (10 total = 90%)
    const classesA = Array.from({ length: 10 }, (_, idx) => ({
      classNumber: idx + 1,
      status: idx < 9 ? 'Present' : 'Absent'
    }));
    await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${token}`)
      .send({ subjectId: subjectA._id, date: '2026-12-10', classes: classesA });

    // Subject B: 1 Present, 1 Absent (2 total = 50%)
    const markB = await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${token}`)
      .send({
        subjectId: subjectB._id,
        date: '2026-12-11',
        classes: [
          { classNumber: 1, status: 'Present' },
          { classNumber: 2, status: 'Absent' }
        ]
      });

    // Weighted overall = (9 + 1) / (10 + 2) = 10 / 12 = 83.33% (NOT average (90+50)/2 = 70%)
    const dash1 = await request(app)
      .get('/api/dashboard')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(dash1.status, 200);
    assert.equal(dash1.body.data.overall.presentClasses, 10);
    assert.equal(dash1.body.data.overall.totalClasses, 12);
    assert.equal(dash1.body.data.overall.attendancePercentage, 83.33);
    assert.equal(dash1.body.data.warnings.length, 1);
    assert.equal(dash1.body.data.warnings[0].subjectId, subjectB._id);

    // Edit Subject B Class 2 from Absent -> Present
    const absentRecordId = markB.body.data.records[1]._id;
    const updRes = await request(app)
      .put(`/api/attendance/${absentRecordId}`)
      .set('Authorization', `Bearer ${token}`)
      .send({ status: 'Present' });
    assert.equal(updRes.status, 200);

    const dash2 = await request(app)
      .get('/api/dashboard')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(dash2.body.data.overall.presentClasses, 11);
    assert.equal(dash2.body.data.overall.attendancePercentage, 91.67);
    assert.equal(dash2.body.data.warnings.length, 0);

    // Delete that record -> 10/11 = 90.91%
    const delRes = await request(app)
      .delete(`/api/attendance/${absentRecordId}`)
      .set('Authorization', `Bearer ${token}`);
    assert.equal(delRes.status, 200);

    const subBDash = await request(app)
      .get(`/api/dashboard/subjects/${subjectB._id}`)
      .set('Authorization', `Bearer ${token}`);
    assert.equal(subBDash.status, 200);
    assert.equal(subBDash.body.data.subject.totalClasses, 1);
    assert.equal(subBDash.body.data.subject.attendancePercentage, 100);
  });

  it('prevents cross-user access to attendance records and subject dashboards', async () => {
    const userA = await setupUserWithSemesterAndSubjects({
      email: 'usera@college.edu',
      studentId: 'U-A'
    });
    const userB = await setupUserWithSemesterAndSubjects({
      email: 'userb@college.edu',
      studentId: 'U-B'
    });

    const markA = await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${userA.token}`)
      .send({
        subjectId: userA.subjectA._id,
        date: '2026-12-11',
        classNumber: 1,
        status: 'Present'
      });
    const recordId = markA.body.data.records[0]._id;

    // User B tries to mark, edit, delete, or view User A's records
    const bMark = await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${userB.token}`)
      .send({
        subjectId: userA.subjectA._id,
        date: '2026-12-11',
        classNumber: 2,
        status: 'Absent'
      });
    assert.equal(bMark.status, 404);

    const bUpdate = await request(app)
      .put(`/api/attendance/${recordId}`)
      .set('Authorization', `Bearer ${userB.token}`)
      .send({ status: 'Absent' });
    assert.equal(bUpdate.status, 404);

    const bDelete = await request(app)
      .delete(`/api/attendance/${recordId}`)
      .set('Authorization', `Bearer ${userB.token}`);
    assert.equal(bDelete.status, 404);

    const bSubDash = await request(app)
      .get(`/api/dashboard/subjects/${userA.subjectA._id}`)
      .set('Authorization', `Bearer ${userB.token}`);
    assert.equal(bSubDash.status, 404);
  });
});
