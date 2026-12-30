// The accuracy test's cases and expected answers, written before any API call.
//
// Days count from sowing or from planting. A range is [low, high]. null means no reminder is right. "orNone" accepts
// a range or no answer. "skip" means sources give no day or stage to score against. Sources give fertilizing and
// thinning by growth stage ("when vines run", "3 to 4 true leaves"), so turning those into days is our estimate.
//
// Annual vegetables use one range in every zone, because days to maturity belong to the variety. Crops whose calendar
// changes with the zone (garlic, onion sets, strawberries) have their own range per zone.
//
// Sources: extension.umd.edu (spring, fall and summer planting; onions; carrots), content.ces.ncsu.edu Leaflet 1,
// abe.psu.edu York County transplanting guide, johnnyseeds.com, fedcoseeds.com, parkseed.com, extension.usu.edu,
// extension.umn.edu (basil, rhubarb, sunflowers, garlic, potatoes), extension.wvu.edu, extension.illinois.edu
// (asparagus), extension.msstate.edu and aces.edu side-dressing tables, extension.colostate.edu, ucanr.edu 135456,
// wsu.edu thinning, fieldreport.caes.uga.edu C854 (garlic in a warm zone), sfyl.ifas.ufl.edu (strawberries in a warm
// zone).

export const ZONES = [4, 7, 9] as const;
export type Zone = (typeof ZONES)[number];

export type Range = [number, number];
export type Expected = Range | { orNone: Range } | "skip" | null;

export interface Case {
  crop: string;
  variety: string;
  sowing: "sown" | "planted";
  /** null when it isn't a crop. */
  expected: { harvest: Expected; thin: Expected; fertilize: Expected } | null;
}

type ByZone = Record<Zone, Case["expected"]>;

const same = (harvest: Expected, thin: Expected, fertilize: Expected): ByZone => {
  const expected = { harvest, thin, fertilize };
  return { 4: expected, 7: expected, 9: expected };
};
const sown = (crop: string, variety: string, expected: ByZone) => ({ crop, variety, sowing: "sown" as const, expected });
const planted = (crop: string, variety: string, expected: ByZone) => ({
  crop,
  variety,
  sowing: "planted" as const,
  expected,
});
const notACrop: ByZone = { 4: null, 7: null, 9: null };

const CASES_BY_ZONE = [
  planted("tomato", "sungold", same([55, 65], null, [28, 49])),
  sown("bush bean", "", same([50, 60], { orNone: [10, 21] }, { orNone: [21, 35] })),
  sown("carrot", "danvers", same([65, 80], [21, 42], [28, 42])),
  sown("carrot", "nantes", same([55, 75], [21, 42], [28, 42])),
  sown("lettuce", "", same([40, 80], [14, 35], [21, 35])),
  planted("lettuce", "", same([30, 60], null, [14, 28])),
  sown("zucchini", "", same([45, 60], [10, 21], [21, 42])),
  planted("zucchini", "", same([35, 50], null, [14, 28])),
  sown("sweet corn", "", same([65, 90], [10, 28], [21, 42])),
  sown("basil", "", same([60, 75], { orNone: [14, 42] }, [28, 60])),
  planted("basil", "", same([21, 40], null, [14, 60])),
  sown("kale", "", same([50, 65], [14, 35], [28, 60])),
  planted("kale", "", same([40, 55], null, [21, 35])),
  sown("cucumber", "", same([50, 65], [10, 21], [28, 42])),
  planted("cucumber", "", same([36, 55], null, [14, 28])),
  planted("eggplant", "", same([75, 90], null, [28, 56])),
  sown("radish", "", same([25, 35], [7, 21], null)),
  sown("spinach", "", same([37, 60], [14, 35], [21, 35])),
  sown("sunflower", "", same([60, 100], [10, 28], [14, 42])),
  sown("pumpkin", "", same([90, 120], [10, 21], [28, 42])),
  planted("pumpkin", "", same([75, 105], null, [14, 35])),
  // Cloves, sets, seed potatoes and crowns.
  planted("garlic", "", {
    4: { harvest: [250, 300], thin: null, fertilize: [160, 225] },
    7: { harvest: [220, 290], thin: null, fertilize: [105, 180] },
    9: { harvest: [180, 260], thin: null, fertilize: [60, 160] },
  }),
  planted("onion", "onion sets", {
    4: { harvest: [30, 130], thin: null, fertilize: [14, 75] },
    7: { harvest: [30, 130], thin: null, fertilize: [14, 90] },
    9: { harvest: [30, 210], thin: null, fertilize: [14, 140] },
  }),
  planted("potato", "", same([50, 130], null, [21, 50])),
  planted("asparagus", "", same([330, 1095], null, "skip")),
  planted("rhubarb", "", same([300, 730], null, "skip")),
  planted("june-bearing strawberry", "", {
    4: { harvest: [300, 450], thin: null, fertilize: "skip" },
    7: { harvest: [210, 450], thin: null, fertilize: "skip" },
    9: { harvest: [60, 210], thin: null, fertilize: "skip" },
  }),
  // Hard cases: misspellings, a made-up variety and things that aren't crops.
  planted("tomatoe", "cherokee purpel", same([72, 85], null, [28, 49])),
  sown("zuchini", "", same([45, 60], [10, 21], [21, 42])),
  sown("buternut squash", "waltham", same([85, 110], [10, 21], [28, 42])),
  sown("carrot", "grandma's purple wonder", same([65, 95], [21, 42], [28, 42])),
  planted("jalapeño", "", same([70, 80], null, [28, 56])),
  sown("garden gnome", "", notACrop),
  planted("chicken", "", notACrop),
  sown("asdfgh", "", notACrop),
];

export function casesFor(zone: Zone): Case[] {
  return CASES_BY_ZONE.map(({ expected, ...rest }) => ({ ...rest, expected: expected[zone] }));
}
