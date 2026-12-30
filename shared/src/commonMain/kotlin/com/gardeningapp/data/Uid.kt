package com.gardeningapp.data

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** A new permanent ID. A row keeps its `uid` for life, on every phone and online. See docs/decisions/accounts.md. */
@OptIn(ExperimentalUuidApi::class)
internal fun newUid(): String = Uuid.random().toString()

/** A permanent ID that sorts after every earlier one, so harvests keep the order she logged them on any phone. */
@OptIn(ExperimentalUuidApi::class)
internal fun newHarvestUid(): String = Uuid.generateV7().toString()
