import { createRemoteJWKSet, errors, jwtVerify } from "jose";
import type { Env } from "./env.ts";
import { failure, unavailable } from "./http.ts";

const KEYS_URL = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
const keys = createRemoteJWKSet(new URL(KEYS_URL));

export interface SignIn {
  firebaseId: string;
  /** When she last signed in with Google, in seconds since 1970. Renewing a token doesn't change it. */
  signedInAt: number;
}

/** Who the request's Firebase token belongs to, or the response that refuses it. */
export async function signIn(request: Request, env: Env): Promise<SignIn | Response> {
  const project = env.FIREBASE_PROJECT_ID;
  if (!project) return unavailable();
  const token = /^Bearer (.+)$/.exec(request.headers.get("Authorization") ?? "")?.[1];
  if (!token) return signInRequired();
  try {
    const { payload } = await jwtVerify(token, keys, {
      issuer: `https://securetoken.google.com/${project}`,
      audience: project,
      algorithms: ["RS256"],
      requiredClaims: ["exp", "sub", "auth_time"],
    });
    const { sub, auth_time: signedInAt } = payload;
    if (!sub || typeof signedInAt !== "number") return signInRequired();
    return { firebaseId: sub, signedInAt };
  } catch (error) {
    // A token we couldn't check, because Google's keys didn't load, isn't a bad token.
    return isBadToken(error) ? signInRequired() : unavailable();
  }
}

/** [signIn], then the limit on how often one account may ask. */
export async function signInWithinLimit(request: Request, env: Env): Promise<SignIn | Response> {
  const who = await signIn(request, env);
  if (who instanceof Response) return who;
  const { success } = await env.ACCOUNT_LIMIT.limit({ key: who.firebaseId });
  return success ? who : failure(429, "too_many_requests");
}

function signInRequired(): Response {
  return failure(401, "sign_in_required");
}

function isBadToken(error: unknown): boolean {
  return (
    error instanceof errors.JOSEError &&
    !(error instanceof errors.JWKSTimeout) &&
    !(error instanceof errors.JWKSInvalid) &&
    error.code !== "ERR_JOSE_GENERIC"
  );
}
