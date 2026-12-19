package com.rideapp.rider

import kotlinx.coroutines.delay

/**
 * Mobile number se Aadhaar-linked naam laane ki jagah.
 *
 * Asli app mein yahan backend API call hogi. Backend ek licensed KYC provider
 * (jaise DigiLocker / eKYC partner) se user ki consent ke saath naam laayega.
 * Client app seedha UIDAI/Aadhaar se naam nahi la sakta.
 *
 * Abhi demo naam return hota hai. Asli API aane par sirf is function ka body badalna hai.
 */
object KycRepository {
    suspend fun nameForPhone(phone: String): String {
        delay(600) // network jaisa delay (demo)
        return "Demo User"
    }
}
