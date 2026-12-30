-- What a phone gives up is now kept in history alone. A row added to records for it read as a deletion, and the
-- phone then deleted what it still had. This removes those rows. What they held stays in record_history.
DELETE FROM records WHERE contents IS NULL
  AND EXISTS (SELECT 1 FROM record_history AS h WHERE h.collection_id = records.collection_id
              AND h.record_id = records.record_id AND h.is_left_out = 1)
  AND NOT EXISTS (SELECT 1 FROM record_history AS h WHERE h.collection_id = records.collection_id
                  AND h.record_id = records.record_id AND h.is_left_out = 0);
