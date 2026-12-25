package com.gardeningapp.data.scan

/** Seed houses and common crops the parser recognizes before the gardener has typed anything. */
internal object PacketNames {
    /** Printed forms, matched ignoring case and spaces, to the name the source field gets. */
    val seedHouses: Map<String, String> = mapOf(
        "lake valley" to "Lake Valley Organics",
        "epic gardening" to "Epic Gardening",
        "botanical interests" to "Botanical Interests",
        "baker creek" to "Baker Creek Heirloom Seeds",
        "rareseeds" to "Baker Creek Heirloom Seeds",
        "cornucopia" to "Cornucopia",
        "plant good seed" to "Plant Good Seed",
        "american seed" to "American Seed",
        "burpee" to "Burpee",
        "ferry-morse" to "Ferry-Morse",
        "ferry morse" to "Ferry-Morse",
        "johnny's" to "Johnny's",
        "seed savers" to "Seed Savers Exchange",
        "territorial seed" to "Territorial Seed",
        "park seed" to "Park Seed",
        "renee's garden" to "Renee's Garden",
        "high mowing" to "High Mowing",
        "seeds of change" to "Seeds of Change",
    )

    /** Aliases that name a crop differently from how it is filed. */
    val cropAliases: Map<String, String> = mapOf(
        "mache" to "Mache Corn Salad",
        "corn salad" to "Mache Corn Salad",
        "coriander" to "Cilantro",
    )

    val commonCrops: List<String> = listOf(
        "Artichoke", "Arugula", "Asparagus", "Basil", "Bean", "Beet", "Bok Choy", "Borage", "Broccoli",
        "Brussels Sprouts", "Bush Bean", "Cabbage", "Calendula", "Cantaloupe", "Carrot", "Cauliflower",
        "Celery", "Chamomile", "Chard", "Chives", "Cilantro", "Collards", "Corn", "Cosmos", "Cucumber",
        "Dill", "Eggplant", "Endive", "Fennel", "Garlic", "Kale", "Kohlrabi", "Lavender", "Leek", "Lemon Balm",
        "Lettuce", "Marigold", "Melon", "Mint", "Mustard", "Nasturtium", "Okra", "Onion", "Oregano", "Parsley",
        "Parsnip", "Pea", "Pepper", "Pole Bean", "Pumpkin", "Radish", "Rhubarb", "Rosemary", "Rutabaga",
        "Sage", "Scallion", "Shallot", "Snap Pea", "Snow Pea", "Sorrel", "Spinach", "Squash", "Strawberry",
        "Sunflower", "Sweet Pea", "Swiss Chard", "Thyme", "Tomatillo", "Tomato", "Turnip", "Watermelon",
        "Zinnia", "Zucchini",
    )
}
