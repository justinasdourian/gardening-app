import { createRemoteJWKSet, jwtVerify } from "jose";
import type { Env } from "./env.ts";

const keySets = new Map<string, ReturnType<typeof createRemoteJWKSet>>();

/**
 * Whether Cloudflare Access signed this request for our application. The Worker checks for itself, so a mistake in the
 * Access setup can't expose the page.
 */
export async function hasAccessPass(request: Request, env: Env): Promise<boolean> {
  const pass = request.headers.get("Cf-Access-Jwt-Assertion");
  const team = teamName(env.ACCESS_TEAM ?? "");
  if (!pass || !team || !env.ACCESS_AUDIENCE) return false;

  const issuer = `https://${team}.cloudflareaccess.com`;
  let keys = keySets.get(issuer);
  if (!keys) {
    keys = createRemoteJWKSet(new URL(`${issuer}/cdn-cgi/access/certs`));
    keySets.set(issuer, keys);
  }
  try {
    await jwtVerify(pass, keys, { issuer, audience: env.ACCESS_AUDIENCE.trim(), algorithms: ["RS256"] });
    return true;
  } catch {
    return false;
  }
}

/** Accepts the team name alone or the whole team domain, since the dashboard shows both. */
function teamName(value: string): string {
  return value.trim().replace(/^https:\/\//, "").replace(/\/+$/, "").replace(/\.cloudflareaccess\.com$/, "");
}
