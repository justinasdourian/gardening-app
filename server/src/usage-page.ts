import { hasAccessPass } from "./access.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { monthUsage, type PersonUsage } from "./usage-report.ts";

const HEADINGS = ["Account", "ID", "Suggestions", "Cost this month (USD)", "Cost to date (USD)", "Saved records", "Last active"];

/** The private page at usage.heirloomgarden.app, and its spreadsheet download. */
export async function handleUsagePage(request: Request, env: Env): Promise<Response> {
  if (!(await hasAccessPass(request, env))) return new Response("Not allowed", { status: 403 });
  const url = new URL(request.url);
  if (request.method !== "GET" || (url.pathname !== "/" && url.pathname !== "/usage.csv")) {
    return new Response("Not found", { status: 404 });
  }
  const chosen = url.searchParams.get("month") ?? "";
  const month = /^\d{4}-(0[1-9]|1[0-2])$/.test(chosen) ? chosen : today().slice(0, 7);
  const people = await monthUsage(env.DB, month);
  const headers = { "Cache-Control": "no-store", "X-Content-Type-Options": "nosniff" };

  if (url.pathname === "/usage.csv") {
    const rows = [HEADINGS, ...people.map(cells)].map((row) => row.map(csvCell).join(",")).join("\r\n");
    return new Response(`${rows}\r\n`, {
      headers: {
        ...headers,
        "Content-Type": "text/csv; charset=utf-8",
        "Content-Disposition": `attachment; filename="heirloom-usage-${month}.csv"`,
      },
    });
  }
  return new Response(page(month, people), { headers: { ...headers, "Content-Type": "text/html; charset=utf-8" } });
}

/** A Firebase ID isn't ours: quoted when it could break a row, and never read as a formula. */
function csvCell(value: string): string {
  const safe = /^[=+\-@\t\r]/.test(value) ? `'${value}` : value;
  return safe !== value || /[",\r\n]/.test(value) ? `"${safe.replaceAll('"', '""')}"` : value;
}

function escapeHtml(value: string): string {
  return value.replace(/[&<>"']/g, (character) => `&#${character.charCodeAt(0)};`);
}

function cells(person: PersonUsage): string[] {
  const account = { phone: "No account", none: "Older usage, no ID" }[person.kind] ?? "Account";
  return [
    account,
    person.personId,
    String(person.suggestions),
    person.costUsd.toFixed(4),
    person.costToDateUsd.toFixed(4),
    String(person.savedRecords),
    person.lastActiveDay,
  ];
}

function page(month: string, people: PersonUsage[]): string {
  const named = people.filter((person) => person.kind !== "none");
  const suggestions = people.reduce((sum, person) => sum + person.suggestions, 0);
  const cost = people.reduce((sum, person) => sum + person.costUsd, 0);
  const average = named.length ? named.reduce((sum, person) => sum + person.costUsd, 0) / named.length : 0;
  const row = (values: string[], tag: string) => `<tr>${values.map((v) => `<${tag}>${escapeHtml(v)}</${tag}>`).join("")}</tr>`;

  return `<!doctype html>
<html lang="en">
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex">
<title>Heirloom usage, ${month}</title>
<style>
body { font: 15px/1.5 system-ui, sans-serif; margin: 24px; color: #222; }
table { border-collapse: collapse; margin-top: 16px; }
th, td { text-align: left; padding: 6px 16px 6px 0; border-bottom: 1px solid #ddd; }
.scroll { overflow-x: auto; }
</style>
<h1>Heirloom usage</h1>
<form><label>Month <input type="month" name="month" value="${month}"></label> <button>Show</button></form>
<p>${named.length} people · ${suggestions} suggestions · $${cost.toFixed(4)} total · $${average.toFixed(4)} average per person</p>
<p><a href="/usage.csv?month=${month}">Download spreadsheet</a></p>
<div class="scroll">
<table>${row(HEADINGS, "th")}${people.map((person) => row(cells(person), "td")).join("")}</table>
</div>
${people.length ? "" : "<p>No usage this month.</p>"}
</html>`;
}
