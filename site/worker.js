// Cloudflare's static files ignore Range requests, and Safari won't play a video without them.
// This answers them for the trailer. Every other request goes straight to the static files.
export default {
  async fetch(request, env) {
    const asked = /^bytes=(\d*)-(\d*)$/.exec(request.headers.get("Range") ?? "");
    if (!asked || !(asked[1] || asked[2]) || request.method !== "GET") return env.ASSETS.fetch(request);

    const whole = await env.ASSETS.fetch(new Request(request.url));
    if (whole.status !== 200) return whole;

    const bytes = await whole.arrayBuffer();
    const size = bytes.byteLength;
    const [, first, last] = asked;
    const start = first ? Number(first) : Math.max(size - Number(last), 0);
    const end = first && last ? Math.min(Number(last), size - 1) : size - 1;
    const headers = new Headers(whole.headers);
    headers.set("Accept-Ranges", "bytes");
    if (start > end) {
      headers.set("Content-Range", `bytes */${size}`);
      return new Response(null, { status: 416, headers });
    }
    headers.set("Content-Range", `bytes ${start}-${end}/${size}`);
    return new Response(bytes.slice(start, end + 1), { status: 206, headers });
  },
};
