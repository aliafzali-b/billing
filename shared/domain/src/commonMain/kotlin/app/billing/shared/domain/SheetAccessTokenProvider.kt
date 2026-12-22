package app.billing.shared.domain

interface SheetAccessTokenProvider {
    /** Returns null when the user must sign in or give consent first. */
    suspend fun accessToken(): String?
}
