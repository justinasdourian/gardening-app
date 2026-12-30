package com.gardeningapp.data.online

/** Thrown when she changed something after the records being replaced were read. Read and merge again. */
class PhoneChangedException : IllegalStateException("The phone changed since it was read")
