package com.gardeningapp.data.timing

/** The online timing service. It never throws for a failed request. */
fun interface TimingClient {
    suspend fun ask(question: TimingQuestion, phoneId: String): TimingReply
}
