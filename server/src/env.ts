export interface Env {
  DB: D1Database;
  CONNECTION_LIMIT: RateLimit;
  ACCOUNT_LIMIT: RateLimit;
  /** Whose sign-in tokens are accepted. While it's empty, accounts are unavailable. */
  FIREBASE_PROJECT_ID: string;
  PERSON_DAILY_LIMIT_USD: string;
  ALL_DAILY_LIMIT_USD: string;
  /** The hostname that serves the usage page, or empty when this copy has none. */
  USAGE_HOST: string;
  /** Secrets. Each is missing until it's added in Cloudflare. */
  ANTHROPIC_API_KEY?: string;
  /** Signs invitation links. scripts/deploy.mjs makes it once; replacing it breaks every open invitation. */
  INVITE_SECRET?: string;
  ACCESS_TEAM?: string;
  ACCESS_AUDIENCE?: string;
}
