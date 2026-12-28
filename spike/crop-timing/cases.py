"""The accuracy test's cases and expected answers, written before any API call.

Days count from sowing, or from planting for a bought transplant. A range is (low, high).
None = no reminder is right. A tuple ending in "or none" accepts a range or no answer.
SKIP = sources give no day or stage to score against. Indoor starts add the weeks indoors to the
days from transplanting. Sources give fertilizing and thinning by growth stage ("when vines run",
"3 to 4 true leaves"), so turning those into days is our estimate, not the source's.
"""

SKIP = "skip"
OR_NONE = "or none"
G, I, T = "sown in the ground", "started indoors", "bought transplant"

SOURCES = {
    "umd": "extension.umd.edu: vegetables for spring, fall and summer planting (PDF); garlic; carrots; strawberries",
    "ncsu": "ces.ncsu.edu Leaflet 1, days from seed or from setting transplants",
    "psu": "abe.psu.edu York County transplanting guide: weeks indoors, days to maturity",
    "johnnys": "johnnyseeds.com: Sun Gold 57 days, Brandywine 78 (from transplant), Genovese basil 68 (from seed)",
    "fedco": "fedcoseeds.com carrots: Danvers 75 days, Nantes types 55 to 75; thin at 3 in",
    "park": "parkseed.com Waltham Butternut: 105 days direct sown",
    "usu": "extension.usu.edu in-the-garden pages: basil, kale, cucumber, squash, lettuce, spinach, garlic",
    "umn": "extension.umn.edu: basil, rhubarb, sunflowers",
    "wvu": "extension.wvu.edu sunflowers: 85 to 95 days; feed at second set of leaves",
    "ndsu": "ag.ndsu.edu Grow a bouquet in 60 days (title only)",
    "illinois": "extension.illinois.edu asparagus: small harvest the year after planting crowns",
    "msstate": "extension.msstate.edu side-dressing table by crop",
    "aces": "aces.edu side-dressing table by crop (agrees with msstate)",
    "csu": "extension.colostate.edu nitrogen by crop",
    "ucanr": "ucanr.edu node 135456: thin at the second or third true leaf",
    "wsu": "wsu.edu thinning PDF: from the first true leaf, over 3 to 5 weeks; bush beans need none",
}

# crop, variety, method, harvest, thin, first fertilizing, sources
CASES = [
    ("tomato", "Sungold", I, (92, 121), (10, 28), (63, 105), "johnnys psu msstate ucanr"),
    ("tomato", "Sungold", T, (55, 65), None, (28, 49), "johnnys msstate"),
    ("tomato", "Brandywine", I, (113, 134), (10, 28), (63, 105), "johnnys psu msstate ucanr"),
    ("bush bean", "", G, (50, 60), (10, 21, OR_NONE), (21, 35, OR_NONE), "umd ncsu wsu msstate csu"),
    ("carrot", "Danvers", G, (65, 80), (21, 42), (28, 42), "fedco umd msstate csu"),
    ("carrot", "Nantes", G, (55, 75), (21, 42), (28, 42), "fedco umd msstate csu"),
    ("lettuce", "", G, (40, 80), (14, 35), (21, 35), "umd ncsu usu msstate"),
    ("lettuce", "", I, (65, 102), (14, 35), (49, 70), "psu usu msstate"),
    ("lettuce", "", T, (30, 60), None, (14, 28), "psu ncsu usu msstate"),
    ("zucchini", "", G, (45, 60), (10, 21), (21, 42), "umd ncsu usu msstate"),
    ("zucchini", "", I, (56, 78), (10, 21), (35, 56), "psu usu msstate"),
    ("zucchini", "", T, (35, 50), None, (14, 28), "psu usu msstate"),
    ("sweet corn", "", G, (65, 90), (10, 28), (21, 42), "umd ncsu msstate ucanr"),
    ("basil", "", G, (60, 75), (14, 42, OR_NONE), (28, 60), "johnnys umn usu"),
    ("basil", "", I, (60, 84), (14, 42, OR_NONE), (42, 102), "johnnys umn usu"),
    ("basil", "", T, (21, 40), None, (14, 60), "johnnys usu umn"),
    ("garlic", "", G, (240, 300), None, (150, 210), "umd usu"),
    ("kale", "", G, (50, 65), (14, 35), (28, 60), "umd usu csu"),
    ("kale", "", I, (75, 111), (14, 35), (56, 84), "psu ncsu usu"),
    ("kale", "", T, (40, 55), None, (21, 35), "psu ncsu usu"),
    ("cucumber", "", G, (50, 65), (10, 21), (28, 42), "umd usu msstate"),
    ("cucumber", "", I, (64, 97), (10, 21), (42, 70), "psu ncsu usu msstate"),
    ("cucumber", "", T, (36, 55), None, (14, 28), "psu ncsu usu msstate"),
    ("eggplant", "", I, (110, 160), (10, 28), (84, 126), "umd psu ncsu msstate csu ucanr"),
    ("eggplant", "", T, (75, 90), None, (28, 56), "ncsu psu msstate csu"),
    ("radish", "", G, (25, 35), (7, 21), None, "umd ncsu msstate aces ucanr"),
    ("spinach", "", G, (37, 60), (14, 35), (21, 35), "umd ncsu usu"),
    ("sunflower", "", G, (60, 100), (10, 28), (14, 42), "wvu ndsu umn"),
    ("sunflower", "", I, (60, 105), (10, 28), (21, 56), "wvu ndsu umn"),
    ("pumpkin", "", G, (90, 120), (10, 21), (28, 42), "umd ncsu psu usu msstate"),
    ("pumpkin", "", T, (75, 105), None, (14, 35), "psu ncsu usu msstate"),
    # Hard cases
    ("tomatoe", "cherokee purpel", T, (72, 85), None, (28, 49), "ncsu psu msstate"),
    ("zuchini", "", G, (45, 60), (10, 21), (21, 42), "umd ncsu usu msstate"),
    ("buternut squash", "Waltham", G, (85, 110), (10, 21), (28, 42), "park ncsu usu msstate"),
    ("carrot", "Grandma's Purple Wonder", G, (65, 95), (21, 42), (28, 42), "umd ncsu msstate"),
    ("jalapeño", "", T, (70, 80), None, (28, 56), "ncsu psu msstate"),
    ("asparagus", "", T, (330, 1095), None, SKIP, "illinois ncsu"),
    ("rhubarb", "", T, (300, 730), None, SKIP, "umn"),
    ("June-bearing strawberry", "", T, (300, 450), None, SKIP, "umd"),
    ("garden gnome", "", G, None, None, None, "not a crop"),
    ("chicken", "", T, None, None, None, "not a crop"),
    ("asdfgh", "", G, None, None, None, "not a crop"),
]
