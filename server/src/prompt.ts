import type { Question, Sowing } from "./question.ts";

export const MODEL = "claude-haiku-5-5";
export const EFFORT = "medium";
/** Raise this with any change to the prompt, model or effort, so old saved answers aren't used. */
export const PROMPT_VERSION = 1;

const DAYS = { anyOf: [{ type: "integer" }, { type: "null" }] };
const DAY_FIELDS = ["daysToHarvest", "thinAtDays", "fertilizeStartDays", "fertilizeEveryDays"];
export const SCHEMA = {
  type: "object",
  properties: { isCrop: { type: "boolean" }, ...Object.fromEntries(DAY_FIELDS.map((field) => [field, DAYS])) },
  required: ["isCrop", ...DAY_FIELDS],
  additionalProperties: false,
};

const STARTED: Record<Sowing, string> = { sown: "sown in the ground", planted: "planted" };

export function buildPrompt({ crop, variety, sowing, zone }: Question): string {
  return `You help a home vegetable gardener in USDA hardiness zone ${zone} plan care for one crop. Answer with typical values for that crop and variety in that zone.

How she started it is one of:
- "sown in the ground": seed sown where it will grow
- "planted": set in the ground already started, such as a seedling, a young plant, a garlic clove, an onion set, a seed potato or a crown

Count all days from the day she sowed the seed, or from the day she planted it, and assume she did that at the usual time of year for this crop in her zone. A seedling or young plant already has weeks of growth, so count only the days left once it's in the ground.

Fields:
- isCrop: true if this is a plant people grow in a garden, allowing for misspellings. If it isn't, answer false and null for everything else. If you don't know the variety, answer for the crop.
- thinAtDays: days until seedlings should be thinned. null if it was planted or the crop isn't thinned.
- fertilizeStartDays: days until the first side-dressing with fertilizer after planting. null if the crop usually needs none.
- fertilizeEveryDays: days between side-dressings after that. null if it needs none or only one.
- daysToHarvest: days until the first harvest is usually ready. For a perennial, count to the first season it should be picked.

Crop: ${crop}
Variety: ${variety || "none specified"}
How she started it: ${STARTED[sowing]}`;
}
