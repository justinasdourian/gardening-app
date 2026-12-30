export const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export function failure(status: number, code: string, details: object = {}): Response {
  return Response.json({ error: code, ...details }, { status });
}

export const badRequest = () => failure(400, "bad_request");
export const notFound = () => failure(404, "not_found");
export const tooLarge = () => failure(413, "too_large");
export const unavailable = () => failure(503, "unavailable");

/** Returns null unless the text is a JSON object. */
export function parseObject(text: string): Record<string, unknown> | null {
  try {
    const json: unknown = JSON.parse(text);
    return isObject(json) ? json : null;
  } catch {
    return null;
  }
}

export function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

/** The phone's ID in lowercase, or null when the header is missing or isn't a UUID. */
export function phoneId(request: Request): string | null {
  const id = request.headers.get("Phone-Id");
  return id && UUID.test(id) ? id.toLowerCase() : null;
}
