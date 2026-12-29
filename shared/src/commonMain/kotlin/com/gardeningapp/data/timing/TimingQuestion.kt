package com.gardeningapp.data.timing

import com.gardeningapp.data.Sowing

/** What is asked about. Her ZIP code never leaves the phone, only its zone's number. */
data class TimingQuestion(val crop: String, val variety: String?, val sowing: Sowing, val zone: Int)
