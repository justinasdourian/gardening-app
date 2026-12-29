import { exportJWK, generateKeyPair, SignJWT, type JWTPayload } from "jose";
import { vi } from "vitest";
import type { Env } from "../src/env.ts";
import worker from "../src/index.ts";
import { claudeReply, PHONE, testEnv, TIMING } from "./helpers.ts";

export const PROJECT = "heirloom-test";
export const HER = "firebase-her";
export const SOMEONE = "firebase-someone-else";
export const GARDEN = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";
export const SEEDS = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb";

const pair = await generateKeyPair("RS256");
const publicKeys = { keys: [{ ...(await exportJWK(pair.publicKey)), kid: "test", alg: "RS256" }] };

export const accountEnv = (changes: Partial<Env> = {}) => testEnv({ FIREBASE_PROJECT_ID: PROJECT, INVITE_SECRET: "test-invite-secret", ...changes });

/** Replaces the network: Google's keys are this file's test key, and Claude is faked. */
export function fakeNetwork() {
  return vi.spyOn(globalThis, "fetch").mockImplementation(async (input) => {
    const url = input instanceof Request ? input.url : String(input);
    return url.includes("googleapis.com") ? Response.json(publicKeys) : claudeReply({ isCrop: true, ...TIMING });
  });
}

export interface TokenChanges {
  issuer?: string;
  audience?: string;
  expires?: string;
  signedIn?: number;
  claims?: JWTPayload;
}

export function token(subject = HER, changes: TokenChanges = {}): Promise<string> {
  const signedIn = changes.signedIn ?? Math.floor(Date.now() / 1000);
  return new SignJWT({ auth_time: signedIn, ...changes.claims })
    .setProtectedHeader({ alg: "RS256", kid: "test" })
    .setSubject(subject)
    .setIssuer(changes.issuer ?? `https://securetoken.google.com/${PROJECT}`)
    .setAudience(changes.audience ?? PROJECT)
    .setExpirationTime(changes.expires ?? "1h")
    .sign(pair.privateKey);
}

export interface Call {
  as?: string | null;
  phone?: string | null;
  body?: unknown;
  env?: Env;
  headers?: Record<string, string>;
}

/** A request to the api address, signed in as [HER] on [PHONE] unless said otherwise. */
export async function call(method: string, path: string, options: Call = {}): Promise<Response> {
  const { as = HER, phone = PHONE, body, env = accountEnv() } = options;
  const headers: Record<string, string> = { ...options.headers };
  if (as !== null) headers.Authorization ??= `Bearer ${await token(as)}`;
  if (phone !== null) headers["Phone-Id"] = phone;
  const text = body === undefined || typeof body === "string" ? body : JSON.stringify(body);
  return worker.fetch(new Request(`https://api.heirloomgarden.app${path}`, { method, headers, body: text }), env);
}

export function record(id: string, contents: object | null, base = 0, kind = "bed") {
  return { id, kind, base, contents };
}

export function save(records: object[], options: Call & { isComplete?: boolean; collection?: string } = {}) {
  const { isComplete = false, collection = GARDEN } = options;
  const body = { collections: [{ id: collection, formatVersion: 1, isComplete, records }] };
  return call("POST", "/v1/changes", { ...options, body });
}

export function activate(options: Call & { model?: string } = {}) {
  return call("POST", "/v1/account/activate", { ...options, body: { model: options.model ?? "Pixel 9" } });
}

export function start(id = GARDEN, kind = "garden", options: Call = {}) {
  return call("POST", "/v1/collections", { ...options, body: { id, kind, formatVersion: 1 } });
}

/** An account with a garden that's ready and holds one bed. */
export async function gardenWithOneBed(options: Call = {}): Promise<void> {
  await activate(options);
  await start(GARDEN, "garden", options);
  await save([record("bed-1", { name: "A" })], { ...options, isComplete: true });
}

export async function count(table: string, where = "1"): Promise<number> {
  const sql = `SELECT COUNT(*) AS n FROM ${table} WHERE ${where}`;
  return (await testEnv().DB.prepare(sql).first<number>("n")) ?? 0;
}
