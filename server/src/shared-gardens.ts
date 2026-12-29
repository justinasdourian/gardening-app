import { freezeCopies } from "./copies.ts";
import type { Env } from "./env.ts";
import { badRequest, notFound, UUID } from "./http.ts";
import { done, guard, memberWriter, ownerOnly, readBody, stillMember, transact } from "./membership.ts";
import { SHARED_FORMAT_VERSION } from "./roles.ts";

interface Garden {
  householdId: string | null;
  role: string;
}

/** A finished garden that the account can change, or null. */
function findGarden(db: D1Database, accountId: string, id: string): Promise<Garden | null> {
  return db
    .prepare(
      `SELECT c.household_id AS householdId, m.role FROM collections AS c
       JOIN memberships AS m ON m.collection_id = c.id AND m.account_id = ?
       WHERE c.id = ? AND c.kind = 'garden' AND c.is_ready = 1 AND m.role IN ('owner', 'editor')`,
    )
    .bind(accountId, id)
    .first<Garden>();
}

/** POST /v1/household/gardens: shares a garden of hers with everyone in the household. */
export async function shareGarden(request: Request, env: Env): Promise<Response> {
  const writer = await memberWriter(request, env);
  if (writer instanceof Response) return writer;
  const value = (await readBody(request))?.id;
  if (typeof value !== "string" || !UUID.test(value)) return badRequest();
  const id = value.toLowerCase();
  const { member } = writer;

  const refusal = await transact(
    env.DB,
    async () => {
      const garden = await findGarden(env.DB, writer.accountId, id);
      if (!garden) return notFound();
      return garden.householdId === member.householdId ? done() : null;
    },
    () => [
      stillMember(env.DB, writer),
      guard(
        env.DB,
        `EXISTS (SELECT 1 FROM collections AS c JOIN memberships AS m ON m.collection_id = c.id
                 WHERE c.id = ?1 AND c.household_id IS NULL AND m.account_id = ?2 AND m.role = 'owner')`,
        id,
        writer.accountId,
      ),
      env.DB.prepare(
        `UPDATE collections SET household_id = ?, shared_by = ?, format_version = MAX(format_version, ?)
         WHERE id = ?`,
      ).bind(member.householdId, member.id, SHARED_FORMAT_VERSION, id),
      env.DB.prepare(
        `INSERT INTO memberships (account_id, collection_id, role)
         SELECT account_id, ?1, role FROM household_members WHERE household_id = ?2 AND left_day IS NULL
         ON CONFLICT (account_id, collection_id) DO UPDATE SET role = excluded.role`,
      ).bind(id, member.householdId),
    ],
  );
  return refusal ?? done();
}

/** DELETE /v1/household/gardens/{id}: the owner keeps the garden, and everyone else gets a copy. */
export async function stopSharing(request: Request, env: Env, id: string): Promise<Response> {
  const writer = await memberWriter(request, env);
  if (writer instanceof Response) return writer;
  const gardenId = id.toLowerCase();
  let householdId = "";
  let others: string[] = [];

  const refusal = await transact(
    env.DB,
    async () => {
      const garden = await findGarden(env.DB, writer.accountId, gardenId);
      if (!garden) return notFound();
      if (writer.member.role !== "owner") return ownerOnly();
      // A repeat: it's hers alone already.
      if (garden.householdId !== writer.member.householdId) return done();
      householdId = garden.householdId;
      const { results } = await env.DB.prepare(
        "SELECT account_id AS id FROM memberships WHERE collection_id = ? AND account_id <> ? AND role <> 'released'",
      )
        .bind(gardenId, writer.accountId)
        .all<{ id: string }>();
      others = results.map((row) => row.id);
      return null;
    },
    () => [
      stillMember(env.DB, writer, true),
      guard(
        env.DB,
        `EXISTS (SELECT 1 FROM collections WHERE id = ?1 AND household_id = ?2)
         AND (SELECT COUNT(*) FROM memberships WHERE collection_id = ?1 AND role <> 'released')
           = json_array_length(?3)
         AND NOT EXISTS (SELECT 1 FROM memberships WHERE collection_id = ?1 AND role <> 'released'
           AND account_id NOT IN (SELECT value FROM json_each(?3)))`,
        gardenId,
        householdId,
        JSON.stringify([writer.accountId, ...others]),
      ),
      ...freezeCopies(env.DB, [gardenId], others),
      env.DB.prepare("DELETE FROM memberships WHERE collection_id = ? AND account_id <> ?").bind(
        gardenId,
        writer.accountId,
      ),
      env.DB.prepare("UPDATE collections SET household_id = NULL, shared_by = NULL WHERE id = ?").bind(gardenId),
    ],
  );
  return refusal ?? done();
}
