import { activateAccount, deleteAccount, getAccount } from "./accounts.ts";
import { cleanUp } from "./cleanup.ts";
import { createCollection, getRecords, releaseCopy } from "./collections.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import {
  changeOwner,
  endHousehold,
  getHousehold,
  renameMember,
  startHousehold,
} from "./households.ts";
import { notFound, unavailable } from "./http.ts";
import { cancelInvitation, createInvitation, joinHousehold, previewInvitation } from "./invitations.ts";
import { removeMember } from "./members.ts";
import { saveChanges } from "./records.ts";
import { shareGarden, stopSharing } from "./shared-gardens.ts";
import { handleTiming } from "./timing.ts";
import { handleUsagePage } from "./usage-page.ts";

/** The website, whose page for deleting an account reads and deletes it from the browser. */
const SITE = "https://heirloomgarden.app";

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const { hostname, pathname } = new URL(request.url);
    // The usage address serves only the usage page, and no other address serves it.
    if (env.USAGE_HOST && hostname === env.USAGE_HOST) return handleUsagePage(request, env);
    if (request.method === "POST" && pathname === "/v1/timing") return handleTiming(request, env);
    try {
      return await handleAccounts(request, env, pathname);
    } catch (error) {
      // The kind of failure only. The database's message can quote what was being saved.
      console.error("Request failed:", error instanceof Error ? error.name : "unknown");
      return unavailable();
    }
  },

  async scheduled(_controller: ScheduledController, env: Env): Promise<void> {
    await cleanUp(env.DB, today());
  },
};

type Handler = (request: Request, env: Env, id: string) => Promise<Response>;

/** The account and household requests. A path's one capture is passed to its handler. */
const ROUTES: [method: string, path: RegExp, handler: Handler][] = [
  ["POST", /^\/v1\/account\/activate$/, activateAccount],
  ["POST", /^\/v1\/collections$/, createCollection],
  ["DELETE", /^\/v1\/collections\/([^/]+)$/, releaseCopy],
  ["GET", /^\/v1\/collections\/([^/]+)\/records$/, getRecords],
  ["POST", /^\/v1\/changes$/, saveChanges],
  ["GET", /^\/v1\/household$/, getHousehold],
  ["POST", /^\/v1\/household$/, startHousehold],
  ["DELETE", /^\/v1\/household$/, endHousehold],
  ["PATCH", /^\/v1\/household\/me$/, renameMember],
  ["POST", /^\/v1\/household\/owner$/, changeOwner],
  ["DELETE", /^\/v1\/household\/members\/([^/]+)$/, removeMember],
  ["POST", /^\/v1\/household\/gardens$/, shareGarden],
  ["DELETE", /^\/v1\/household\/gardens\/([^/]+)$/, stopSharing],
  ["POST", /^\/v1\/household\/invitations$/, createInvitation],
  ["DELETE", /^\/v1\/household\/invitations\/([^/]+)$/, cancelInvitation],
  ["POST", /^\/v1\/invitations\/preview$/, previewInvitation],
  ["POST", /^\/v1\/invitations\/join$/, joinHousehold],
];

async function handleAccounts(request: Request, env: Env, pathname: string): Promise<Response> {
  if (pathname === "/v1/account") return handleAccount(request, env);
  for (const [method, path, handler] of ROUTES) {
    const match = request.method === method ? path.exec(pathname) : null;
    if (match) return handler(request, env, match[1] ?? "");
  }
  return notFound();
}

/** /v1/account, the only address the website may call. */
async function handleAccount(request: Request, env: Env): Promise<Response> {
  const fromSite = request.headers.get("Origin") === SITE;
  let response: Response;
  if (request.method === "GET") response = await getAccount(request, env);
  else if (request.method === "DELETE") response = await deleteAccount(request, env);
  else if (request.method === "OPTIONS" && fromSite) {
    response = new Response(null, {
      status: 204,
      headers: { "Access-Control-Allow-Methods": "GET, DELETE", "Access-Control-Allow-Headers": "Authorization" },
    });
  } else return notFound();
  if (fromSite) response.headers.set("Access-Control-Allow-Origin", SITE);
  response.headers.set("Vary", "Origin");
  return response;
}
