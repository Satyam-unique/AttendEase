/**
 * Calculates attendance percentage and Smart Attendance Calculator metrics.
 * Uses exact base-100 arithmetic to avoid IEEE-754 floating-point drift.
 */
export function calculateAttendanceMetrics(presentClasses, totalClasses, targetPercentage = 75) {
  const P = Math.max(0, Number(presentClasses) || 0);
  const T = Math.max(0, Number(totalClasses) || 0);
  const target = Math.min(100, Math.max(1, Number(targetPercentage) || 75));

  if (T === 0) {
    return {
      presentClasses: 0,
      absentClasses: 0,
      totalClasses: 0,
      attendancePercentage: null,
      status: 'NO_CLASSES',
      calculator: {
        currentPercentage: null,
        targetPercentage: target,
        classesNeeded: 1,
        canMiss: 0,
        isTargetAchieved: false,
        isTargetReachable: true
      }
    };
  }

  const absentClasses = Math.max(0, T - P);
  const rawPercentage = (P / T) * 100;
  const attendancePercentage = Number(rawPercentage.toFixed(2));
  const isTargetAchieved = 100 * P >= target * T;

  let classesNeeded = 0;
  let canMiss = 0;
  let isTargetReachable = true;

  if (isTargetAchieved) {
    classesNeeded = 0;
    canMiss = Math.max(0, Math.floor((100 * P - target * T) / target));
  } else if (target >= 100) {
    // When target is 100% and at least one class was missed (P < T), 100% is unreachable
    classesNeeded = null;
    canMiss = 0;
    isTargetReachable = false;
  } else {
    // x = ceil((R*T - P) / (1 - R)) = ceil((target*T - 100*P) / (100 - target))
    classesNeeded = Math.max(
      1,
      Math.ceil((target * T - 100 * P) / (100 - target))
    );
    canMiss = 0;
  }

  let status = 'SATISFACTORY';
  if (!isTargetAchieved) {
    status = rawPercentage < target - 10 ? 'CRITICAL' : 'WARNING';
  }

  return {
    presentClasses: P,
    absentClasses,
    totalClasses: T,
    attendancePercentage,
    status,
    calculator: {
      currentPercentage: attendancePercentage,
      targetPercentage: target,
      classesNeeded,
      canMiss,
      isTargetAchieved,
      isTargetReachable
    }
  };
}
