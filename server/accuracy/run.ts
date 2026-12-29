// Asks Claude about every case the way the live server does, scores the answers against the bar and writes
// accuracy/results.csv. It costs a few cents, so it runs only when someone starts it (see server/README.md).
// The key comes from ANTHROPIC_API_KEY and is never printed.
import { writeFileSync } from "node:fs";
import { askClaude, type Reply } from "../src/claude.ts";
import { PROMPT_VERSION } from "../src/prompt.ts";
import { costNanoUsd, NANO_USD_PER_USD } from "../src/usage.ts";
import { casesFor, ZONES } from "./cases.ts";
import { mark, type Run, score } from "./score.ts";

const REPEATS = 3;
const AT_ONCE = 4;

const apiKey = process.env.ANTHROPIC_API_KEY;
if (!apiKey) throw new Error("Set ANTHROPIC_API_KEY");

const jobs = ZONES.flatMap((zone) =>
  Array.from({ length: REPEATS }, () => casesFor(zone).map((each) => ({ zone, case: each }))).flat(),
);

interface Result extends Run {
  milliseconds: number;
  reply: Reply | null;
  error: string;
}

async function ask(job: (typeof jobs)[number]): Promise<Result> {
  const { crop, variety, sowing } = job.case;
  const started = Date.now();
  let reply: Reply | null = null;
  let error = "";
  try {
    reply = await askClaude(apiKey!, { crop, variety, sowing, zone: job.zone });
    if (!reply.answer) error = "rejected";
  } catch (failure) {
    error = failure instanceof Error ? failure.name : "unknown";
  }
  return { ...job, answer: reply?.answer ?? null, reply, error, milliseconds: Date.now() - started };
}

// Stop at once if the key or request is wrong.
const first = await ask(jobs[0]!);
if (!first.reply) throw new Error(`The first request failed: ${first.error}`);

const results: Result[] = [first];
let next = 1;
await Promise.all(
  Array.from({ length: AT_ONCE }, async () => {
    while (next < jobs.length) results.push(await ask(jobs[next++]!));
  }),
);

const columns = "zone,crop,variety,sowing,isCrop,harvest,thin,fertilizeStart,fertilizeEvery,ms,tokensIn,tokensOut,error";
const rows = results.map(({ zone, case: asked, answer, reply, error, milliseconds }) => {
  const timing = answer?.isCrop ? answer.timing : null;
  return [
    zone,
    asked.crop,
    asked.variety,
    asked.sowing,
    answer?.isCrop,
    timing?.daysToHarvest,
    timing?.thinAtDays,
    timing?.fertilizeStartDays,
    timing?.fertilizeEveryDays,
    milliseconds,
    reply?.tokens.input,
    reply?.tokens.output,
    error,
  ]
    .map((value) => value ?? "")
    .join(",");
});
writeFileSync(new URL("results.csv", import.meta.url), `${columns}\n${rows.join("\n")}\n`);

const { lines, misses, passed } = score(results.flatMap(mark), ZONES);
const times = results.map((result) => result.milliseconds).sort((a, b) => a - b);
const cost = results.reduce((sum, r) => sum + (r.reply ? costNanoUsd(r.reply.tokens) : 0), 0) / NANO_USD_PER_USD;
const failed = results.filter((result) => result.error).map((result) => result.error);
const summary = [
  `prompt version ${PROMPT_VERSION}: ${passed ? "PASSED" : "MISSED THE BAR"}`,
  ...lines,
  `requests: ${results.length}, failed or rejected: ${failed.length} ${[...new Set(failed)].join(" ")}`,
  `cost: $${cost.toFixed(4)} total, $${(cost / results.length).toFixed(6)} each`,
  `time: median ${times[Math.floor(times.length / 2)]} ms, 90th percentile ${times[Math.floor(times.length * 0.9)]} ms`,
];

annotate("Accuracy", summary);
if (misses.length) annotate("Misses", misses);
process.exitCode = passed ? 0 : 1;

/** Prints the lines, and in GitHub Actions also attaches them to the run, in pieces small enough to keep whole. */
function annotate(title: string, text: string[]) {
  console.log(`\n== ${title}\n${text.join("\n")}`);
  if (!process.env.GITHUB_ACTIONS) return;
  const pieces = [""];
  for (const line of text) {
    if (pieces.at(-1)!.length + line.length > 3_500) pieces.push("");
    pieces[pieces.length - 1] += `${line.replaceAll("%", "%25")}%0A`;
  }
  pieces.forEach((piece, i) => console.log(`::notice title=${title} ${i + 1}::${piece}`));
}
