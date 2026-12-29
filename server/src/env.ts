export interface Env {
  DB: D1Database;
  CONNECTION_LIMIT: RateLimit;
  PERSON_DAILY_LIMIT_USD: string;
  ALL_DAILY_LIMIT_USD: string;
  /** The hostname that serves the usage page, or empty when this copy has none. */
  USAGE_HOST: string;
  /** Secrets. Each is missing until it's added in Cloudflare. */
  ANTHROPIC_API_KEY?: string;
  ACCESS_TEAM?: string;
  ACCESS_AUDIENCE?: string;
}
