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
      name: 'Schedule Student',
      email: `sched_${Date.now()}_${Math.random().toString(36).slice(2)}@college.edu`,
      studentId: `SCH_${Date.now()}_${Math.random().toString(36).slice(2)}`,
      password: 'Password123',
      confirmPassword: 'Password123',
      college: 'MMMUT Gorakhpur',
      course: 'B.Tech ECE',
      ...overrides
    });
  return res.body.data;
}

describe('Weekly Schedule Upload, Today Schedule & Cancelled Attendance Rules', () => {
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

  it('imports weekly schedule, creates missing subjects, and returns day-specific slots on dashboard', async () => {
    const { token } = await registerStudent();

    const importRes = await request(app)
      .post('/api/schedule/import')
      .set('Authorization', `Bearer ${token}`)
      .send({
        replaceExisting: true,
        slots: [
          {
            day: 'Monday',
            startTime: '09:30',
            endTime: '11:10',
            subjectCode: 'BEC-261',
            subjectName: 'Microprocessor and Applications',
            sessionType: 'Practical',
            room: 'Lab',
            faculty: 'NM'
          },
          {
            day: 'Monday',
            startTime: '11:10',
            endTime: '12:00',
            subjectCode: 'BEC-262',
            subjectName: 'Analog Integrated Circuits',
            sessionType: 'Lecture',
            room: 'L-220',
            faculty: 'VK'
          },
          {
            day: 'Wednesday',
            startTime: '12:00',
            endTime: '12:50',
            subjectCode: 'BEC-259',
            subjectName: 'Electromagnetic Field Theory',
            sessionType: 'Lecture',
            room: 'L-220',
            faculty: 'GDB'
          }
        ]
      });

    assert.equal(importRes.status, 201);
    assert.equal(importRes.body.data.importedCount, 3);
    assert.equal(importRes.body.data.subjectsCreated, 3);

    // 2026-12-21 is Monday -> should return 2 Monday slots
    const monDash = await request(app)
      .get('/api/dashboard?date=2026-12-21')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(monDash.status, 200);
    assert.equal(monDash.body.data.todaySchedule.dayName, 'Monday');
    assert.equal(monDash.body.data.todaySchedule.slots.length, 2);
    assert.equal(monDash.body.data.todaySchedule.slots[0].isMarked, false);

    // 2026-12-23 is Wednesday -> should return 1 Wednesday slot
    const wedDash = await request(app)
      .get('/api/dashboard?date=2026-12-23')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(wedDash.body.data.todaySchedule.dayName, 'Wednesday');
    assert.equal(wedDash.body.data.todaySchedule.slots.length, 1);
    assert.equal(wedDash.body.data.todaySchedule.slots[0].subject.subjectCode, 'BEC-259');
  });

  it('marks scheduled slot Present/Absent/Cancel, locks duplicate slot mark, and excludes Cancelled from percentages', async () => {
    const { token } = await registerStudent();

    await request(app)
      .post('/api/schedule/import')
      .set('Authorization', `Bearer ${token}`)
      .send({
        slots: [
          {
            day: 'Wednesday',
            startTime: '09:30',
            endTime: '11:10',
            subjectCode: 'BEC-262',
            subjectName: 'Analog Integrated Circuits',
            sessionType: 'Practical'
          },
          {
            day: 'Wednesday',
            startTime: '11:10',
            endTime: '12:00',
            subjectCode: 'BEC-262',
            subjectName: 'Analog Integrated Circuits',
            sessionType: 'Lecture'
          },
          {
            day: 'Wednesday',
            startTime: '12:00',
            endTime: '12:50',
            subjectCode: 'BEC-259',
            subjectName: 'Electromagnetic Field Theory',
            sessionType: 'Lecture'
          }
        ]
      });

    const wedDash1 = await request(app)
      .get('/api/dashboard?date=2026-12-23')
      .set('Authorization', `Bearer ${token}`);
    const [slot1, slot2, slot3] = wedDash1.body.data.todaySchedule.slots;

    // slot1 is 09:30-11:10 (100 mins -> classCount = 2), slot2 & slot3 are 50 mins (classCount = 1)
    assert.equal(slot1.classCount, 2);
    assert.equal(slot2.classCount, 1);
    assert.equal(slot3.classCount, 1);

    // Mark slot1 (Practical, 2 classes) Present, slot2 Cancelled, slot3 (1 class) Absent
    const mark1 = await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${token}`)
      .send({ scheduleSlotId: slot1._id, date: '2026-12-23', status: 'Present' });
    assert.equal(mark1.status, 201);
    assert.equal(mark1.body.data.records[0].classCount, 2);

    const mark2 = await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${token}`)
      .send({ scheduleSlotId: slot2._id, date: '2026-12-23', status: 'Cancel' });
    assert.equal(mark2.status, 201);
    assert.equal(mark2.body.data.records[0].status, 'Cancelled');

    const mark3 = await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${token}`)
      .send({ scheduleSlotId: slot3._id, date: '2026-12-23', status: 'Absent' });
    assert.equal(mark3.status, 201);

    // Re-marking slot1 for same date must fail with 409 (locked on home)
    const dupSlot = await request(app)
      .post('/api/attendance')
      .set('Authorization', `Bearer ${token}`)
      .send({ scheduleSlotId: slot1._id, date: '2026-12-23', status: 'Absent' });
    assert.equal(dupSlot.status, 409);

    // Check dashboard stats: Cancelled must NOT count toward totalClasses; 100-min Practical counts as 2!
    // Present = 2 (slot1), Absent = 1 (slot3), Cancelled = 0 -> 2/3 = 66.67%
    const wedDash2 = await request(app)
      .get('/api/dashboard?date=2026-12-23')
      .set('Authorization', `Bearer ${token}`);
    assert.equal(wedDash2.body.data.overall.presentClasses, 2);
    assert.equal(wedDash2.body.data.overall.absentClasses, 1);
    assert.equal(wedDash2.body.data.overall.totalClasses, 3);
    assert.equal(wedDash2.body.data.overall.attendancePercentage, 66.67);

    // All 3 slots show as marked on todaySchedule
    assert.equal(wedDash2.body.data.todaySchedule.slots[0].isMarked, true);
    assert.equal(wedDash2.body.data.todaySchedule.slots[0].markedStatus, 'Present');
    assert.equal(wedDash2.body.data.todaySchedule.slots[1].isMarked, true);
    assert.equal(wedDash2.body.data.todaySchedule.slots[1].markedStatus, 'Cancelled');

    // Separate Manage Attendance (PUT /api/attendance/:id) CAN edit Cancelled -> Present
    const recId2 = mark2.body.data.records[0]._id;
    const updRes = await request(app)
      .put(`/api/attendance/${recId2}`)
      .set('Authorization', `Bearer ${token}`)
      .send({ status: 'Present' });
    assert.equal(updRes.status, 200);

    const wedDash3 = await request(app)
      .get('/api/dashboard?date=2026-12-23')
      .set('Authorization', `Bearer ${token}`);
    // Now 3 Present (2 + 1), 1 Absent, 4 Total = 75%
    assert.equal(wedDash3.body.data.overall.presentClasses, 3);
    assert.equal(wedDash3.body.data.overall.totalClasses, 4);
    assert.equal(wedDash3.body.data.overall.attendancePercentage, 75);
  });
});
