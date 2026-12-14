package amba.dojo.pulse

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import amba.dojo.pulse.training.CustomPlan
import amba.dojo.pulse.training.CustomPlanDay
import amba.dojo.pulse.training.CustomTraining
import amba.dojo.pulse.training.CustomTrainingStep
import amba.dojo.pulse.vision.ProgramProgress
import amba.dojo.pulse.vision.TrainingTelemetry
import androidx.core.content.edit
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Data satu sesi latihan yang sudah selesai.
 */
data class TrainingSession(
    val timestampMs: Long,             // kapan sesi selesai
    val totalStrikes: Int,             // total pukulan
    val formScore: Int,                // 0-100
    val durationSeconds: Int,          // durasi latihan (detik)
    val peakVelocityMs: Float,         // kecepatan puncak m/s (dari telemetry)
    val strikeCounts: Map<String, Int> // per-tipe pukulan
) {
    val dateLabel: String get() = SimpleDateFormat("dd MMM yyyy", Locale("id")).format(Date(timestampMs))
    val dayLabel: String  get() = SimpleDateFormat("EEE", Locale("id")).format(Date(timestampMs))
}

/**
 * Voucher hasil penukaran Dojo Points milik user.
 */
data class UserVoucher(
    val id: String,
    val code: String,
    val title: String,
    val subtitle: String,
    val expiry: String,
    val used: Boolean = false,
    val redeemedAtMs: Long = System.currentTimeMillis()
)

/**
 * Statistik agregat mingguan dihitung dari daftar sesi.
 */
data class WeeklyStats(
    val sessions: List<TrainingSession>,
    val totalStrikes: Int,
    val avgFormScore: Int,
    val totalDurationSeconds: Int,
    val avgVelocityMs: Float,
    val peakVelocityMs: Float,
    // 7 bar chart values (0f–1f), Mon=index 0 … Sun=index 6
    val weeklyBarValues: List<Float>,
    val weeklyBarHighlights: Set<Int>  // indeks bar dengan nilai tertinggi
) {
    val trainTimeLabel: String get() {
        val h = totalDurationSeconds / 3600
        val m = (totalDurationSeconds % 3600) / 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }
    val workoutsThisWeek: Int get() = sessions.size
}

/**
 * Singleton repository dengan cache lokal per-user (SharedPreferences)
 * dan sinkronisasi real-time ke Cloud Firestore (`users/{uid}`).
 */
object TrainingRepository {

    private const val TAG          = "TrainingRepository"
    private const val PREFS_NAME   = "dojo_training_prefs"
    private const val MAX_SESSIONS = 60
    private const val GUEST_ID     = "guest"
    const val MIN_DAILY_GOAL_PUNCHES = 50
    const val MAX_DAILY_GOAL_PUNCHES = 50_000

    private lateinit var prefs: SharedPreferences
    private var initialized = false

    private var currentUid: String? = null
    private var userDocListener: ListenerRegistration? = null
    private var sessionsListener: ListenerRegistration? = null
    private var vouchersListener: ListenerRegistration? = null
    private var customTrainingsListener: ListenerRegistration? = null
    private var customPlansListener: ListenerRegistration? = null

    private val auth: FirebaseAuth?
        get() = try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            Log.e(TAG, "FirebaseAuth unavailable: ${e.message}", e)
            null
        }

    private val db: FirebaseFirestore?
        get() = try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Log.e(TAG, "FirebaseFirestore unavailable: ${e.message}", e)
            null
        }

    private fun activeUid(): String? = currentUid ?: auth?.currentUser?.uid

    // ── Reactive state ───────────────────────────────────────────────────────
    private val _sessions = MutableStateFlow<List<TrainingSession>>(emptyList())
    val sessions: StateFlow<List<TrainingSession>> = _sessions.asStateFlow()

    private val _points = MutableStateFlow(0)
    val points: StateFlow<Int> = _points.asStateFlow()

    private val _vouchers = MutableStateFlow<List<UserVoucher>>(emptyList())
    val vouchers: StateFlow<List<UserVoucher>> = _vouchers.asStateFlow()

    private val _dailyGoalPunches = MutableStateFlow(10_000)
    val dailyGoalPunches: StateFlow<Int> = _dailyGoalPunches.asStateFlow()

    private val _programProgress = MutableStateFlow(ProgramProgress())
    val programProgress: StateFlow<ProgramProgress> = _programProgress.asStateFlow()

    private val _customTrainings = MutableStateFlow<List<CustomTraining>>(emptyList())
    val customTrainings: StateFlow<List<CustomTraining>> = _customTrainings.asStateFlow()

    private val _customPlans = MutableStateFlow<List<CustomPlan>>(emptyList())
    val customPlans: StateFlow<List<CustomPlan>> = _customPlans.asStateFlow()

    private val _arcadeBestScore = MutableStateFlow(0)
    val arcadeBestScore: StateFlow<Int> = _arcadeBestScore.asStateFlow()

    private val _arcadeBestRound = MutableStateFlow(0)
    val arcadeBestRound: StateFlow<Int> = _arcadeBestRound.asStateFlow()

    // ── Init ─────────────────────────────────────────────────────────────────
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Bind current user immediately and react to sign-in / sign-out changes
        bindUser(auth?.currentUser?.uid)
        auth?.addAuthStateListener { firebaseAuth ->
            val newUid = firebaseAuth.currentUser?.uid
            if (newUid != currentUid) {
                bindUser(newUid)
            }
        }
    }

    private fun bindUser(uid: String?) {
        detachListeners()
        currentUid = uid
        // Guests have no account, so their program progress stays on the device
        val owner = uid ?: GUEST_ID
        _programProgress.value = loadProgramLocal(owner)
        _customTrainings.value = loadCustomTrainingsLocal(owner)
        _customPlans.value = loadCustomPlansLocal(owner)
        _arcadeBestScore.value = if (initialized) prefs.getInt(keyArcadeBestScore(owner), 0) else 0
        _arcadeBestRound.value = if (initialized) prefs.getInt(keyArcadeBestRound(owner), 0) else 0

        if (uid == null) {
            _sessions.value = emptyList()
            _points.value = 0
            _vouchers.value = emptyList()
            _dailyGoalPunches.value = prefs.getInt(keyGoal(GUEST_ID), 10_000)
            return
        }

        // Load local offline cache first
        _sessions.value = loadSessionsLocal(uid)
        _points.value = prefs.getInt(keyPoints(uid), 0)
        _vouchers.value = loadVouchersLocal(uid)
        _dailyGoalPunches.value = prefs.getInt(keyGoal(uid), 10_000)

        // Start Firestore real-time sync
        attachListeners(uid)
    }

    private fun detachListeners() {
        userDocListener?.remove()
        userDocListener = null
        sessionsListener?.remove()
        sessionsListener = null
        vouchersListener?.remove()
        vouchersListener = null
        customTrainingsListener?.remove()
        customTrainingsListener = null
        customPlansListener?.remove()
        customPlansListener = null
    }

    private fun attachListeners(uid: String) {
        val firestore = db ?: return
        val userRef = firestore.collection("users").document(uid)

        // Ensure user document exists without overwriting existing cloud data
        userRef.get().addOnSuccessListener { snap ->
            if (!snap.exists()) {
                val prog = _programProgress.value
                val initialData = hashMapOf<String, Any>(
                    "points" to _points.value,
                    "dailyGoalPunches" to _dailyGoalPunches.value,
                    "programSessions" to prog.sessions,
                    "programPoints" to prog.points,
                    "arcadeBestScore" to _arcadeBestScore.value,
                    "arcadeBestRound" to _arcadeBestRound.value,
                    "updatedAtMs" to System.currentTimeMillis()
                )
                prog.selectedLevel?.let { initialData["programSelectedLevel"] = it }
                prog.lastCompletedDate?.let { initialData["programLastCompletedDate"] = it }
                userRef.set(initialData, SetOptions.merge())
                    .addOnFailureListener { e -> Log.e(TAG, "Failed to create initial user doc: ${e.message}", e) }
            }
        }.addOnFailureListener { e ->
            Log.e(TAG, "Failed to check user doc: ${e.message}", e)
        }

        userDocListener = userRef.addSnapshotListener { snap, err ->
            if (err != null) {
                Log.e(TAG, "User doc listener error: ${err.message}", err)
                return@addSnapshotListener
            }
            if (snap != null && snap.exists()) {
                val cloudPoints = snap.getLong("points")?.toInt()
                if (cloudPoints != null) {
                    val mergedPoints = maxOf(cloudPoints, _points.value)
                    _points.value = mergedPoints
                    prefs.edit { putInt(keyPoints(uid), mergedPoints) }
                    if (mergedPoints > cloudPoints) updateCloudPoints(uid, mergedPoints)
                }
                val cloudGoal = snap.getLong("dailyGoalPunches")?.toInt()
                if (cloudGoal != null && cloudGoal > 0) {
                    _dailyGoalPunches.value = cloudGoal
                    prefs.edit { putInt(keyGoal(uid), cloudGoal) }
                }
                val cloudRuns = snap.getLong("programSessions")?.toInt()
                val cloudXp = snap.getLong("programPoints")?.toInt()
                val cloudSelectedLevel = snap.getLong("programSelectedLevel")?.toInt()
                    ?.takeIf { it in 1..ProgramProgress.MAX_LEVEL }
                val cloudLastDate = snap.getString("programLastCompletedDate")
                val current = _programProgress.value
                val hasNewerRuns = cloudRuns != null && cloudXp != null && cloudRuns > current.sessions
                val mergedProgram = ProgramProgress(
                    sessions = if (hasNewerRuns) cloudRuns!! else current.sessions,
                    points = if (hasNewerRuns) cloudXp!! else current.points,
                    selectedLevel = cloudSelectedLevel ?: current.selectedLevel,
                    lastCompletedDate = if (hasNewerRuns) cloudLastDate ?: current.lastCompletedDate else current.lastCompletedDate ?: cloudLastDate
                )
                if (mergedProgram != current) {
                    _programProgress.value = mergedProgram
                    persistProgramLocal(uid, mergedProgram)
                }
                if (current.sessions > (cloudRuns ?: 0)) {
                    updateCloudProgram(uid, mergedProgram)
                }

                val cloudBestScore = snap.getLong("arcadeBestScore")?.toInt() ?: 0
                val cloudBestRound = snap.getLong("arcadeBestRound")?.toInt() ?: 0
                val mergedBestScore = maxOf(cloudBestScore, _arcadeBestScore.value)
                val mergedBestRound = maxOf(cloudBestRound, _arcadeBestRound.value)
                if (mergedBestScore != _arcadeBestScore.value || mergedBestRound != _arcadeBestRound.value) {
                    _arcadeBestScore.value = mergedBestScore
                    _arcadeBestRound.value = mergedBestRound
                    prefs.edit {
                        putInt(keyArcadeBestScore(uid), mergedBestScore)
                        putInt(keyArcadeBestRound(uid), mergedBestRound)
                    }
                }
                if (mergedBestScore > cloudBestScore || mergedBestRound > cloudBestRound) {
                    updateCloudArcade(uid, mergedBestScore, mergedBestRound)
                }
            }
        }

        sessionsListener = userRef.collection("sessions")
            .orderBy("timestampMs", Query.Direction.ASCENDING)
            .limitToLast(MAX_SESSIONS.toLong())
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "Sessions listener error: ${err.message}")
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener

                val cloudSessions = snap.documents.mapNotNull { doc ->
                    val ts = doc.getLong("timestampMs") ?: return@mapNotNull null
                    val strikes = doc.getLong("totalStrikes")?.toInt() ?: 0
                    val fs = doc.getLong("formScore")?.toInt() ?: 0
                    val dur = doc.getLong("durationSeconds")?.toInt() ?: 1
                    val vel = doc.getDouble("peakVelocityMs")?.toFloat() ?: 0f
                    @Suppress("UNCHECKED_CAST")
                    val rawCounts = doc.get("strikeCounts") as? Map<String, Any?> ?: emptyMap()
                    val counts = rawCounts.mapValues { (_, v) -> (v as? Number)?.toInt() ?: 0 }
                    TrainingSession(
                        timestampMs = ts,
                        totalStrikes = strikes,
                        formScore = fs,
                        durationSeconds = dur,
                        peakVelocityMs = vel,
                        strikeCounts = counts
                    )
                }

                // Merge any unsynced local sessions that aren't in cloud yet
                val cloudTimestamps = cloudSessions.map { it.timestampMs }.toSet()
                val unsyncedLocal = _sessions.value.filter { it.timestampMs !in cloudTimestamps }
                unsyncedLocal.forEach { uploadSession(uid, it) }

                val merged = (cloudSessions + unsyncedLocal)
                    .distinctBy { it.timestampMs }
                    .sortedBy { it.timestampMs }
                    .takeLast(MAX_SESSIONS)

                _sessions.value = merged
                persistSessionsLocal(uid, merged)
            }

        vouchersListener = userRef.collection("vouchers")
            .orderBy("redeemedAtMs", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "Vouchers listener error: ${err.message}")
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener

                val cloudVouchers = snap.documents.mapNotNull { doc ->
                    val code = doc.getString("code") ?: return@mapNotNull null
                    val title = doc.getString("title") ?: return@mapNotNull null
                    UserVoucher(
                        id = doc.id,
                        code = code,
                        title = title,
                        subtitle = doc.getString("subtitle") ?: "",
                        expiry = doc.getString("expiry") ?: "",
                        used = doc.getBoolean("used") ?: false,
                        redeemedAtMs = doc.getLong("redeemedAtMs") ?: 0L
                    )
                }
                _vouchers.value = cloudVouchers
                persistVouchersLocal(uid, cloudVouchers)
            }

        customTrainingsListener = userRef.collection("customTrainings")
            .orderBy("createdAtMs", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.e(TAG, "CustomTrainings listener error: ${err.message}", err)
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                val cloudList = snap.documents.mapNotNull { doc ->
                    val name = doc.getString("name") ?: return@mapNotNull null
                    val stepsJson = doc.getString("stepsJson") ?: "[]"
                    val steps = parseStepsJson(stepsJson)
                    if (steps.isEmpty()) return@mapNotNull null
                    CustomTraining(
                        id = doc.id,
                        name = name,
                        steps = steps,
                        createdAtMs = doc.getLong("createdAtMs") ?: 0L
                    )
                }
                val cloudIds = cloudList.map { it.id }.toSet()
                val unsyncedLocal = _customTrainings.value.filter { it.id !in cloudIds }
                unsyncedLocal.forEach { uploadCustomTraining(uid, it) }

                val merged = (cloudList + unsyncedLocal)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAtMs }
                _customTrainings.value = merged
                persistCustomTrainingsLocal(uid, merged)
            }

        customPlansListener = userRef.collection("customPlans")
            .orderBy("createdAtMs", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.e(TAG, "CustomPlans listener error: ${err.message}", err)
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                val cloudList = snap.documents.mapNotNull { doc ->
                    val name = doc.getString("name") ?: return@mapNotNull null
                    val daysJson = doc.getString("daysJson") ?: "[]"
                    val days = parsePlanDaysJson(daysJson)
                    if (days.isEmpty()) return@mapNotNull null
                    @Suppress("UNCHECKED_CAST")
                    val rawCompleted = doc.get("completedDays") as? List<Any?> ?: emptyList()
                    val completed = rawCompleted.mapNotNull { (it as? Number)?.toInt() }.toSet()
                    CustomPlan(
                        id = doc.id,
                        name = name,
                        days = days,
                        completedDays = completed,
                        createdAtMs = doc.getLong("createdAtMs") ?: 0L
                    )
                }
                val cloudIds = cloudList.map { it.id }.toSet()
                val unsyncedLocal = _customPlans.value.filter { it.id !in cloudIds }
                unsyncedLocal.forEach { uploadCustomPlan(uid, it) }

                val merged = (cloudList + unsyncedLocal)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAtMs }
                _customPlans.value = merged
                persistCustomPlansLocal(uid, merged)
            }
    }

    // ── Save a completed session ─────────────────────────────────────────────
    fun save(telemetry: TrainingTelemetry, durationSeconds: Int) {
        val peakVelocity = (telemetry.formScore * 0.3f).coerceIn(5f, 35f)
        val session = TrainingSession(
            timestampMs     = System.currentTimeMillis(),
            totalStrikes    = telemetry.totalStrikes,
            formScore       = telemetry.formScore,
            durationSeconds = durationSeconds.coerceAtLeast(1),
            peakVelocityMs  = peakVelocity,
            strikeCounts    = telemetry.strikeCounts.mapKeys { it.key.name }
        )

        val updated = (_sessions.value + session).takeLast(MAX_SESSIONS)
        _sessions.value = updated

        // Award Dojo Points for completed session
        val earnedPoints = ((telemetry.totalStrikes / 5) + (telemetry.formScore / 2)).coerceAtLeast(10)
        val newPoints = _points.value + earnedPoints
        _points.value = newPoints

        val program = _programProgress.value.afterSession(
            strikes = telemetry.totalStrikes,
            earnedPoints = earnedPoints,
            todayKey = ProgramProgress.currentDayKey()
        )
        _programProgress.value = program
        persistProgramLocal(currentUid ?: GUEST_ID, program)

        val uid = activeUid() ?: return
        persistSessionsLocal(uid, updated)
        prefs.edit { putInt(keyPoints(uid), newPoints) }

        uploadSession(uid, session)
        updateCloudPoints(uid, newPoints)
        updateCloudProgram(uid, program)
    }

    /** Manually set the fighter's 7-day program level (1..MAX_LEVEL), persisted locally and to Firestore. */
    fun setProgramLevel(level: Int) {
        val updated = _programProgress.value.withLevel(level)
        _programProgress.value = updated
        persistProgramLocal(activeUid() ?: GUEST_ID, updated)
        val uid = activeUid() ?: return
        updateCloudProgram(uid, updated)
    }

    // ── Custom Trainings CRUD ────────────────────────────────────────────────
    fun saveCustomTraining(training: CustomTraining) {
        val existingIdx = _customTrainings.value.indexOfFirst { it.id == training.id }
        val updated = if (existingIdx >= 0) {
            _customTrainings.value.toMutableList().apply { set(existingIdx, training) }
        } else {
            listOf(training) + _customTrainings.value
        }
        _customTrainings.value = updated
        val owner = activeUid() ?: GUEST_ID
        persistCustomTrainingsLocal(owner, updated)

        val uid = activeUid() ?: return
        uploadCustomTraining(uid, training)
    }

    private fun uploadCustomTraining(uid: String, training: CustomTraining) {
        val firestore = db ?: return
        val payload = hashMapOf(
            "name" to training.name,
            "stepsJson" to stepsToJson(training.steps).toString(),
            "createdAtMs" to training.createdAtMs
        )
        firestore.collection("users").document(uid)
            .collection("customTrainings").document(training.id)
            .set(payload)
            .addOnFailureListener { e -> Log.e(TAG, "Failed to save custom training: ${e.message}", e) }
    }

    fun deleteCustomTraining(id: String) {
        val updated = _customTrainings.value.filterNot { it.id == id }
        _customTrainings.value = updated
        val owner = activeUid() ?: GUEST_ID
        persistCustomTrainingsLocal(owner, updated)

        val uid = activeUid() ?: return
        db?.collection("users")?.document(uid)
            ?.collection("customTrainings")?.document(id)
            ?.delete()
            ?.addOnFailureListener { e -> Log.e(TAG, "Failed to delete custom training: ${e.message}", e) }
    }

    // ── Custom Plans CRUD ────────────────────────────────────────────────────
    fun saveCustomPlan(plan: CustomPlan) {
        val existingIdx = _customPlans.value.indexOfFirst { it.id == plan.id }
        val updated = if (existingIdx >= 0) {
            _customPlans.value.toMutableList().apply { set(existingIdx, plan) }
        } else {
            listOf(plan) + _customPlans.value
        }
        _customPlans.value = updated
        val owner = activeUid() ?: GUEST_ID
        persistCustomPlansLocal(owner, updated)

        val uid = activeUid() ?: return
        uploadCustomPlan(uid, plan)
    }

    private fun uploadCustomPlan(uid: String, plan: CustomPlan) {
        val firestore = db ?: return
        val payload = hashMapOf(
            "name" to plan.name,
            "daysJson" to planDaysToJson(plan.days).toString(),
            "completedDays" to plan.completedDays.sorted(),
            "createdAtMs" to plan.createdAtMs
        )
        firestore.collection("users").document(uid)
            .collection("customPlans").document(plan.id)
            .set(payload)
            .addOnFailureListener { e -> Log.e(TAG, "Failed to save custom plan: ${e.message}", e) }
    }

    fun deleteCustomPlan(id: String) {
        val updated = _customPlans.value.filterNot { it.id == id }
        _customPlans.value = updated
        val owner = activeUid() ?: GUEST_ID
        persistCustomPlansLocal(owner, updated)

        val uid = activeUid() ?: return
        db?.collection("users")?.document(uid)
            ?.collection("customPlans")?.document(id)
            ?.delete()
            ?.addOnFailureListener { e -> Log.e(TAG, "Failed to delete custom plan: ${e.message}", e) }
    }

    fun markCustomPlanDayCompleted(planId: String, dayNumber: Int) {
        val plan = _customPlans.value.firstOrNull { it.id == planId } ?: return
        if (dayNumber in plan.completedDays) return
        saveCustomPlan(plan.copy(completedDays = plan.completedDays + dayNumber))
    }

    fun resetCustomPlanProgress(planId: String) {
        val plan = _customPlans.value.firstOrNull { it.id == planId } ?: return
        if (plan.completedDays.isEmpty()) return
        saveCustomPlan(plan.copy(completedDays = emptySet()))
    }

    // ── Endless Punch Arcade High Scores ─────────────────────────────────────
    fun recordArcadeResult(score: Int, roundReached: Int) {
        val owner = activeUid() ?: GUEST_ID
        val newBestScore = maxOf(_arcadeBestScore.value, score)
        val newBestRound = maxOf(_arcadeBestRound.value, roundReached)
        val changed = newBestScore != _arcadeBestScore.value || newBestRound != _arcadeBestRound.value
        _arcadeBestScore.value = newBestScore
        _arcadeBestRound.value = newBestRound
        if (initialized) {
            prefs.edit {
                putInt(keyArcadeBestScore(owner), newBestScore)
                putInt(keyArcadeBestRound(owner), newBestRound)
            }
        }
        val uid = activeUid() ?: return
        if (changed) {
            updateCloudArcade(uid, newBestScore, newBestRound)
        }
    }

    private fun updateCloudArcade(uid: String, bestScore: Int, bestRound: Int) {
        val firestore = db ?: return
        val payload = hashMapOf(
            "arcadeBestScore" to bestScore,
            "arcadeBestRound" to bestRound,
            "updatedAtMs" to System.currentTimeMillis()
        )
        firestore.collection("users").document(uid)
            .set(payload, SetOptions.merge())
            .addOnFailureListener { e -> Log.e(TAG, "Failed to update arcade records: ${e.message}", e) }
    }

    /** Update the fighter's daily target punches, persisted locally and synced to Firestore. */
    fun setDailyGoalPunches(goal: Int) {
        val safeGoal = goal.coerceIn(MIN_DAILY_GOAL_PUNCHES, MAX_DAILY_GOAL_PUNCHES)
        _dailyGoalPunches.value = safeGoal
        val keyOwner = currentUid ?: GUEST_ID
        if (initialized) {
            prefs.edit { putInt(keyGoal(keyOwner), safeGoal) }
        }
        val uid = currentUid ?: return
        val firestore = db ?: return
        val payload = hashMapOf(
            "dailyGoalPunches" to safeGoal,
            "updatedAtMs" to System.currentTimeMillis()
        )
        firestore.collection("users").document(uid)
            .set(payload, SetOptions.merge())
            .addOnFailureListener { e -> Log.w(TAG, "Failed to update dailyGoalPunches: ${e.message}") }
    }

    // ── Redeem Dojo Points for a voucher ─────────────────────────────────────
    fun redeemReward(title: String, subtitle: String, cost: Int): UserVoucher? {
        if (_points.value < cost) return null
        val uid = currentUid ?: return null

        val newPoints = _points.value - cost
        _points.value = newPoints
        prefs.edit { putInt(keyPoints(uid), newPoints) }
        updateCloudPoints(uid, newPoints)

        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 30) }
        val expiryStr = "Valid until ${SimpleDateFormat("MMM dd, yyyy", Locale.US).format(cal.time)}"
        val voucherId = UUID.randomUUID().toString().take(12)
        val code = "DP-${UUID.randomUUID().toString().take(6).uppercase()}"

        val voucher = UserVoucher(
            id = voucherId,
            code = code,
            title = title,
            subtitle = subtitle,
            expiry = expiryStr,
            used = false,
            redeemedAtMs = System.currentTimeMillis()
        )

        val updatedVouchers = listOf(voucher) + _vouchers.value
        _vouchers.value = updatedVouchers
        persistVouchersLocal(uid, updatedVouchers)

        val firestore = db
        if (firestore != null) {
            val payload = hashMapOf(
                "code" to voucher.code,
                "title" to voucher.title,
                "subtitle" to voucher.subtitle,
                "expiry" to voucher.expiry,
                "used" to voucher.used,
                "redeemedAtMs" to voucher.redeemedAtMs
            )
            firestore.collection("users").document(uid)
                .collection("vouchers").document(voucher.id)
                .set(payload)
                .addOnFailureListener { e -> Log.w(TAG, "Failed to save voucher: ${e.message}") }
        }
        return voucher
    }

    private fun uploadSession(uid: String, s: TrainingSession) {
        val firestore = db ?: return
        val payload = hashMapOf(
            "timestampMs" to s.timestampMs,
            "totalStrikes" to s.totalStrikes,
            "formScore" to s.formScore,
            "durationSeconds" to s.durationSeconds,
            "peakVelocityMs" to s.peakVelocityMs.toDouble(),
            "strikeCounts" to s.strikeCounts
        )
        firestore.collection("users").document(uid)
            .collection("sessions").document(s.timestampMs.toString())
            .set(payload)
            .addOnFailureListener { e -> Log.w(TAG, "Failed to upload session: ${e.message}") }
    }

    private fun updateCloudPoints(uid: String, newPoints: Int) {
        val firestore = db ?: return
        val payload = hashMapOf(
            "points" to newPoints,
            "updatedAtMs" to System.currentTimeMillis()
        )
        firestore.collection("users").document(uid)
            .set(payload, SetOptions.merge())
            .addOnFailureListener { e -> Log.w(TAG, "Failed to update points: ${e.message}") }
    }

    private fun updateCloudProgram(uid: String, program: ProgramProgress) {
        val firestore = db ?: return
        val payload = hashMapOf<String, Any>(
            "programSessions" to program.sessions,
            "programPoints" to program.points
        )
        program.selectedLevel?.let { payload["programSelectedLevel"] = it }
        program.lastCompletedDate?.let { payload["programLastCompletedDate"] = it }
        firestore.collection("users").document(uid)
            .set(payload, SetOptions.merge())
            .addOnFailureListener { e -> Log.w(TAG, "Failed to update program: ${e.message}") }
    }

    // ── Today's punches ──────────────────────────────────────────────────────
    fun todayPunches(): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = cal.timeInMillis
        return _sessions.value
            .filter { it.timestampMs >= startOfDay }
            .sumOf { it.totalStrikes }
    }

    // ── Computed weekly stats ────────────────────────────────────────────────
    fun weeklyStats(): WeeklyStats {
        val all = _sessions.value
        val cutoff = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        val week   = all.filter { it.timestampMs >= cutoff }

        if (week.isEmpty()) return WeeklyStats(
            sessions = emptyList(),
            totalStrikes = 0, avgFormScore = 0,
            totalDurationSeconds = 0, avgVelocityMs = 0f, peakVelocityMs = 0f,
            weeklyBarValues = List(7) { 0f }, weeklyBarHighlights = emptySet()
        )

        val strikesByDay = IntArray(7)
        val cal = Calendar.getInstance()
        week.forEach { s ->
            cal.timeInMillis = s.timestampMs
            val dow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Mon=0
            strikesByDay[dow] += s.totalStrikes
        }
        val maxStrikes = strikesByDay.max().coerceAtLeast(1)
        val barValues  = strikesByDay.map { it.toFloat() / maxStrikes }
        val maxVal     = strikesByDay.max()
        val highlights = if (maxVal > 0) {
            strikesByDay.indices.filter { strikesByDay[it] == maxVal }.toSet()
        } else emptySet()

        return WeeklyStats(
            sessions             = week,
            totalStrikes         = week.sumOf { it.totalStrikes },
            avgFormScore         = week.map { it.formScore }.average().toInt(),
            totalDurationSeconds = week.sumOf { it.durationSeconds },
            avgVelocityMs        = week.map { it.peakVelocityMs }.average().toFloat(),
            peakVelocityMs       = week.maxOf { it.peakVelocityMs },
            weeklyBarValues      = barValues,
            weeklyBarHighlights  = highlights
        )
    }

    // ── Local persistence helpers (scoped per uid) ───────────────────────────
    private fun keySessions(uid: String) = "sessions_json_$uid"
    private fun keyPoints(uid: String)   = "points_$uid"
    private fun keyVouchers(uid: String) = "vouchers_json_$uid"
    private fun keyGoal(uid: String)     = "goal_$uid"
    private fun keyProgramRuns(uid: String)     = "program_sessions_$uid"
    private fun keyProgramPoints(uid: String)   = "program_points_$uid"
    private fun keyProgramLevel(uid: String)    = "program_selected_level_$uid"
    private fun keyProgramLastDate(uid: String) = "program_last_completed_date_$uid"
    private fun keyCustomTrainings(uid: String) = "custom_trainings_json_$uid"
    private fun keyCustomPlans(uid: String)     = "custom_plans_json_$uid"
    private fun keyArcadeBestScore(uid: String) = "arcade_best_score_$uid"
    private fun keyArcadeBestRound(uid: String) = "arcade_best_round_$uid"

    private fun stepsToJson(steps: List<CustomTrainingStep>): JSONArray {
        val arr = JSONArray()
        steps.forEach { s ->
            arr.put(JSONObject().apply {
                put("punch", s.punchOptionKey)
                put("reps", s.reps)
            })
        }
        return arr
    }

    private fun parseStepsJson(json: String): List<CustomTrainingStep> = try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            CustomTrainingStep(
                punchOptionKey = o.optString("punch", "JAB"),
                reps = o.optInt("reps", 15).coerceIn(5, 200)
            )
        }
    } catch (_: Exception) { emptyList() }

    private fun planDaysToJson(days: List<CustomPlanDay>): JSONArray {
        val arr = JSONArray()
        days.forEach { d ->
            arr.put(JSONObject().apply {
                put("day", d.dayNumber)
                put("title", d.title)
                put("steps", stepsToJson(d.steps))
            })
        }
        return arr
    }

    private fun parsePlanDaysJson(json: String): List<CustomPlanDay> = try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val stepsArr = o.optJSONArray("steps")
            val steps = if (stepsArr != null) parseStepsJson(stepsArr.toString()) else emptyList()
            CustomPlanDay(
                dayNumber = o.optInt("day", i + 1),
                title = o.optString("title", "Day ${i + 1}"),
                steps = steps
            )
        }
    } catch (_: Exception) { emptyList() }

    private fun persistCustomTrainingsLocal(uid: String, items: List<CustomTraining>) {
        if (!initialized) return
        val arr = JSONArray()
        items.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("createdAtMs", t.createdAtMs)
                put("steps", stepsToJson(t.steps))
            })
        }
        prefs.edit { putString(keyCustomTrainings(uid), arr.toString()) }
    }

    private fun loadCustomTrainingsLocal(uid: String): List<CustomTraining> {
        if (!initialized) return emptyList()
        val json = prefs.getString(keyCustomTrainings(uid), null) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val steps = o.optJSONArray("steps")?.let { parseStepsJson(it.toString()) } ?: emptyList()
                if (steps.isEmpty()) return@mapNotNull null
                CustomTraining(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    steps = steps,
                    createdAtMs = o.optLong("createdAtMs", 0L)
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun persistCustomPlansLocal(uid: String, items: List<CustomPlan>) {
        if (!initialized) return
        val arr = JSONArray()
        items.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("createdAtMs", p.createdAtMs)
                put("days", planDaysToJson(p.days))
                val comp = JSONArray()
                p.completedDays.sorted().forEach { comp.put(it) }
                put("completedDays", comp)
            })
        }
        prefs.edit { putString(keyCustomPlans(uid), arr.toString()) }
    }

    private fun loadCustomPlansLocal(uid: String): List<CustomPlan> {
        if (!initialized) return emptyList()
        val json = prefs.getString(keyCustomPlans(uid), null) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val days = o.optJSONArray("days")?.let { parsePlanDaysJson(it.toString()) } ?: emptyList()
                if (days.isEmpty()) return@mapNotNull null
                val compArr = o.optJSONArray("completedDays")
                val comp = mutableSetOf<Int>()
                if (compArr != null) {
                    for (j in 0 until compArr.length()) comp.add(compArr.getInt(j))
                }
                CustomPlan(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    days = days,
                    completedDays = comp,
                    createdAtMs = o.optLong("createdAtMs", 0L)
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun persistProgramLocal(uid: String, program: ProgramProgress) {
        if (!initialized) return
        prefs.edit {
            putInt(keyProgramRuns(uid), program.sessions)
            putInt(keyProgramPoints(uid), program.points)
            putInt(keyProgramLevel(uid), program.selectedLevel ?: 0)
            if (program.lastCompletedDate != null) {
                putString(keyProgramLastDate(uid), program.lastCompletedDate)
            } else {
                remove(keyProgramLastDate(uid))
            }
        }
    }

    private fun loadProgramLocal(uid: String): ProgramProgress {
        if (!initialized) return ProgramProgress()
        val savedLevel = prefs.getInt(keyProgramLevel(uid), 0)
            .takeIf { it in 1..ProgramProgress.MAX_LEVEL }
        return ProgramProgress(
            sessions = prefs.getInt(keyProgramRuns(uid), 0),
            points = prefs.getInt(keyProgramPoints(uid), 0),
            selectedLevel = savedLevel,
            lastCompletedDate = prefs.getString(keyProgramLastDate(uid), null)
        )
    }

    private fun persistSessionsLocal(uid: String, sessions: List<TrainingSession>) {
        if (!initialized) return
        val arr = JSONArray()
        sessions.forEach { s ->
            val obj = JSONObject().apply {
                put("ts",  s.timestampMs)
                put("str", s.totalStrikes)
                put("fs",  s.formScore)
                put("dur", s.durationSeconds)
                put("vel", s.peakVelocityMs.toDouble())
                val counts = JSONObject()
                s.strikeCounts.forEach { (k, v) -> counts.put(k, v) }
                put("counts", counts)
            }
            arr.put(obj)
        }
        prefs.edit { putString(keySessions(uid), arr.toString()) }
    }

    private fun loadSessionsLocal(uid: String): List<TrainingSession> {
        if (!initialized) return emptyList()
        val json = prefs.getString(keySessions(uid), null) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val counts = mutableMapOf<String, Int>()
                val countsObj = o.optJSONObject("counts")
                countsObj?.keys()?.forEach { k -> counts[k] = countsObj.getInt(k) }
                TrainingSession(
                    timestampMs     = o.getLong("ts"),
                    totalStrikes    = o.getInt("str"),
                    formScore       = o.getInt("fs"),
                    durationSeconds = o.getInt("dur"),
                    peakVelocityMs  = o.getDouble("vel").toFloat(),
                    strikeCounts    = counts
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun persistVouchersLocal(uid: String, vouchers: List<UserVoucher>) {
        if (!initialized) return
        val arr = JSONArray()
        vouchers.forEach { v ->
            val obj = JSONObject().apply {
                put("id", v.id)
                put("code", v.code)
                put("title", v.title)
                put("subtitle", v.subtitle)
                put("expiry", v.expiry)
                put("used", v.used)
                put("redeemedAtMs", v.redeemedAtMs)
            }
            arr.put(obj)
        }
        prefs.edit { putString(keyVouchers(uid), arr.toString()) }
    }

    private fun loadVouchersLocal(uid: String): List<UserVoucher> {
        if (!initialized) return emptyList()
        val json = prefs.getString(keyVouchers(uid), null) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                UserVoucher(
                    id = o.getString("id"),
                    code = o.getString("code"),
                    title = o.getString("title"),
                    subtitle = o.optString("subtitle", ""),
                    expiry = o.optString("expiry", ""),
                    used = o.optBoolean("used", false),
                    redeemedAtMs = o.optLong("redeemedAtMs", 0L)
                )
            }
        } catch (_: Exception) { emptyList() }
    }
}
