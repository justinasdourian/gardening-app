package com.gardeningapp.data.timing

import com.gardeningapp.data.Sowing

/** What a suggestion was asked for. [crop] and [variety] are matching keys, so case and spacing don't ask twice. */
internal data class SuggestionKey(val crop: String, val variety: String, val sowing: Sowing, val zone: Int)
