import { cleanUp } from "./cleanup.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { handleTiming } from "./timing.ts";
import { handleUsagePage } from "./usage-page.ts";

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const { hostname, pathname } = new URL(request.url);
    // The usage address serves only the usage page, and no other address serves it.
    if (env.USAGE_HOST && hostname === env.USAGE_HOST) return handleUsagePage(request, env);
    if (request.method === "POST" && pathname === "/v1/timing") return handleTiming(request, env);
    return Response.json({ error: "not_found" }, { status: 404 });
  },

  async scheduled(_controller: ScheduledController, env: Env): Promise<void> {
    await cleanUp(env.DB, today());
  },
};
