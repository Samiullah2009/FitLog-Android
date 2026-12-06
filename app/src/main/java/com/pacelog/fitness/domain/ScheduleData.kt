package com.pacelog.fitness.domain

import androidx.compose.runtime.Immutable

enum class PlanCategory(val badgeLabel: String) {
    INTERVALS("Intervals"),
    RECOVERY("Recovery"),
    JOG("Aerobic Jog"),
    REST("Rest Day"),
    TEST("Test Day")
}

@Immutable
data class PaceBenchmark(
    val metric: String,
    val requiredMinimum: String,
    val targetBuffer: String,
    val trackEquivalent: String
)

@Immutable
data class ScheduleDayPlan(
    val day: Int,
    val phaseNumber: Int,
    val phaseTitle: String,
    val sessionFocus: String,
    val category: PlanCategory,
    val warmUp: String? = null,
    val mainWorkout: String,
    val targetPace: String? = null,
    val restOrNote: String? = null,
    val isRestDay: Boolean = false,
    val isTestDay: Boolean = false
) {
    val prescription: String
        get() = listOfNotNull(
            warmUp?.let { "Warm-up: $it" },
            mainWorkout,
            targetPace?.let { "Pace: $it" },
            restOrNote
        ).joinToString(" · ")
}

@Immutable
data class LapSplitStrategy(
    val lap: String,
    val targetSplit: String,
    val cumulativeClock: String,
    val focus: String
)

@Immutable
data class KeyMetricTile(
    val label: String,
    val value: String
)

@Immutable
data class BreathingRule(
    val title: String,
    val detail: String
)

object ScheduleData {
    // Schedule #1 — 25-Day 1.6 km Running Test Preparation Plan (Days 3–25)
    const val PLAN_TITLE = "1.6 km Running Test Preparation Plan"
    const val PLAN_SUBTITLE = "25-Day Countdown Schedule · Days 3 to 25"
    const val TARGET_STANDARD = "Target Standard: 1,600 meters (4 × 400m track laps) under 7:59 cutoff"
    const val BASELINE_NOTE =
        "Days 1 and 2 established initial baseline movement (3 km and 4 km jog-walk sessions). Starting on Day 3, training shifts to controlled pacing so your cardiovascular system adapts without early exhaustion."
    const val WARMUP_RULE =
        "Always begin interval days with a 5-minute brisk walk and dynamic leg swings before running at target speed."
    const val FIRST_LAP_WARNING =
        "Critical Warning — Avoid the First-Lap Trap: Adrenaline at the starting whistle causes most candidates to sprint the first 200–300m. Running Lap 1 in 1:35 floods your muscles with lactate and causes severe breathlessness by Lap 3. Hold back deliberately for the first 400m so your aerobic system settles into a sustainable rhythm."

    val benchmarks = listOf(
        PaceBenchmark("Total Distance & Time", "1.6 km in 7:59", "1.6 km in 7:35 – 7:45", "4 full laps on a 400m track"),
        PaceBenchmark("Average Speed", "12.02 km/h", "12.4 – 12.7 km/h", "Set treadmill to 12.5 – 13.0 km/h"),
        PaceBenchmark("Per-Kilometer Pace", "4:59 / km", "4:45 – 4:50 / km", "2.5 laps in ~4:48"),
        PaceBenchmark("400m Lap Split", "1:59.7 per lap", "1:54 – 1:56 per lap", "100m every 28.5 – 29.0 sec")
    )

    val lapSplits = listOf(
        LapSplitStrategy("Lap 1 (400m)", "1:56 – 1:58", "1:56 – 1:58", "Controlled start. Let sprinters go ahead. Use a 3-step inhale / 2-step exhale rhythm."),
        LapSplitStrategy("Lap 2 (800m)", "1:56 – 1:58", "3:52 – 3:56", "Lock onto steady stride length. Relax shoulders and jaw; exhale fully on every breath."),
        LapSplitStrategy("Lap 3 (1,200m)", "1:56 – 1:58", "5:48 – 5:54", "Mental grit lap. Pass fading runners while maintaining exact form and cadence."),
        LapSplitStrategy("Lap 4 (1,600m)", "1:48 – 1:54", "7:36 – 7:48", "Switch to 2-step inhale / 2-step exhale. Drive arms and push all-out in the final 250m.")
    )

    val essentialRules = listOf(
        "Never skip the pre-test warm-up (Day 25): Stepping onto the start line cold forces your heart and lungs to absorb a sudden oxygen deficit in the first 2 minutes. A light 5-minute jog 15 minutes prior primes oxygen delivery before the whistle blows.",
        "Respect the taper (Days 21–24): Fitness cannot be built in the final 4 days—hard running during taper week only adds leg heaviness.",
        "Stop if sharp pain occurs: Mild muscle soreness is normal, but sharp shin, knee, or Achilles pain requires an extra rest day immediately."
    )

    private const val P1 = "Phase 1 · Pacing Control & Foundation"
    private const val P2 = "Phase 2 · Extending Work Blocks"
    private const val P3 = "Phase 3 · Race-Specific Simulation"
    private const val P4 = "Phase 4 · Taper & Peak Sharpening"

    val days = listOf(
        // Phase 1 (Days 3–7)
        ScheduleDayPlan(
            day = 3, phaseNumber = 1, phaseTitle = P1,
            sessionFocus = "Short Pace Repeats", category = PlanCategory.INTERVALS,
            warmUp = "5 min brisk walk + dynamic leg swings",
            mainWorkout = "Run 6 × 400m (or 2 min intervals)",
            targetPace = "12.5 km/h (1:55 per lap)",
            restOrNote = "90 sec walk rest between reps · Do not sprint rep 1"
        ),
        ScheduleDayPlan(
            day = 4, phaseNumber = 1, phaseTitle = P1,
            sessionFocus = "Active Recovery", category = PlanCategory.RECOVERY,
            mainWorkout = "20–25 min easy walk",
            restOrNote = "Light calf and hamstring stretching"
        ),
        ScheduleDayPlan(
            day = 5, phaseNumber = 1, phaseTitle = P1,
            sessionFocus = "Easy Aerobic Jog", category = PlanCategory.JOG,
            mainWorkout = "15–18 min continuous slow jog",
            targetPace = "8–9 km/h (conversational pace, no gasping)"
        ),
        ScheduleDayPlan(
            day = 6, phaseNumber = 1, phaseTitle = P1,
            sessionFocus = "Short Pace Repeats", category = PlanCategory.INTERVALS,
            warmUp = "5 min brisk walk + dynamic leg swings",
            mainWorkout = "Run 7 × 400m (or 2 min intervals)",
            targetPace = "12.5 km/h (1:55 per lap)",
            restOrNote = "90 sec walk rest between reps"
        ),
        ScheduleDayPlan(
            day = 7, phaseNumber = 1, phaseTitle = P1,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "Complete rest from running",
            restOrNote = "Focus on hydration and sleep",
            isRestDay = true
        ),

        // Phase 2 (Days 8–14)
        ScheduleDayPlan(
            day = 8, phaseNumber = 2, phaseTitle = P2,
            sessionFocus = "Medium Repeats", category = PlanCategory.INTERVALS,
            warmUp = "5 min walk + 2 × 80m strides",
            mainWorkout = "Run 3 × 800m (or 4 min blocks)",
            targetPace = "12.2–12.5 km/h (3:52–3:58 per 800m)",
            restOrNote = "2 min walk rest between reps"
        ),
        ScheduleDayPlan(
            day = 9, phaseNumber = 2, phaseTitle = P2,
            sessionFocus = "Active Recovery", category = PlanCategory.RECOVERY,
            mainWorkout = "20 min easy walk + mobility work"
        ),
        ScheduleDayPlan(
            day = 10, phaseNumber = 2, phaseTitle = P2,
            sessionFocus = "Steady Aerobic Jog", category = PlanCategory.JOG,
            mainWorkout = "20–25 min continuous slow jog without stopping",
            targetPace = "8.5–9.5 km/h",
            restOrNote = "Builds cardiac stroke volume"
        ),
        ScheduleDayPlan(
            day = 11, phaseNumber = 2, phaseTitle = P2,
            sessionFocus = "Medium Repeats", category = PlanCategory.INTERVALS,
            warmUp = "5 min walk + dynamic leg swings",
            mainWorkout = "Run 3 × 800m (or 4 min blocks)",
            targetPace = "12.3–12.5 km/h",
            restOrNote = "90 sec walk rest between reps"
        ),
        ScheduleDayPlan(
            day = 12, phaseNumber = 2, phaseTitle = P2,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "Complete rest before Week 2 checkpoint run",
            isRestDay = true
        ),
        ScheduleDayPlan(
            day = 13, phaseNumber = 2, phaseTitle = P2,
            sessionFocus = "Checkpoint Run", category = PlanCategory.INTERVALS,
            warmUp = "6 min walk/jog",
            mainWorkout = "Run 1.2 km (3 laps) continuous at target pace",
            targetPace = "Aim for 5:45–5:55 total",
            restOrNote = "Cool down 5 min walk"
        ),
        ScheduleDayPlan(
            day = 14, phaseNumber = 2, phaseTitle = P2,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "Complete rest and gentle stretching",
            isRestDay = true
        ),

        // Phase 3 (Days 15–20)
        ScheduleDayPlan(
            day = 15, phaseNumber = 3, phaseTitle = P3,
            sessionFocus = "Broken 1.6 km", category = PlanCategory.INTERVALS,
            warmUp = "5 min walk + dynamic leg swings",
            mainWorkout = "1,000m run → 90 sec walk → 600m run",
            targetPace = "1,000m in 4:50 · 600m in 2:50",
            restOrNote = "Focus on steady breathing on the 600m finish"
        ),
        ScheduleDayPlan(
            day = 16, phaseNumber = 3, phaseTitle = P3,
            sessionFocus = "Active Recovery", category = PlanCategory.RECOVERY,
            mainWorkout = "20 min walk or 12 min very light recovery jog"
        ),
        ScheduleDayPlan(
            day = 17, phaseNumber = 3, phaseTitle = P3,
            sessionFocus = "Speed Maintenance", category = PlanCategory.INTERVALS,
            warmUp = "5 min walk + dynamic leg swings",
            mainWorkout = "Run 5 × 400m",
            targetPace = "12.8–13.0 km/h (1:50–1:52 per lap)",
            restOrNote = "2 min walk rest between reps"
        ),
        ScheduleDayPlan(
            day = 18, phaseNumber = 3, phaseTitle = P3,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "Complete rest to prepare for full-distance rehearsal",
            isRestDay = true
        ),
        ScheduleDayPlan(
            day = 19, phaseNumber = 3, phaseTitle = P3,
            sessionFocus = "Full Dress Rehearsal", category = PlanCategory.INTERVALS,
            warmUp = "6 min slow jog + 2 × 50m strides",
            mainWorkout = "Run full 1.6 km (4 laps) continuous timed with stopwatch",
            targetPace = "Target time: 7:40–7:50"
        ),
        ScheduleDayPlan(
            day = 20, phaseNumber = 3, phaseTitle = P3,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "Complete recovery after full rehearsal effort",
            isRestDay = true
        ),

        // Phase 4 (Days 21–25)
        ScheduleDayPlan(
            day = 21, phaseNumber = 4, phaseTitle = P4,
            sessionFocus = "Crisp Sharpening", category = PlanCategory.INTERVALS,
            warmUp = "5 min walk + dynamic leg swings",
            mainWorkout = "Run 4 × 400m",
            targetPace = "12.5 km/h (1:55 per lap)",
            restOrNote = "2 min walk rest · Stop feeling fresh, never to exhaustion"
        ),
        ScheduleDayPlan(
            day = 22, phaseNumber = 4, phaseTitle = P4,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "Complete rest",
            isRestDay = true
        ),
        ScheduleDayPlan(
            day = 23, phaseNumber = 4, phaseTitle = P4,
            sessionFocus = "Shakeout & Strides", category = PlanCategory.JOG,
            mainWorkout = "10 min very easy jog + 3 × 80m smooth strides",
            targetPace = "Smooth test pace on strides",
            restOrNote = "1:30 full rest between strides"
        ),
        ScheduleDayPlan(
            day = 24, phaseNumber = 4, phaseTitle = P4,
            sessionFocus = "Pre-Test Rest", category = PlanCategory.REST,
            mainWorkout = "Complete rest",
            restOrNote = "Hydrate steadily, eat familiar carb-rich meals, avoid heavy/spicy food, sleep 7–8 hours",
            isRestDay = true
        ),
        ScheduleDayPlan(
            day = 25, phaseNumber = 4, phaseTitle = P4,
            sessionFocus = "OFFICIAL TEST DAY", category = PlanCategory.TEST,
            warmUp = "15 min before start: 5 min slow jog + 3 × 50m accelerations",
            mainWorkout = "Run 1.6 km (4 full track laps) continuous",
            targetPace = "Finish under 7:59 (target buffer 7:35–7:45)",
            restOrNote = "Hold steady 1:56–1:58 laps early; kick in final 250m",
            isTestDay = true
        )
    )

    // Schedule #2 — 24-Day 1.6 km (Under 8:00) Everyday Running Plan (Days 1–24)
    const val PLAN2_TITLE = "24-Day 1.6 km (Under 8:00) Everyday Plan"
    const val PLAN2_SUBTITLE = "24-Day Schedule · Days 1 to 24"
    const val PLAN2_GOAL = "Day-by-day training schedule & breathing control guide to eliminate 400m breathlessness"
    const val PLAN2_DAILY_RULE =
        "Daily Routine Rule: Every workout day includes a mandatory 5-minute warm-up (3 min brisk walk + 2 min slow jog + leg swings) before the main set and a 5-minute walk cool-down after. Stop immediately if you feel sharp joint/shin pain or dizziness."

    val plan2Metrics = listOf(
        KeyMetricTile("TEST DISTANCE", "1.6 km (4 Laps)"),
        KeyMetricTile("MAX TIME LIMIT", "8:00 Sharp"),
        KeyMetricTile("TARGET LAP PACE", "1:58 – 2:00 / 400m"),
        KeyMetricTile("200M CHECKPOINT", "0:58 – 1:00")
    )

    val plan2BreathingRules = listOf(
        BreathingRule(
            "Stop Starting Too Fast (The #1 Cause)",
            "Getting breathless at 400m happens because you sprint the first lap in ~1:30. A 2:00 lap feels like a controlled jog—force yourself to hold back on Lap 1."
        ),
        BreathingRule(
            "Use Rhythmic Belly Breathing (3:2 Pattern)",
            "Breathe deep into your stomach, not shallowly into your chest. Inhale for 3 footstrikes and exhale for 2 footstrikes during Laps 1–3. Switch to 2:1 (2 steps in, 1 step out) only on the final lap."
        ),
        BreathingRule(
            "Breathe Through Both Nose & Mouth",
            "Keeping your mouth slightly open and relaxed lets you pull in far more oxygen than nose-only breathing."
        ),
        BreathingRule(
            "Relax Your Upper Body",
            "Drop your shoulders, unclench your fists, and keep elbows at 90 degrees. Tight shoulders restrict ribcage expansion and trigger early panting."
        ),
        BreathingRule(
            "Never Skip the 5-Minute Warm-Up",
            "Before every run session, do 3 minutes of brisk walking + 2 minutes of slow jogging + leg swings. Starting cold shocks your heart rate and causes immediate oxygen debt."
        )
    )

    private const val S2_P1 = "Days 1–12 · Pace Control & Base Stamina"
    private const val S2_P2 = "Days 13–24 · Endurance Peak & Taper"

    val days2 = listOf(
        ScheduleDayPlan(
            day = 1, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "Pace Calibration", category = PlanCategory.INTERVALS,
            warmUp = "3 min brisk walk + 2 min slow jog + leg swings",
            mainWorkout = "6 × 400m",
            targetPace = "Strictly 1:55–2:00 per lap (do not run faster than 1:55)",
            restOrNote = "Rest 90 sec walk between each · 5-min walk cool-down"
        ),
        ScheduleDayPlan(
            day = 2, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "Active Recovery", category = PlanCategory.RECOVERY,
            mainWorkout = "20 min brisk walk + 10 min calf/hamstring stretching + 5 min slow belly-breathing practice"
        ),
        ScheduleDayPlan(
            day = 3, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "Breath-Control Jog", category = PlanCategory.JOG,
            warmUp = "5 min warm-up (brisk walk + slow jog)",
            mainWorkout = "20 min continuous slow run/walk",
            targetPace = "Slow jog using 3:2 belly-breathing rhythm",
            restOrNote = "Walk 45 sec only if breathing gets ragged, then resume · 5-min walk cool-down"
        ),
        ScheduleDayPlan(
            day = 4, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "No running",
            restOrNote = "Hydrate well (2.5–3 L water) and aim for 8 hours of sleep so muscles adapt",
            isRestDay = true
        ),
        ScheduleDayPlan(
            day = 5, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "Ladder Intervals", category = PlanCategory.INTERVALS,
            warmUp = "3 min brisk walk + 2 min slow jog + leg swings",
            mainWorkout = "Run 200m + 400m + 600m + 400m + 200m",
            targetPace = "200m (0:58) · 400m (1:58) · 600m (2:58) · 400m (1:58) · 200m (0:58)",
            restOrNote = "Rest 90–120 sec after each rep · 5-min walk cool-down"
        ),
        ScheduleDayPlan(
            day = 6, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "Over-Distance Easy", category = PlanCategory.JOG,
            warmUp = "5 min warm-up",
            mainWorkout = "2.0 km (5 laps) slow unbroken jog",
            targetPace = "Ignore the clock completely",
            restOrNote = "Focus 100% on relaxed shoulders and steady 3:2 breathing · 5-min walk cool-down"
        ),
        ScheduleDayPlan(
            day = 7, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "Complete rest day",
            restOrNote = "Light walking only",
            isRestDay = true
        ),
        ScheduleDayPlan(
            day = 8, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "800m Repeats", category = PlanCategory.INTERVALS,
            warmUp = "3 min brisk walk + 2 min slow jog + leg swings",
            mainWorkout = "3 × 800m (2 laps)",
            targetPace = "3:50–4:00 per rep (aim for 1:58 + 1:58 splits)",
            restOrNote = "Rest 2 min between reps · 5-min walk cool-down"
        ),
        ScheduleDayPlan(
            day = 9, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "Active Recovery", category = PlanCategory.RECOVERY,
            mainWorkout = "25 min brisk walk + gentle mobility and calf stretches"
        ),
        ScheduleDayPlan(
            day = 10, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "Aerobic Flush", category = PlanCategory.JOG,
            warmUp = "5 min warm-up",
            mainWorkout = "22 min easy conversational jog",
            restOrNote = "You should be able to speak a short sentence without gasping · 5-min walk cool-down"
        ),
        ScheduleDayPlan(
            day = 11, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "Complete rest day",
            restOrNote = "Prioritize protein and complex carbs (rice, oats, eggs, lentils)",
            isRestDay = true
        ),
        ScheduleDayPlan(
            day = 12, phaseNumber = 1, phaseTitle = S2_P1,
            sessionFocus = "1200m Breakdown", category = PlanCategory.INTERVALS,
            warmUp = "3 min brisk walk + 2 min slow jog + leg swings",
            mainWorkout = "Run 1200m (3 laps) → rest 3 min → run 1 × 400m",
            targetPace = "1200m in 5:50–6:00 · 400m in 1:50–1:55",
            restOrNote = "5-min walk cool-down"
        ),

        // Phase 2: Days 13–24
        ScheduleDayPlan(
            day = 13, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "Over-Distance Easy", category = PlanCategory.JOG,
            warmUp = "5 min warm-up",
            mainWorkout = "2.4 km (6 laps) steady slow jog without stopping to walk",
            restOrNote = "Keep pace comfortable and breathing deep · 5-min walk cool-down"
        ),
        ScheduleDayPlan(
            day = 14, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "Complete rest day",
            isRestDay = true
        ),
        ScheduleDayPlan(
            day = 15, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "Goal-Pace Repeats", category = PlanCategory.INTERVALS,
            warmUp = "3 min brisk walk + 2 min slow jog + leg swings",
            mainWorkout = "2 × 1000m (2.5 laps)",
            targetPace = "4:50–4:55 each",
            restOrNote = "2.5 min rest between reps · 5-min walk cool-down"
        ),
        ScheduleDayPlan(
            day = 16, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "Active Recovery", category = PlanCategory.RECOVERY,
            mainWorkout = "20 min brisk walk + 10 min lower-body stretching"
        ),
        ScheduleDayPlan(
            day = 17, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "Practice Time Trial", category = PlanCategory.INTERVALS,
            warmUp = "5 min warm-up",
            mainWorkout = "Full 1.6 km (4 laps) dress rehearsal",
            targetPace = "Lap 1: 2:00 · Lap 2: 4:00 · Lap 3: 6:00 · Push hard Lap 4 (<7:55)",
            restOrNote = "5-min walk cool-down"
        ),
        ScheduleDayPlan(
            day = 18, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "Complete rest after your time trial",
            restOrNote = "Hydrate and stretch lightly",
            isRestDay = true
        ),
        ScheduleDayPlan(
            day = 19, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "Easy Recovery Run", category = PlanCategory.JOG,
            warmUp = "5 min warm-up",
            mainWorkout = "15–18 min very easy jog",
            restOrNote = "Keep legs loose without adding fatigue · 5-min walk cool-down"
        ),
        ScheduleDayPlan(
            day = 20, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "Final Sharpening", category = PlanCategory.INTERVALS,
            warmUp = "3 min brisk walk + 2 min slow jog + leg swings",
            mainWorkout = "4 × 400m",
            targetPace = "1:50–1:55 per lap",
            restOrNote = "2 min rest · Focus on smooth form and controlled breathing · 5-min walk cool-down"
        ),
        ScheduleDayPlan(
            day = 21, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "Full Rest", category = PlanCategory.REST,
            mainWorkout = "Complete rest day",
            isRestDay = true
        ),
        ScheduleDayPlan(
            day = 22, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "Pre-Test Shakeout", category = PlanCategory.JOG,
            warmUp = "5 min warm-up",
            mainWorkout = "12 min easy jog + 3 × 100m smooth strides",
            targetPace = "~85% effort on strides",
            restOrNote = "Walk back rest between strides"
        ),
        ScheduleDayPlan(
            day = 23, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "Taper Rest", category = PlanCategory.REST,
            mainWorkout = "Zero running · Light 10 min walk only",
            restOrNote = "Eat familiar carb-rich meals, avoid heavy junk food, and sleep early",
            isRestDay = true
        ),
        ScheduleDayPlan(
            day = 24, phaseNumber = 2, phaseTitle = S2_P2,
            sessionFocus = "TEST DAY (1.6 km)", category = PlanCategory.TEST,
            warmUp = "Eat a light carb snack 2 hrs prior · Do your 5-min warm-up",
            mainWorkout = "Run 1.6 km (4 full track laps) continuous",
            targetPace = "2:00 per lap for Laps 1–3, then empty the tank on Lap 4 (Under 8:00 Sharp)",
            restOrNote = "Use 3:2 belly breathing on Laps 1–3, switch to 2:1 on final lap",
            isTestDay = true
        )
    )
}
