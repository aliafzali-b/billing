package app.billing.shared.network

class SheetsException(val reason: Reason, cause: Throwable) : Exception(reason.name, cause) {
    enum class Reason {
        OFFLINE,
        UNAUTHORIZED,

        /** The sheet was deleted, or it belongs to another Google account. */
        SHEET_UNAVAILABLE,
        OTHER,
    }
}
