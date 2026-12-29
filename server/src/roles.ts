/**
 * What a membership allows, and the only thing that decides who can open a collection. 'owner' and 'editor' can
 * change it. 'copy' can only read a frozen copy. 'released' is one she is done with: nothing shows it to her, and it
 * stays until she deletes her account.
 */
export const CAN_CHANGE = "('owner', 'editor')";
export const CAN_READ = "('owner', 'editor', 'copy')";

/** The format of a shared garden or seed list, so an app from before sharing asks to be updated. */
export const SHARED_FORMAT_VERSION = 2;
