# Strings: harvest dates, reminders and notifications

Rules for the values passed in:

- **Name** is the variety then the crop, exactly as typed: “Nantes Carrot”. With no variety, it is the crop alone: “Tomato”. Never pluralize it, lowercase it or put “the” or “your” in front. Sentences call it “it”.
- **Date** is “Mon, Jul 13”. **Short date** is “Jul 13”. **Reminder** is Plant, Harvest, Thin, Fertilize or the gardener’s own words.
- “Reuse” in Used for means the key is already in `strings.xml` with this text. Every other key is new.
- When a count is 0, use the `_none` key where there is one, never the plural.
- Group lines name each crop once, so two beds of carrots never read “Nantes Carrot and Nantes Carrot”. If only one name is left, show it alone.

## Shell and map

| Key | Text | Used for |
| --- | --- | --- |
| tab_todo | To do | Tab name |
| settings | Settings | Cog label, screen title |
| reminder_next | Next: %1$s, %2$s | Tray; reminder, date |
| done | Done | Reuse; row button |
| reminder_action_planted | Planted | Row button, planned planting |
| reminder_start_harvest | Start harvest | Row, sheet, notification button |
| reminder_plant_ask | Did you plant it on %1$s? | Tray question; date |
| reminder_plant_yes | Yes | Answer to tray question |
| reminder_plant_another_day | Another day | Answer to tray question |
| tray_harvesting_since | Harvesting since %1$s | Tray; short date |
| todo_bar_this_week | one: %1$d this week / other: %1$d this week | Garden bar count |
| todo_bar_next | Next | Garden bar, nothing this week |
| todo_bar_line | %1$s · %2$s | Bar; day, what |
| todo_bar_may_be_ready | %1$s may be ready | Bar, harvest; name |
| todo_bar_action | %1$s %2$s | Bar, built-in reminder; name |
| todo_bar_action_custom | %1$s · %2$s | Bar, custom reminder; name |
| a11y_todo_bar_this_week | one: %1$d reminder this week. Next: %2$s. / other: %1$d reminders this week. Next: %2$s. | Bar, screen reader |
| a11y_todo_bar_next | Next reminder: %1$s. | Bar, nothing this week |
| a11y_todo_bar_line | %1$s, %2$s | Spoken bar line; day, what |
| a11y_todo_bar_open | Open To do | Bar tap action |

`date_today` (Today) already exists. Reuse it for the day in the bar.

## To do

| Key | Text | Used for |
| --- | --- | --- |
| todo_list | List | View switch |
| todo_calendar | Calendar | View switch |
| date_today | Today | Reuse; section heading |
| todo_section_earlier | Earlier | Section heading |
| todo_section_this_week | This week | Section heading |
| todo_section_next_week | Next week | Section heading |
| todo_section_later_in | Later in %1$s | Section heading; month |
| todo_clear_reminders | Clear reminders | Button in Earlier |
| reminder_type_plant | Plant | Reminder name |
| reminder_type_harvest | Harvest | Reminder name |
| reminder_type_thin | Thin | Reminder name |
| reminder_type_fertilize | Fertilize | Reminder name |
| todo_row_place | %1$s · %2$s | Row; name, bed |
| todo_row_may_be_ready | May be ready · %1$s | Harvest row; name, bed |
| todo_row_repeats | %1$s · Repeats %2$s | Row; place, inline repeat |
| todo_group_title | one: %1$s %2$d planting / other: %1$s %2$d plantings | Harvest, Thin, Fertilize group |
| todo_group_title_plant | one: Plant %1$d crop / other: Plant %1$d crops | Plant group |
| todo_group_title_custom | one: %1$s · %2$d planting / other: %1$s · %2$d plantings | Custom reminder group |
| todo_group_two | %1$s and %2$s | Group line, two names |
| todo_group_more | one: %1$s and %2$d more / other: %1$s and %2$d more | Group line, three or more |
| todo_mark_n_done | one: Mark %1$d done / other: Mark %1$d done | Group button |
| todo_mark_n_planted | one: Mark %1$d planted / other: Mark %1$d planted | Plant group button |
| todo_start_n_harvests | one: Start %1$d harvest / other: Start %1$d harvests | Harvest group button |
| details_edit | Edit | Reuse; reminder action |
| reminder_delete | Delete | Reminder action, dialog confirm |
| tray_cancel_plan | Cancel plan | Reuse; plan action |
| todo_see_planting | See planting | Reminder action |
| a11y_todo_see | See %1$s | See planting; name |
| todo_no_harvest_date | Add a harvest date for %1$s | Row, no harvest date |
| todo_empty | Reminders to plant, thin and harvest will appear here after you add a planting. | Empty, no plantings |
| todo_empty_action | Go to garden | Empty state button |
| todo_empty_no_reminders | No reminders right now. To add one, open a planting. | Empty, has plantings |
| todo_calendar_empty_day | No reminders this day. | Calendar, day with none |
| a11y_todo_previous_month | Previous month | Calendar arrow |
| a11y_todo_next_month | Next month | Calendar arrow |
| a11y_todo_day_reminders | one: %1$s, %2$d reminder / other: %1$s, %2$d reminders | Calendar day; date, count |
| a11y_todo_day_none | %1$s, no reminders | Calendar day; date |
| a11y_todo_day_today | Today, %1$s | Wraps today’s day label |
| a11y_todo_group_planting | %1$s in %2$s | Group checkbox; name, bed |
| a11y_todo_group_show | Show plantings | Expand group |
| a11y_todo_group_hide | Hide plantings | Collapse group |
| a11y_todo_row_button | %1$s: %2$s | Row button; button text, name |

Screen readers already say checked, on, off and selected. Set those as states, not text.

## Finishing a reminder

| Key | Text | Used for |
| --- | --- | --- |
| reminder_when_planted | one: When did you plant it? / other: When did you plant them? | Sheet title; planting count |
| reminder_when_harvest | When did you start harvesting? | Sheet title |
| reminder_when_done | When was this done? | Sheet title |
| reminder_when_last_done | When was this last done? | Sheet title, repeating |
| reminder_when_planned_day | The planned day | Date choice |
| reminder_when_reminder_day | The day of the reminder | Date choice |
| reminder_mark_not_done | Mark not done | Finished reminder action |

## Messages

| Key | Text | Used for |
| --- | --- | --- |
| undo | Undo | Message action |
| reminder_message_done | %1$s marked done. | Done, no repeat |
| reminder_message_done_next | %1$s marked done. Next is %2$s. | Done, repeats; date |
| reminder_message_planted | %1$s planted. | Planted; name |
| reminder_message_harvest_started | Harvest started. | One harvest started |
| reminder_message_n_planted | one: %1$d crop planted. / other: %1$d crops planted. | Plant group done |
| reminder_message_n_harvests | one: %1$d harvest started. / other: %1$d harvests started. | Harvest group started |
| reminder_message_n_thinned | one: %1$d planting thinned. / other: %1$d plantings thinned. | Thin group done |
| reminder_message_n_fertilized | one: %1$d planting fertilized. / other: %1$d plantings fertilized. | Fertilize group done |
| reminder_message_n_custom_done | one: %1$s marked done for %2$d planting. / other: %1$s marked done for %2$d plantings. | Custom group done |
| reminder_message_moved | %1$s moved to %2$s. | Reminder moved; date or timing |
| reminder_message_plan_moved | %1$s moved to %2$s. | Plan moved; name, date |
| reminder_message_updated | %1$s updated. | Reminder edited |
| reminder_message_added | %1$s added for %2$s. | Added; date or timing |
| reminder_message_skipped | %1$s skipped for %2$s. Next is %3$s. | Skipped, repeats |
| reminder_message_skipped_last | %1$s skipped for %2$s. | Skipped, no more repeats |
| reminder_message_deleted | %1$s deleted. | Reminder deleted |
| reminder_message_not_done | %1$s marked not done. | Marked not done |
| reminder_message_plan_canceled | Plan for %1$s canceled. | Plan canceled; name |
| reminder_message_cleared | Earlier reminders cleared. | Earlier section cleared |
| reminder_message_type_on | one: %1$s reminders are on. %2$d reminder added. / other: %1$s reminders are on. %2$d reminders added. | Type switched on |
| reminder_message_type_on_none | %1$s reminders are on. | Type on, none added |
| reminder_message_type_off | one: %1$s reminders are off. %2$d reminder hidden. / other: %1$s reminders are off. %2$d reminders hidden. | Type switched off |
| reminder_message_type_off_none | %1$s reminders are off. | Type off, none hidden |
| reminder_message_undo_failed | Couldn’t bring %1$s back. Another planting is there now. Add it again on open ground. | Undo blocked; name |
| reminder_message_save_failed | Couldn’t save your change. Try again. | Any reminder save failed |

## Planting tray

| Key | Text | Used for |
| --- | --- | --- |
| history_growing | Growing | Reuse; tag |
| tray_tag_planned | Planned | Tag |
| tray_packet_line | %1$s · From your %2$s packet | Bed, packet source |
| tray_packet_line_no_source | %1$s · From your seeds | Bed, packet without source |
| tray_sprout_line | May come up around %1$s | Short date or range |
| date_range_same_month | %1$s–%2$s | “Jul 8–10”; short date, day |
| date_range | %1$s – %2$s | Range across months; short dates |
| tray_reminders_heading | Reminders | Section heading |
| tray_reminders_add | Add | Button beside heading |
| a11y_tray_reminders_add | Add a reminder | Add button, screen reader |
| reminder_around | Around %1$s | Estimated; short date |
| reminder_no_date_yet | No date yet | Reminder without a date |
| reminder_done_on | Done %1$s | Finished reminder; date |
| reminder_days_after_sowing | one: %1$d day after sowing / other: %1$d days after sowing | Timing, also in sentences |
| reminder_days_after_planting | one: %1$d day after planting / other: %1$d days after planting | Timing, also in sentences |
| reminder_last_time_thin | one: Last time, you thinned these after %1$d day. / other: Last time, you thinned these after %1$d days. | Timing suggestion |
| reminder_last_time_fertilize | one: Last time, you first fertilized these after %1$d day. / other: Last time, you first fertilized these after %1$d days. | Timing suggestion |
| reminder_last_time_harvest | one: Last time, you started harvesting these after %1$d day. / other: Last time, you started harvesting these after %1$d days. | Timing suggestion |
| reminder_use_days | one: Use %1$d day / other: Use %1$d days | Suggestion button |
| tray_notify_planting | Notify me about this planting | Switch; its spoken label too |

With no packet at all, the tray shows the bed alone.

## Edit sheet

| Key | Text | Used for |
| --- | --- | --- |
| reminder_from_packet | From your packet | Where timing came from |
| reminder_usual_timing | Your usual timing | Where timing came from |
| reminder_use_packet | Use packet timing | Button |
| reminder_use_usual | Use usual timing | Button |
| date_tomorrow | Tomorrow | Reuse; date chip |
| reminder_chip_saturday | Saturday | Date chip |
| reminder_chip_next_saturday | Next Saturday | Date chip |
| reminder_chip_next_week | Next week | Date chip |
| packet_form_days_to_maturity | Days to maturity | Reuse; stepper label |
| reminder_label_days_after_sowing | Days after sowing | Stepper label |
| reminder_label_days_after_planting | Days after planting | Stepper label |
| a11y_reminder_fewer_days | Fewer days | Stepper minus |
| a11y_reminder_more_days | More days | Stepper plus |
| reminder_remind_me | Remind me | Field label |
| reminder_repeat | Repeat | Field label |
| reminder_repeat_never | Never | Repeat choice |
| reminder_repeat_this | Repeat this reminder | Switch; its spoken label too |
| reminder_repeat_every | Repeat every | Text before number |
| reminder_repeat_unit | one: day / other: days | Text after number |
| reminder_until | Until | Field label |
| reminder_until_out | It comes out | Until choice |
| reminder_until_date | Date | Until choice |
| reminder_every_n_days | one: Every day / other: Every %1$d days | Repeat choice |
| reminder_every_n_weeks | one: Every week / other: Every %1$d weeks | Repeat choice |
| reminder_every_n_days_inline | one: every day / other: every %1$d days | Repeat inside a line |
| reminder_every_n_weeks_inline | one: every week / other: every %1$d weeks | Repeat inside a line |
| reminder_last_done | Last done | Field label |
| reminder_skip | Skip this one | Button |
| reminder_mark_done | Mark done | Sheet, notification button |
| reminder_mark_planted | Mark planted | Sheet, notification button |
| reminder_save | Save | Button |
| reminder_add_title | Add a reminder | Sheet title |
| reminder_yours | Your reminders | List heading |
| reminder_new | New reminder | Choice in list |
| reminder_field_name | Reminder | Field label |
| reminder_mode_after | After planting | Timing choice |
| reminder_mode_date | Date | Timing choice |
| reminder_add | Add reminder | Button |

## Dialogs

| Key | Text | Used for |
| --- | --- | --- |
| reminder_delete_title | Delete this reminder? | Dialog title |
| reminder_delete_body | %1$s will be deleted for %2$s in %3$s. You can add it again later. | Reminder, name, bed |
| reminder_delete_body_repeats | %1$s and its repeats will be deleted for %2$s in %3$s. You can add it again later. | Reminder, name, bed |
| reminder_delete_body_harvest | You won’t be reminded to harvest %1$s. The harvest date stays on the planting. | Harvest reminder; name |
| reminder_delete_keep | Keep reminder | Safe choice |
| cancel_plan_title | Cancel this plan? | Reuse; dialog title |
| cancel_plan_body_reminders | one: The plan for %1$s in %2$s will be canceled, along with %3$d reminder. / other: The plan for %1$s in %2$s will be canceled, along with %3$d reminders. | Name, bed, count |
| cancel_plan_body_none | The plan for %1$s in %2$s will be canceled. | Plan without reminders |
| cancel_plan_keep | Keep plan | Reuse; safe choice |
| cancel_plan_confirm | Cancel plan | Reuse; confirm button |

The two new cancel bodies replace `cancel_plan_body`. Delete the old key.

## Settings

| Key | Text | Used for |
| --- | --- | --- |
| a11y_settings_back | Back | Back arrow |
| settings_reminders | Reminders | Row and screen title |
| settings_reminders_on | Notifications on | Row line |
| settings_reminders_off | Notifications off | Row line, off or blocked |
| settings_about | About Heirloom | Row |
| settings_version | Version %1$s | Row line |
| settings_notifications | Notifications | Switch; its spoken label too |
| settings_notifications_on | Around %1$s, on days when something is due. | Switch line, on; 10 AM in the phone’s time format |
| settings_notifications_off | Off. Reminders stay in To do. | Switch line, off |
| settings_notifications_blocked | Off in your phone’s settings. Tap to turn them on. | Switch line, phone blocks them |
| settings_usual_heading | Usual reminders | Section heading |
| a11y_settings_reminder_switch | %1$s reminders | Type switch; reminder |
| settings_plant_line_day | On the planned day | Plant row line |
| settings_plant_line_before | one: %1$d day before planting / other: %1$d days before planting | Plant row line |
| settings_plant_line_off | You won’t be notified. Planting reminders stay in To do. | Plant row line, off |
| settings_harvest_line_day | On the day it may be ready | Harvest row line |
| settings_harvest_line_before | one: %1$d day before harvest / other: %1$d days before harvest | Harvest row line |
| settings_line_then | %1$s, then %2$s | Timing, inline repeat |
| settings_off_all | Off for all plantings | Type row line, off |
| settings_on_for | one: On for %1$d planting / other: On for %1$d plantings | Thin or Fertilize off, kept on some |
| settings_reset | Reset to app defaults | Button |
| settings_reset_title | Reset usual reminders? | Dialog title |
| settings_reset_body | Plant, Harvest, Thin and Fertilize will go back to the app’s timing, and Fertilize will be off. Plantings you already have keep their dates. You can’t undo this. | Dialog body |
| settings_reset_keep | Keep mine | Safe choice |
| settings_reset_confirm | Reset | Confirm button |
| settings_usual_note | New timing applies to new plantings. | Every usual reminder’s sheet note |
| settings_custom_title | Your reminder | Sheet title |
| settings_custom_note | New timing applies when you add it to a planting. | Custom reminder sheet note |
| settings_label_days_before_planting | Days before planting | Stepper label |
| settings_label_days_before_harvest | Days before harvest | Stepper label |
| settings_delete_custom_title | Delete %1$s? | Dialog title; reminder |
| settings_delete_custom_body | It will be removed from your list. Plantings that already use it will keep it. | Dialog body |

The delete dialog also uses `reminder_delete_keep` and `reminder_delete`.

## Notifications and permission

| Key | Text | Used for |
| --- | --- | --- |
| notification_channel | Reminders | Name in phone’s settings |
| notification_permission_title | Turn on notifications? | Prompt title |
| notification_permission_body | Heirloom can notify you when it may be time to plant, thin, fertilize or harvest. | Prompt body |
| notification_permission_yes | Turn on | Prompt button |
| notification_permission_no | Not now | Prompt button |
| notification_title | %1$s in %2$s | Title; name, bed |
| notification_plant | Planned for today. | Plant, on the day |
| notification_plant_ahead | Planned for %1$s. | Plant, days before; date |
| notification_harvest | May be ready to harvest. | Harvest, on the day |
| notification_harvest_ahead | May be ready to harvest around %1$s. | Days before; short date |
| notification_thin | May be ready to thin. | Thin |
| notification_fertilize | May need fertilizing. | Fertilize |
| notification_done | Marked done. | After Mark done |
| notification_done_next | Marked done. Next is %1$s. | Done, repeats; date |
| notification_planted | Planted. | After Mark planted |
| notification_harvest_started | Harvest started. | After Start harvest |
| notification_later | Remind me later | Notification button |

A custom reminder’s notification shows the gardener’s own words as typed, with no key and no added period.
