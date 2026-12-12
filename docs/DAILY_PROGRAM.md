# 7-Day Boxing Program

The 7-Day Boxing Program lives in its own screen accessible from the Training tab.
The camera training screen opens on the selected day (or your current program day),
and "Ganti Drill" cycles through all seven days followed by the two original drills.

## Weekly Randomization

Each week (every 7 completed sessions) generates a fresh randomized 7-day schedule
seeded by the current week number. Within the same week, the schedule stays consistent
between the program preview and the camera training screen, and follows a weekly
intensity curve from warm-up (Day 1) to peak full-arsenal volume (Day 6) and speed
recovery (Day 7).

## Progression & Levels

- Pressing **Finish Training** after landing at least one punch moves you to the next day.
  After Day 7, the week counter increments and a new randomized 7-day plan begins at Day 1.
- Dojo Points earned in sessions raise your earned level: one level per 100 points,
  up to level 10. Spending points on vouchers does not lower it.
- Fighters can also manually change their active training level (`1..10`) directly in the
  7-Day Program screen; the chosen level is persisted locally and synced to Firestore,
  and immediately scales all rep targets in both the program list and live camera training.
- Each level adds a quarter of the level 1 reps (level 5 is double, level 10 is 3.25 times).

Progress is saved per account; guest progress stays on the device.
