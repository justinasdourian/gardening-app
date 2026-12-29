// Publishes the server: finds or creates its D1 database, fills the ID into wrangler.jsonc, applies migrations and
// deploys. `node scripts/deploy.mjs test` publishes the test copy, `production` the live one. Run by
// .github/workflows/server.yml, which has the Cloudflare token.
import { execFileSync } from "node:child_process";
import { randomBytes } from "node:crypto";
import { readFileSync, writeFileSync } from "node:fs";

const targets = {
  test: { env: "", database: "heirloom-api-dev", placeholder: "TEST_DATABASE_ID" },
  production: { env: "production", database: "heirloom-api", placeholder: "LIVE_DATABASE_ID" },
};
const target = targets[process.argv[2]];
if (!target) throw new Error("Say which copy to deploy: test or production");

const wrangler = (args, options = {}) =>
  execFileSync("npx", ["wrangler", ...args], { encoding: "utf8", stdio: ["ignore", "pipe", "inherit"], ...options });
const findId = () => JSON.parse(wrangler(["d1", "list", "--json"])).find((db) => db.name === target.database)?.uuid;

let id = findId();
if (!id) {
  wrangler(["d1", "create", target.database], { stdio: "inherit" });
  id = findId();
}
if (!id) throw new Error(`Couldn't find or create the ${target.database} database`);

const config = readFileSync("wrangler.jsonc", "utf8");
writeFileSync("wrangler.jsonc", config.replace(target.placeholder, id));

wrangler(["d1", "migrations", "apply", "DB", "--remote", `--env=${target.env}`], { stdio: "inherit" });
wrangler(["deploy", `--env=${target.env}`], { stdio: "inherit" });

// Invitation links are signed with this. It's made once, because replacing it breaks every open invitation.
const secrets = JSON.parse(wrangler(["secret", "list", "--format=json", `--env=${target.env}`]));
if (!secrets.some((secret) => secret.name === "INVITE_SECRET")) {
  const input = randomBytes(32).toString("base64url");
  wrangler(["secret", "put", "INVITE_SECRET", `--env=${target.env}`], { input, stdio: ["pipe", "inherit", "inherit"] });
}
