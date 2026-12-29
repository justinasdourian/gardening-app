import { activateAccount, deleteAccount, getAccount } from "./accounts.ts";
import { cleanUp } from "./cleanup.ts";
import { createCollection, getRecords } from "./collections.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { notFound, unavailable } from "./http.ts";
import { saveChanges } from "./records.ts";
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

async function handleAccounts(request: Request, env: Env, pathname: string): Promise<Response> {
  const { method } = request;
  if (pathname === "/v1/account") return handleAccount(request, env);
  if (method === "POST" && pathname === "/v1/account/activate") return activateAccount(request, env);
  if (method === "POST" && pathname === "/v1/collections") return createCollection(request, env);
  if (method === "POST" && pathname === "/v1/changes") return saveChanges(request, env);
  const records = /^\/v1\/collections\/([^/]+)\/records$/.exec(pathname);
  if (method === "GET" && records?.[1]) return getRecords(request, env, records[1]);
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
