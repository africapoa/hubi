package com.africapoa.hubi.ui.jobs

/**
 * All possible timeline actions.
 * Nullable callbacks mean the action is not applicable for current role/status.
 * Loading states track async operations in progress.
 */
data class TimelineActions(
    // === Navigation/Communication ===
    /** Call the other party */
    val onCall: (() -> Unit)? = null,
    /** Open navigation to other party's location */
    val onNavigate: (() -> Unit)? = null,
    /** View live path on map (during EN_ROUTE/ARRIVED) */
    val onViewLivePath: (() -> Unit)? = null,
    /** View photo full screen */
    val onPhotoClick: (() -> Unit)? = null,

    // === Provider Status Transitions ===
    /** Provider accepts job request */
    val onAccept: (() -> Unit)? = null,
    /** Provider rejects job request */
    val onReject: (() -> Unit)? = null,
    /** Provider starts traveling to customer */
    val onProviderEnRoute: (() -> Unit)? = null,
    /** Provider arrives at customer location */
    val onProviderArrived: (() -> Unit)? = null,
    /** Provider starts the job */
    val onStartJob: (() -> Unit)? = null,
    /** Provider marks job as complete */
    val onCompleteJob: (() -> Unit)? = null,
    /** Provider confirms payment received */
    val onConfirmPayment: (() -> Unit)? = null,

    // === Customer Status Transitions (at_location model) ===
    /** Customer starts traveling to provider (at_location only) */
    val onCustomerEnRoute: (() -> Unit)? = null,
    /** Customer arrives at provider location (at_location only) */
    val onCustomerArrived: (() -> Unit)? = null,

    // === Job Completion ===
    /** Customer confirms job completion with rating and optional review */
    val onConfirmJob: ((rating: Int, review: String?) -> Unit)? = null,
    /** Trigger mobile money payment */
    val onTriggerPayment: (() -> Unit)? = null,

    // === Item Updates ===
    /** Update individual job item status (provider only) */
    val onUpdateItemStatus: ((itemId: Int, newStatus: String) -> Unit)? = null,

    // === Loading States ===
    val isAccepting: Boolean = false,
    val isRejecting: Boolean = false,
    val isEnRouteLoading: Boolean = false,
    val isArrivedLoading: Boolean = false,
    val isStartingJob: Boolean = false,
    val isCompletingJob: Boolean = false,
    val isConfirming: Boolean = false,
    val isConfirmingPayment: Boolean = false,
    val isUpdatingItem: Int? = null  // Item ID being updated, null if none
) {
    companion object {
        /** Empty actions - useful for previews */
        val Empty = TimelineActions()
    }
}
