# Strings: harvest logging

Copywriter checked, approved 2026-12-22. `strings.json` holds the prototype’s copy; where the two differ, this file wins.

| Key | Text | Where |
| --- | --- | --- |
| `harvest_log` | Log harvest | Buttons, sheet title |
| `harvest_edit` | Edit harvest | Sheet title, screen-reader action on a row |
| `harvest_when` | When | Date field |
| `harvest_details` | Details (optional) | Text field |
| `harvest_details_placeholder` | e.g. a big bowl, a few split | Text field |
| `harvest_clear_note` | The planting came out the same day. It will move to History. | Under the switch when it’s on |
| `harvest_save_and_clear` | Save and clear | Button when the switch is on |
| `harvest_delete` | Delete harvest | Edit sheet |
| `harvest_delete_title` | Delete this harvest? | Dialog |
| `harvest_delete_body` | `The harvest from %1$s will be deleted.` | Dialog; “Sat, Jul 18” |
| `harvest_delete_body_only` | `This is your only harvest from %1$s. The planting will go back to growing.` | Dialog, only if the planting is growing and she didn’t tap Start harvest |
| `harvest_delete_keep`, `harvest_delete_confirm` | Keep harvest, Delete | Dialog |
| `harvest_heading` | Harvests | Details, History |
| `harvest_show_all` | one: `Show %1$d harvest`, other: `Show all %1$d harvests` | Details, from 4 up |
| `message_harvest_logged`, `_updated`, `_deleted` | Harvest logged. Harvest updated. Harvest deleted. | Three banners, each with Undo |
| `message_harvest_start_updated` | Harvest start date updated. | Banner after correcting “Harvesting since”, which says “Harvest updated.” today |
| `tray_last_harvest` | `Last harvest %1$s` | Tray; takes the next two keys or `date_days_ago` |
| `date_today_inline`, `date_yesterday_inline` | today, yesterday | Inside a sentence |
| `bed_planting_harvesting` | `%1$s, harvesting` | Screen reader on the map; takes the whole planting description |
| `history_harvesting`, `history_harvested` | Harvesting, Harvested | History tag and row labels |
| `history_since` | `Since %1$s` | Harvesting row; “Jul 2, 2026” |
| `harvest_weeks` | one: `%1$d week`, other: `%1$d weeks` | Harvest length |
| `reminder_last_time_harvest_length` | one: `Last time, you started harvesting these after %1$d day and picked for %2$s.` other: `Last time, you started harvesting these after %1$d days and picked for %2$s.` | Details after planting, Harvest reminder |
| `clear_body_harvests` | `When did the %1$s come out? It will move to History with your notes and harvests.` | Clear sheet, when harvests are logged |
| `notes_card_empty`, `notes_hint` | Add details such as when it peaked, any pests, or whether you’d grow it again. | Changed: “how much it gave” is gone |
| `history_undo_clear` | Undo clear | History details |
| `message_clear_undone` | `%1$s put back in the garden.` | Banner; “Music Garlic” |

Reused: `form_save`, `details_clear`, `history_days`, `date_range`, `undo`, and `reminder_message_save_failed` when a harvest can’t be saved.

## Banner fixes

The first build PR also shortens these. Keys left unused are deleted.

| Key | New text |
| --- | --- |
| `message_crop_cleared` | `%1$s cleared.` |
| `message_bed_added` | `%1$s added.` |
| `message_bed_archived` | Reuse `message_bed_removed`: `%1$s removed.` |
| `message_bed_overlap` | Beds can’t overlap. |
| `message_areas_overlap` (new; banner only, the form keeps `error_areas_overlap`) | Plantings can’t overlap. |
| `message_no_room_to_rotate` | No room to rotate here. |
| `packet_saved_scan_next`, `packet_saved_add_next` | Reuse `packet_saved` |
| `packet_saved_year_scan_next`, `packet_saved_year_add_next` | Reuse `packet_saved_year` |
| `reminder_message_done_next` | Reuse `reminder_message_done` |
| `reminder_message_skipped` | Reuse `reminder_message_skipped_last` |
| `reminder_message_harvest_deleted` | Harvest reminder deleted. |
| `reminder_message_type_on`, `reminder_message_type_off` | Reuse the `_none` versions, such as “Thin reminders are on.” |
| `reminder_message_undo_failed` | `There’s no room to bring %1$s back. Add it again on open ground.` |
| `reminder_message_harvest_updated` (new; saving a Harvest reminder) | Harvest reminder updated. |
| `notification_done_next` | Reuse `notification_done`: Marked done. |
| `highlight_empty` | `%1$s is empty.` |
