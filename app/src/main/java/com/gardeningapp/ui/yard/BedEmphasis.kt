package com.gardeningapp.ui.yard

/** How a bed stands out while it is being edited. */
enum class BedEmphasis {
    None,

    /** The bed the edit tray is about, outlined in green. */
    Selected,

    /** The selected bed, held over another bed, so it can't be dropped there. Outlined in red and faded. */
    Blocked,

    /** A bed waiting to be emptied before removal. Its squares with a crop are outlined in red. */
    ClearCrops,
}
