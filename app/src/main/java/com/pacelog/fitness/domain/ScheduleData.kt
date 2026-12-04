package com.pacelog.fitness.domain

data class PaceBenchmark(
    val metric: String,
    val requiredMinimum: String,
    val targetBuffer: String,
    val trackEquivalent: String
)

data class ScheduleDayPlan(
    val day: Int,
    val phaseNumber: Int,
    val phaseTitle: String,
    val sessionFocus: String,
    val prescription: String,
    val isRestDay: Boolean = false,
    val isTestDay: Boolean = false
)

data class LapSplitStrategy(
    val lap: String,
    val targetSplit: String,
    val cumulativeClock: String,
    val focus: String
)

object ScheduleData {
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

    val days = listOf(
        // Phase 1
        ScheduleDayPlan(3, 1, "Phase 1: Pacing Control & Aerobic Foundation (Days 3–7)", "Short Pace Repeats", "Warm up 5 min walk. Run 6 × 400m (or 2 min) at 12.5 km/h (1:55/lap). Rest 90 sec walk between each rep. Do not sprint rep 1."),
        ScheduleDayPlan(4, 1, "Phase 1: Pacing Control & Aerobic Foundation (Days 3–7)", "Active Recovery", "20–25 min easy walk + light calf and hamstring stretching."),
        ScheduleDayPlan(5, 1, "Phase 1: Pacing Control & Aerobic Foundation (Days 3–7)", "Easy Aerobic Jog", "15–18 min continuous slow jog at a comfortable pace (8–9 km/h) where you can speak full sentences without gasping."),
        ScheduleDayPlan(6, 1, "Phase 1: Pacing Control & Aerobic Foundation (Days 3–7)", "Short Pace Repeats", "Warm up 5 min walk. Run 7 × 400m (or 2 min) at 12.5 km/h (1:55/lap). Rest 90 sec walk between reps."),
        ScheduleDayPlan(7, 1, "Phase 1: Pacing Control & Aerobic Foundation (Days 3–7)", "Full Rest", "Complete rest from running. Focus on hydration and sleep.", isRestDay = true),
        // Phase 2
        ScheduleDayPlan(8, 2, "Phase 2: Extending Work Blocks & Lactate Tolerance (Days 8–14)", "Medium Repeats", "Warm up 5 min walk + 2 × 80m strides. Run 3 × 800m (or 4 min) at 12.2–12.5 km/h (3:52–3:58 per 800m). Rest 2 min walk between reps."),
        ScheduleDayPlan(9, 2, "Phase 2: Extending Work Blocks & Lactate Tolerance (Days 8–14)", "Active Recovery", "20 min easy walk + mobility work."),
        ScheduleDayPlan(10, 2, "Phase 2: Extending Work Blocks & Lactate Tolerance (Days 8–14)", "Steady Aerobic Jog", "20–25 min continuous slow jog (8.5–9.5 km/h) without stopping to build cardiac stroke volume."),
        ScheduleDayPlan(11, 2, "Phase 2: Extending Work Blocks & Lactate Tolerance (Days 8–14)", "Medium Repeats", "Warm up 5 min walk. Run 3 × 800m (or 4 min) at 12.3–12.5 km/h. Rest 90 sec walk between reps."),
        ScheduleDayPlan(12, 2, "Phase 2: Extending Work Blocks & Lactate Tolerance (Days 8–14)", "Full Rest", "Complete rest before the Week 2 checkpoint run.", isRestDay = true),
        ScheduleDayPlan(13, 2, "Phase 2: Extending Work Blocks & Lactate Tolerance (Days 8–14)", "Checkpoint Run", "Warm up 6 min walk/jog. Run 1.2 km (3 laps) continuous at target pace (aim for 5:45–5:55 total). Cool down 5 min walk."),
        ScheduleDayPlan(14, 2, "Phase 2: Extending Work Blocks & Lactate Tolerance (Days 8–14)", "Full Rest", "Complete rest and gentle stretching.", isRestDay = true),
        // Phase 3
        ScheduleDayPlan(15, 3, "Phase 3: Race-Specific Simulation (Days 15–20)", "Broken 1.6 km", "Warm up 5 min. Run 1,000m in 4:50 → 90 sec walk rest → 600m in 2:50. Focus on steady breathing on the 600m finish."),
        ScheduleDayPlan(16, 3, "Phase 3: Race-Specific Simulation (Days 15–20)", "Active Recovery", "20 min walk or 12 min very light recovery jog."),
        ScheduleDayPlan(17, 3, "Phase 3: Race-Specific Simulation (Days 15–20)", "Speed Maintenance", "Warm up 5 min. Run 5 × 400m at 12.8–13.0 km/h (1:50–1:52/lap) with 2 min walk rest."),
        ScheduleDayPlan(18, 3, "Phase 3: Race-Specific Simulation (Days 15–20)", "Full Rest", "Complete rest to prepare for full-distance rehearsal.", isRestDay = true),
        ScheduleDayPlan(19, 3, "Phase 3: Race-Specific Simulation (Days 15–20)", "Full Dress Rehearsal", "Warm up 6 min slow jog + 2 × 50m strides. Run full 1.6 km (4 laps) continuous timed with stopwatch. Target: 7:40–7:50."),
        ScheduleDayPlan(20, 3, "Phase 3: Race-Specific Simulation (Days 15–20)", "Full Rest", "Complete recovery after full rehearsal effort.", isRestDay = true),
        // Phase 4
        ScheduleDayPlan(21, 4, "Phase 4: Taper & Peak Sharpening (Days 21–25)", "Crisp Sharpening", "Warm up 5 min. Run 4 × 400m at 12.5 km/h (1:55/lap) with 2 min walk rest. Stop feeling fresh; do not push to exhaustion."),
        ScheduleDayPlan(22, 4, "Phase 4: Taper & Peak Sharpening (Days 21–25)", "Full Rest", "Complete rest.", isRestDay = true),
        ScheduleDayPlan(23, 4, "Phase 4: Taper & Peak Sharpening (Days 21–25)", "Shakeout & Strides", "10 min very easy jog + 3 × 80m smooth strides at test pace (1:30 full rest between strides)."),
        ScheduleDayPlan(24, 4, "Phase 4: Taper & Peak Sharpening (Days 21–25)", "Pre-Test Rest", "Complete rest. Hydrate steadily, eat familiar carb-rich meals, avoid heavy/spicy food, and sleep 7–8 hours.", isRestDay = true),
        ScheduleDayPlan(25, 4, "Phase 4: Taper & Peak Sharpening (Days 21–25)", "OFFICIAL TEST DAY", "15 min before start: 5 min slow jog + 3 × 50m accelerations. Execute controlled 4-lap pacing to finish under 7:59.", isTestDay = true)
    )
}
