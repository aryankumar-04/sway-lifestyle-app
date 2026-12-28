package com.example.data

/**
 * Starter sample data matching the Stitch designs, dated relative to today.
 * All rows are marked `isSample = true` so the user can clear them from the Profile sheet.
 */
object SampleData {

    fun notes(nowMillis: Long = System.currentTimeMillis()): List<NoteEntity> {
        val today = DateUtils.startOfDayMillis(nowMillis)
        val hour = 3_600_000L
        return listOf(
            NoteEntity(
                title = "Sketch One UIScreen",
                body = "Four app project unfinished — review typography scale, spacing rhythm, and dark surfaces.",
                notebook = "Work",
                tag = "High Priority",
                colorKey = "lavender",
                isPinned = false,
                isShortcut = true,
                isSample = true,
                createdAt = nowMillis - 2 * hour,
                updatedAt = nowMillis - 2 * hour,
            ),
            NoteEntity(
                title = "Review yesterday's designs",
                body = "There are many questions about contrast ratios, card elevation, and bottom pill timing.",
                notebook = "Work",
                tag = "Productive",
                colorKey = "blue",
                isPinned = false,
                isShortcut = false,
                isSample = true,
                createdAt = nowMillis - 8 * hour,
                updatedAt = nowMillis - 5 * hour,
            ),
            NoteEntity(
                title = "Read 10 mins a design article",
                body = "Learn one new layout idea and capture actionable takeaways for the portfolio case study.",
                notebook = "College",
                tag = "Study",
                colorKey = "yellow",
                isPinned = false,
                isShortcut = false,
                isSample = true,
                createdAt = DateUtils.addDays(today, -1) + 10 * hour,
                updatedAt = DateUtils.addDays(today, -1) + 14 * hour,
            ),
            NoteEntity(
                title = "Update color palette",
                body = "Test the new lavender, rose pink, and sunlit yellow gradient across light and dark themes.",
                notebook = "Ideas",
                tag = "Design",
                colorKey = "pink",
                isPinned = false,
                isShortcut = true,
                isSample = true,
                createdAt = DateUtils.addDays(today, -2) + 11 * hour,
                updatedAt = DateUtils.addDays(today, -2) + 16 * hour,
            ),
            NoteEntity(
                title = "Project Ideas",
                body = "Interactive habit rings, offline journaling streaks, and calm weekly planning checklists.",
                notebook = "Ideas",
                tag = "Ideas",
                colorKey = "lavender",
                isPinned = true,
                isShortcut = true,
                isSample = true,
                createdAt = DateUtils.addDays(today, -3) + 9 * hour,
                updatedAt = DateUtils.addDays(today, -2) + 9 * hour,
            ),
            NoteEntity(
                title = "Exam Notes",
                body = "Material 3 spacing tokens, dynamic window insets, and 48dp touch target minimums.",
                notebook = "College",
                tag = "Study",
                colorKey = "blue",
                isPinned = true,
                isShortcut = false,
                isSample = true,
                createdAt = DateUtils.addDays(today, -4) + 15 * hour,
                updatedAt = DateUtils.addDays(today, -3) + 18 * hour,
            ),
            NoteEntity(
                title = "Meeting summary",
                body = "Aligned on launch milestones, offline-first Room persistence, and release optimization.",
                notebook = "Personal",
                tag = "Work",
                colorKey = "lavender",
                isPinned = false,
                isShortcut = false,
                isSample = true,
                createdAt = DateUtils.addDays(today, -1) + 17 * hour,
                updatedAt = DateUtils.addDays(today, -1) + 17 * hour,
            ),
            NoteEntity(
                title = "Reading list",
                body = "Refactoring UI, The Design of Everyday Things, Grid Systems in Graphic Design.",
                notebook = "Personal",
                tag = "Study",
                colorKey = "yellow",
                isPinned = false,
                isShortcut = false,
                isSample = true,
                createdAt = DateUtils.addDays(today, -2) + 20 * hour,
                updatedAt = DateUtils.addDays(today, -2) + 20 * hour,
            ),
        )
    }

    fun tasks(nowMillis: Long = System.currentTimeMillis()): List<TaskEntity> {
        val today = DateUtils.startOfDayMillis(nowMillis)
        val dayM1 = DateUtils.addDays(today, -1)
        val dayM2 = DateUtils.addDays(today, -2)
        val dayM3 = DateUtils.addDays(today, -3)
        val dayP1 = DateUtils.addDays(today, 1)
        val dayP2 = DateUtils.addDays(today, 2)
        val dayP3 = DateUtils.addDays(today, 3)

        return listOf(
            // Today pending
            TaskEntity(
                title = "Design System Audit",
                dueDateMillis = today,
                dueTimeMinutes = 10 * 60 + 30,
                status = TaskStatus.TODO.key,
                tag = "High Priority",
                colorKey = "lavender",
                isSample = true,
                createdAt = nowMillis - 24 * 3_600_000L,
                updatedAt = nowMillis - 20 * 3_600_000L,
            ),
            TaskEntity(
                title = "Client Feedback Review",
                dueDateMillis = today,
                dueTimeMinutes = 14 * 60,
                status = TaskStatus.IN_PROGRESS.key,
                tag = "Work",
                colorKey = "blue",
                isSample = true,
                createdAt = nowMillis - 6 * 3_600_000L,
                updatedAt = nowMillis - 5 * 3_600_000L,
            ),
            TaskEntity(
                title = "Prepare Study Notes",
                dueDateMillis = today,
                dueTimeMinutes = 18 * 60,
                status = TaskStatus.TODO.key,
                tag = "Medium",
                colorKey = "yellow",
                isSample = true,
                createdAt = nowMillis - 4 * 3_600_000L,
                updatedAt = nowMillis - 4 * 3_600_000L,
            ),
            // Upcoming
            TaskEntity(
                title = "Wireframe Login Page",
                dueDateMillis = dayP1,
                dueTimeMinutes = 11 * 60,
                status = TaskStatus.TODO.key,
                tag = "Design",
                colorKey = "lavender",
                isSample = true,
                createdAt = nowMillis - 3 * 3_600_000L,
                updatedAt = nowMillis - 3 * 3_600_000L,
            ),
            TaskEntity(
                title = "Submit Assignment",
                dueDateMillis = dayP2,
                dueTimeMinutes = 17 * 60,
                status = TaskStatus.TODO.key,
                tag = "High Priority",
                colorKey = "pink",
                isSample = true,
                createdAt = nowMillis - 2 * 3_600_000L,
                updatedAt = nowMillis - 2 * 3_600_000L,
            ),
            TaskEntity(
                title = "Team Sync Call",
                dueDateMillis = dayP3,
                dueTimeMinutes = 9 * 60 + 30,
                status = TaskStatus.TODO.key,
                tag = "Meeting",
                colorKey = "blue",
                isSample = true,
                createdAt = nowMillis - 3_600_000L,
                updatedAt = nowMillis - 3_600_000L,
            ),
            // Completed (spanning 4 consecutive days for genuine 4-day streak + Early Bird before 8 AM)
            TaskEntity(
                title = "Update Navigation Icons",
                dueDateMillis = today,
                dueTimeMinutes = 7 * 60 + 15,
                status = TaskStatus.DONE.key,
                tag = "Design",
                colorKey = "lavender",
                completedAt = DateUtils.epochAtTime(today, 7, 20),
                isSample = true,
                createdAt = dayM1,
                updatedAt = DateUtils.epochAtTime(today, 7, 20),
            ),
            TaskEntity(
                title = "Reply to Emails",
                dueDateMillis = today,
                dueTimeMinutes = 9 * 60,
                status = TaskStatus.DONE.key,
                tag = "Work",
                colorKey = "blue",
                completedAt = DateUtils.epochAtTime(today, 9, 10),
                isSample = true,
                createdAt = dayM1,
                updatedAt = DateUtils.epochAtTime(today, 9, 10),
            ),
            TaskEntity(
                title = "Morning Exercise",
                dueDateMillis = dayM1,
                dueTimeMinutes = 7 * 60,
                status = TaskStatus.DONE.key,
                tag = "Health",
                colorKey = "pink",
                completedAt = DateUtils.epochAtTime(dayM1, 7, 45),
                isSample = true,
                createdAt = dayM2,
                updatedAt = DateUtils.epochAtTime(dayM1, 7, 45),
            ),
            TaskEntity(
                title = "Review Color Palette",
                dueDateMillis = dayM2,
                dueTimeMinutes = 15 * 60,
                status = TaskStatus.DONE.key,
                tag = "Design",
                colorKey = "yellow",
                completedAt = DateUtils.epochAtTime(dayM2, 15, 30),
                isSample = true,
                createdAt = dayM3,
                updatedAt = DateUtils.epochAtTime(dayM2, 15, 30),
            ),
            TaskEntity(
                title = "Backup Project Files",
                dueDateMillis = dayM3,
                dueTimeMinutes = 19 * 60,
                status = TaskStatus.DONE.key,
                tag = "Work",
                colorKey = "lavender",
                completedAt = DateUtils.epochAtTime(dayM3, 19, 15),
                isSample = true,
                createdAt = DateUtils.addDays(today, -4),
                updatedAt = DateUtils.epochAtTime(dayM3, 19, 15),
            ),
        )
    }

    fun events(nowMillis: Long = System.currentTimeMillis()): List<EventEntity> {
        val today = DateUtils.startOfDayMillis(nowMillis)
        return listOf(
            EventEntity(
                title = "60min Push-up & Stretching",
                dateMillis = today,
                startMinutes = 8 * 60 + 30,
                endMinutes = 9 * 60 + 30,
                colorKey = "pink",
                notes = "Mobility flow and light morning conditioning.",
                isSample = true,
            ),
            EventEntity(
                title = "Schedule Client Meeting",
                dateMillis = today,
                startMinutes = 11 * 60 + 30,
                endMinutes = 13 * 60,
                isFocusBlock = true,
                colorKey = "blue",
                notes = "Walk through updated design tokens and milestones.",
                isSample = true,
            ),
            EventEntity(
                title = "Break 1hr",
                dateMillis = today,
                startMinutes = 13 * 60,
                endMinutes = 14 * 60,
                isBreak = true,
                colorKey = "lavender",
                notes = "Lunch and screen-free reset.",
                isSample = true,
            ),
            EventEntity(
                title = "Share Concepts with Dev",
                dateMillis = today,
                startMinutes = 14 * 60 + 30,
                endMinutes = 16 * 60 + 30,
                isFocusBlock = true,
                colorKey = "lavender",
                notes = "Hand off Compose specs and animation timings.",
                isSample = true,
            ),
            EventEntity(
                title = "Study Session",
                dateMillis = today,
                startMinutes = 17 * 60,
                endMinutes = 18 * 60 + 30,
                isFocusBlock = true,
                colorKey = "yellow",
                notes = "Read architecture notes and practice sketches.",
                isSample = true,
            ),
            EventEntity(
                title = "Evening Walk",
                dateMillis = today,
                startMinutes = 19 * 60,
                endMinutes = 19 * 60 + 45,
                colorKey = "blue",
                notes = "Unwind outdoors without phone.",
                isSample = true,
            ),
            EventEntity(
                title = "Plan Tomorrow",
                dateMillis = today,
                startMinutes = 21 * 60,
                endMinutes = 21 * 60 + 15,
                colorKey = "pink",
                notes = "Pick top 3 priorities for tomorrow.",
                isSample = true,
            ),
            // Upcoming days
            EventEntity(
                title = "Design Review",
                dateMillis = DateUtils.addDays(today, 2),
                startMinutes = 10 * 60,
                endMinutes = 11 * 60,
                colorKey = "lavender",
                notes = "Quarterly UI review.",
                isSample = true,
            ),
            EventEntity(
                title = "Project Deadline",
                dateMillis = DateUtils.addDays(today, 4),
                startMinutes = 17 * 60,
                endMinutes = 18 * 60,
                colorKey = "pink",
                notes = "Submit final deliverables.",
                isSample = true,
            ),
        )
    }

    fun goals(): List<GoalEntity> = listOf(
        GoalEntity(
            title = "Finish UI Course",
            iconKey = "school",
            colorKey = "lavender",
            currentCount = 7,
            targetCount = 10,
            isSample = true,
        ),
        GoalEntity(
            title = "Read 10 Design Articles",
            iconKey = "menu_book",
            colorKey = "blue",
            currentCount = 4,
            targetCount = 10,
            isSample = true,
        ),
        GoalEntity(
            title = "Build Portfolio App",
            iconKey = "smartphone",
            colorKey = "yellow",
            currentCount = 1,
            targetCount = 4,
            targetAmount = 4.0,
            isSample = true,
        ),
    )

    fun focusSessions(nowMillis: Long = System.currentTimeMillis()): List<FocusSessionEntity> {
        val today = DateUtils.startOfDayMillis(nowMillis)
        // Spread across the last 7 days summing to 12h 30m (750 min)
        val durations = listOf(120, 75, 110, 140, 80, 130, 95)
        return durations.mapIndexed { idx, minutes ->
            FocusSessionEntity(
                dateMillis = DateUtils.addDays(today, -(6 - idx)),
                durationMinutes = minutes,
                isSample = true,
                createdAt = DateUtils.addDays(today, -(6 - idx)) + 11 * 3_600_000L,
            )
        }
    }
}
