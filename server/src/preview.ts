/**
 * What someone holding a working link may see before joining: first names, each shared garden's name and map with
 * what's growing or planned, and each packet's crop, variety and year. Each field is picked by name, so nothing else
 * in a record can leak. These names are the ones test/sample-garden.json holds, which the phone's tests read too.
 */
export async function preview(db: D1Database, householdId: string): Promise<Response> {
  const shared = "r.collection_id IN (SELECT id FROM collections WHERE household_id = ?1) AND r.contents IS NOT NULL";
  const field = (name: string, from = "r") => `json_extract(${from}.contents, '$.${name}') AS ${name}`;
  const [people, gardens, beds, plantings, seeds] = await db.batch<Record<string, unknown>>(
    [
      `SELECT name, role FROM household_members WHERE household_id = ?1 AND left_day IS NULL ORDER BY joined_at, id`,
      `SELECT r.collection_id AS collection, ${field("name")} FROM records AS r
       WHERE ${shared} AND r.kind = 'garden' AND json_extract(r.contents, '$.removedDate') IS NULL
       ORDER BY name`,
      `SELECT r.collection_id AS collection, r.record_id AS id, ${field("name")}, ${field("rowCount")},
              ${field("columnCount")}, ${field("yardX")}, ${field("yardY")}, ${field("quarterTurns")}
       FROM records AS r
       WHERE ${shared} AND r.kind = 'bed' AND json_extract(r.contents, '$.archivedDate') IS NULL`,
      `SELECT r.collection_id AS collection, ${field("bedId")}, ${field("cropName")}, ${field("variety")},
              ${field("areaLeft")}, ${field("areaTop")}, ${field("areaWidth")}, ${field("areaHeight")},
              ${field("sowing")}, ${field("plantCount")}, ${field("isPlanned")}
       FROM records AS r
       WHERE ${shared} AND r.kind = 'planting' AND json_extract(r.contents, '$.removedDate') IS NULL`,
      `SELECT ${field("name", "c").replace(" AS name", " AS crop")}, ${field("variety")}, ${field("year")}
       FROM records AS r LEFT JOIN records AS c
         ON c.collection_id = r.collection_id AND c.record_id = json_extract(r.contents, '$.cropId')
       WHERE ${shared} AND r.kind = 'packet'
       ORDER BY crop, variety`,
    ].map((sql) => db.prepare(sql).bind(householdId)),
  );

  const rows = (result: typeof people) => result?.results ?? [];
  const inGarden = (result: typeof people, collection: unknown) =>
    rows(result).filter((row) => row.collection === collection);
  return Response.json({
    owner: rows(people).find((person) => person.role === "owner")?.name,
    people: rows(people).map((person) => person.name),
    gardens: rows(gardens).map(({ collection, name }) => ({
      id: collection,
      name,
      beds: inGarden(beds, collection).map(({ collection: _, id, ...bed }) => ({
        ...bed,
        plantings: inGarden(plantings, collection)
          .filter((planting) => planting.bedId === id)
          .map(({ collection: __, bedId: ___, isPlanned, ...planting }) => ({
            ...planting,
            isPlanned: Boolean(isPlanned),
          })),
      })),
    })),
    seeds: rows(seeds),
  });
}
