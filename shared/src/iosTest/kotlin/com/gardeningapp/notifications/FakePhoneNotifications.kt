package com.gardeningapp.notifications

/** The notification center as iOS behaves, remembering what was asked of it. */
internal class FakePhoneNotifications(var access: NotificationAccess = NotificationAccess.Allowed) :
    PhoneNotifications {
    val scheduled = mutableMapOf<String, IosNotification>()
    val showing = mutableMapOf<String, IosNotification>()

    /** The ids added and removed, in order. */
    val changes = mutableListOf<String>()

    override suspend fun access(): NotificationAccess = access

    override suspend fun requestAccess() {
        access = NotificationAccess.Allowed
    }

    override suspend fun pending(): List<IosNotification> = scheduled.values.toList()

    override suspend fun delivered(): List<IosNotification> = showing.values.toList()

    override suspend fun add(notification: IosNotification) {
        changes += "add ${notification.id}"
        if (notification.at == null) {
            scheduled.remove(notification.id)
            showing[notification.id] = notification
        } else {
            scheduled[notification.id] = notification
        }
    }

    override fun removePending(ids: List<String>) {
        ids.forEach { if (scheduled.remove(it) != null) changes += "cancel $it" }
    }

    override fun removeDelivered(ids: List<String>) {
        ids.forEach { showing.remove(it) }
    }

    /** As when its time comes. */
    fun show(id: String) {
        showing[id] = requireNotNull(scheduled.remove(id)) { "$id isn't scheduled" }
    }
}
