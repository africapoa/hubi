package com.africapoa.hubi.ui.jobs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.africapoa.hubi.data.booking.JobStatus

/**
 * Status colors used throughout the timeline.
 */
object TimelineColors {
    val green = Color(0xFF4CAF50)      // ACCEPTED, completed states
    val purple = Color(0xFF9C27B0)     // EN_ROUTE
    val cyan = Color(0xFF00BCD4)       // ARRIVED
    val orange = Color(0xFFFF9800)     // IN_PROGRESS
    val blue = Color(0xFF2196F3)       // COMPLETED/AWAITING
    val gray = Color.LightGray         // Inactive/pending

    fun forStatus(status: JobStatus): Color = when (status) {
        JobStatus.ACCEPTED -> green
        JobStatus.EN_ROUTE -> purple
        JobStatus.ARRIVED -> cyan
        JobStatus.IN_PROGRESS -> orange
        JobStatus.PROVIDER_COMPLETED, JobStatus.CLIENT_CONFIRMED, JobStatus.COMPLETED -> blue
        else -> gray
    }
}

/**
 * Timeline step definition with role-aware text.
 */
data class TimelineStepDef(
    val status: JobStatus,
    val icon: ImageVector,
    val activeColor: Color
) {
    /**
     * Get title based on role and service model.
     */
    fun getTitle(role: JobRole, serviceModel: String): String {
        val isAtLocation = serviceModel == "at_location"
        return when (status) {
            JobStatus.ACCEPTED -> when {
                role is JobRole.Provider -> "Umekubali"
                else -> "Imekubaliwa"
            }
            JobStatus.EN_ROUTE -> when {
                role is JobRole.Customer && isAtLocation -> "Uko njiani"
                role is JobRole.Customer -> "Ameanza kuja"
                isAtLocation -> "Mteja njiani"
                else -> "Uko njiani"
            }
            JobStatus.ARRIVED -> when {
                role is JobRole.Customer && isAtLocation -> "Umefika"
                role is JobRole.Customer -> "Amefika"
                isAtLocation -> "Mteja amefika"
                else -> "Umefika"
            }
            JobStatus.IN_PROGRESS -> "Kazi inaendelea"
            JobStatus.PROVIDER_COMPLETED -> when (role) {
                is JobRole.Provider -> "Umekamilisha"
                else -> "Amekamilisha"
            }
            JobStatus.CLIENT_CONFIRMED -> "Imethibitishwa"
            JobStatus.COMPLETED -> "Imekamilika"
            else -> status.name
        }
    }

    /**
     * Get description based on role and service model.
     */
    fun getDescription(role: JobRole, serviceModel: String): String {
        val isAtLocation = serviceModel == "at_location"
        return when (status) {
            JobStatus.ACCEPTED -> when {
                role is JobRole.Customer && isAtLocation ->
                    "Bonyeza 'Ninaanza safari' unapoanza kwenda"
                role is JobRole.Customer ->
                    "Mtoa huduma amekubali ombi lako"
                isAtLocation ->
                    "Mteja ataanza safari kuja kwako"
                else ->
                    "Anza safari kwenda kwa mteja"
            }
            JobStatus.EN_ROUTE -> when {
                role is JobRole.Customer && isAtLocation ->
                    "Unaenda kwa mtoa huduma"
                role is JobRole.Customer ->
                    "Mtoa huduma yuko njiani"
                isAtLocation ->
                    "Mteja yuko njiani kuja kwako"
                else ->
                    "Unaenda kwa mteja"
            }
            JobStatus.ARRIVED -> when {
                role is JobRole.Customer && isAtLocation ->
                    "Umefika kwa mtoa huduma"
                role is JobRole.Customer ->
                    "Mtoa huduma amefika kwako"
                else ->
                    "Anza kazi sasa"
            }
            JobStatus.IN_PROGRESS -> when (role) {
                is JobRole.Provider -> "Kamilisha huduma zilizochaguliwa"
                else -> "Mtoa huduma anafanya kazi"
            }
            JobStatus.PROVIDER_COMPLETED -> when (role) {
                is JobRole.Provider -> "Unasubiri mteja kuthibitisha"
                else -> "Thibitisha kazi imekamilika vizuri"
            }
            JobStatus.CLIENT_CONFIRMED -> when (role) {
                is JobRole.Provider -> "Thibitisha umepokea malipo"
                else -> "Unasubiri mtoa huduma kuthibitisha malipo"
            }
            JobStatus.COMPLETED -> "Kazi imekamilika kikamilifu"
            else -> ""
        }
    }

    /**
     * Get expanded detail title.
     */
    fun getDetailTitle(role: JobRole, serviceModel: String): String {
        val isAtLocation = serviceModel == "at_location"
        return when (status) {
            JobStatus.ACCEPTED -> "Ombi Limekubaliwa"
            JobStatus.EN_ROUTE -> when {
                role is JobRole.Customer && isAtLocation -> "Uko Njiani"
                role is JobRole.Customer -> "Mtoa Huduma Njiani"
                isAtLocation -> "Mteja Njiani"
                else -> "Safari"
            }
            JobStatus.ARRIVED -> when {
                role is JobRole.Customer && isAtLocation -> "Umefika"
                role is JobRole.Customer -> "Amefika"
                else -> "Umefika"
            }
            JobStatus.IN_PROGRESS -> "Kazi Inaendelea"
            JobStatus.PROVIDER_COMPLETED -> "Kazi Imekamilika"
            JobStatus.CLIENT_CONFIRMED -> "Malipo"
            JobStatus.COMPLETED -> "Imekamilika"
            else -> status.name
        }
    }
}

/**
 * Timeline step definitions.
 */
object TimelineStepDefinitions {
    val steps = listOf(
        TimelineStepDef(
            status = JobStatus.ACCEPTED,
            icon = Icons.Default.CheckCircle,
            activeColor = TimelineColors.green
        ),
        TimelineStepDef(
            status = JobStatus.EN_ROUTE,
            icon = Icons.Default.DirectionsCar,
            activeColor = TimelineColors.purple
        ),
        TimelineStepDef(
            status = JobStatus.ARRIVED,
            icon = Icons.Default.LocationOn,
            activeColor = TimelineColors.cyan
        ),
        TimelineStepDef(
            status = JobStatus.IN_PROGRESS,
            icon = Icons.Default.Build,
            activeColor = TimelineColors.orange
        ),
        TimelineStepDef(
            status = JobStatus.PROVIDER_COMPLETED,
            icon = Icons.Default.AssignmentTurnedIn,
            activeColor = TimelineColors.blue
        ),
        TimelineStepDef(
            status = JobStatus.CLIENT_CONFIRMED,
            icon = Icons.Default.Payments,
            activeColor = TimelineColors.blue
        ),
        TimelineStepDef(
            status = JobStatus.COMPLETED,
            icon = Icons.Default.Verified,
            activeColor = TimelineColors.green
        )
    )

    /**
     * Get step definition for a status.
     */
    fun forStatus(status: JobStatus): TimelineStepDef? = steps.find { it.status == status }

    /**
     * Get applicable steps for a given role.
     * Customer doesn't see CLIENT_CONFIRMED step (that's provider confirming payment).
     */
    fun getStepsForRole(role: JobRole): List<TimelineStepDef> {
        return when (role) {
            is JobRole.Customer -> steps.filter { it.status != JobStatus.CLIENT_CONFIRMED }
            is JobRole.Provider -> steps
        }
    }

    /**
     * Get the step index for a given status.
     */
    fun getStepIndex(status: JobStatus, role: JobRole): Int {
        val roleSteps = getStepsForRole(role)
        return roleSteps.indexOfFirst { it.status == status }
    }

    /**
     * Check if a status is past a given step.
     */
    fun isStatusPastStep(currentStatus: JobStatus, stepStatus: JobStatus, role: JobRole): Boolean {
        val currentIndex = getStepIndex(currentStatus, role)
        val stepIndex = getStepIndex(stepStatus, role)
        return currentIndex > stepIndex
    }
}
