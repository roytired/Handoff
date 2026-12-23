package com.handoff.app.core.data.banks

import com.handoff.app.core.data.ContentTag
import com.handoff.app.core.data.WordPack

object ImpostorBank {
    val classicPacks: List<WordPack> = listOf(
        WordPack(
            id = "imp_foods",
            title = "Everyday Foods",
            tag = ContentTag.CLASSIC,
            items = listOf(
                "Ramen", "Croissant", "Tacos", "Lasagna", "Pancakes", "Sushi", "Bagel",
                "Fried Rice", "Burrito", "Grilled Cheese", "Dumplings", "Waffles", "Pho",
                "Caesar Salad", "Nachos", "Spaghetti", "Avocado Toast", "Falafel", "Curry",
                "Sourdough", "Pad Thai", "Omelette", "Pizza", "Chili", "Gnocchi",
                "Fish and Chips", "Bibimbap", "Hummus",
            ),
        ),
        WordPack(
            id = "imp_destinations",
            title = "World Destinations",
            tag = ContentTag.CLASSIC,
            items = listOf(
                "Tokyo", "Reykjavik", "Machu Picchu", "Santorini", "New York", "Cairo",
                "Kyoto", "Venice", "Sydney", "Barcelona", "Petra", "Swiss Alps",
                "Banff", "Marrakech", "Amalfi Coast", "Seoul", "Rio de Janeiro", "Prague",
                "Cape Town", "Bali", "Dubrovnik", "Grand Canyon", "Paris", "Istanbul",
                "Queenstown", "Havana", "Lisbon", "Serengeti",
            ),
        ),
        WordPack(
            id = "imp_animals",
            title = "Animals",
            tag = ContentTag.CLASSIC,
            items = listOf(
                "Octopus", "Capybara", "Flamingo", "Red Panda", "Chameleon", "Penguin",
                "Snow Leopard", "Narwhal", "Meerkat", "Hedgehog", "Axolotl", "Komodo Dragon",
                "Sloth", "Orca", "Manta Ray", "Toucan", "Fennec Fox", "Platypus",
                "Peacock", "Moose", "Pangolin", "Sea Otter", "Cheetah", "Albatross",
                "Wombat", "Dolphin", "Grizzly Bear", "Puffin",
            ),
        ),
        WordPack(
            id = "imp_professions",
            title = "Professions",
            tag = ContentTag.CLASSIC,
            items = listOf(
                "Architect", "Pilot", "Firefighter", "Sommelier", "Marine Biologist",
                "Stunt Double", "Air Traffic Controller", "Surgeon", "Barista", "Astronaut",
                "Detective", "Chef", "Sound Engineer", "Watchmaker", "Paramedic",
                "Librarian", "Cartographer", "Beekeeper", "Auctioneer", "Tailor",
                "Paleontologist", "Journalist", "Veterinarian", "Locksmith", "Florist",
                "Dentist", "Blacksmith", "Park Ranger",
            ),
        ),
        WordPack(
            id = "imp_movies",
            title = "Movie Genres & Classics",
            tag = ContentTag.CLASSIC,
            items = listOf(
                "Jurassic Park", "Inception", "The Matrix", "Spirited Away", "Jaws",
                "Toy Story", "The Godfather", "Interstellar", "Parasite", "Mad Max",
                "Pulp Fiction", "Back to the Future", "The Shining", "Home Alone",
                "Die Hard", "Blade Runner", "Ratatouille", "Shrek", "Dune", "Titanic",
                "Heist Thriller", "Space Opera", "Film Noir", "Spaghetti Western",
                "Time-Loop Comedy", "Found Footage", "Courtroom Drama", "Spy Action",
            ),
        ),
        WordPack(
            id = "imp_sports",
            title = "Sports",
            tag = ContentTag.CLASSIC,
            items = listOf(
                "Archery", "Fencing", "Curling", "Bouldering", "Surfing", "Badminton",
                "Water Polo", "Skateboarding", "Rowing", "Snowboarding", "Table Tennis",
                "Triathlon", "Boxing", "Rugby", "Lacrosse", "Gymnastics", "Volleyball",
                "Ice Hockey", "Formula 1", "Squash", "Cricket", "Pickleball",
                "Pole Vault", "Biathlon", "Judo", "Sailing", "Bowling", "Golf",
            ),
        ),
    )

    val uniquePacks: List<WordPack> = listOf(
        WordPack(
            id = "imp_household",
            title = "Everyday Household Objects",
            tag = ContentTag.UNIQUE,
            items = listOf(
                "Garlic Press", "Lint Roller", "Extension Cord", "Doorstop", "Toaster",
                "Cheese Grater", "Plunger", "Shoehorn", "Ice Cube Tray", "Colander",
                "Stapler", "Tape Measure", "Thermos", "Coaster", "Egg Timer",
                "Clothesline Pin", "Whisk", "Flashlight", "Corkscrew", "Dustpan",
                "Power Strip", "Vegetable Peeler", "Bath Mat", "Laundry Basket",
                "Paperweight", "Oven Mitt", "Tongs", "Keychain",
            ),
        ),
        WordPack(
            id = "imp_midnight_cravings",
            title = "Midnight Cravings",
            tag = ContentTag.UNIQUE,
            items = listOf(
                "Cold Pizza", "Instant Noodles", "Cereal Dry", "Loaded Fries", "Tater Tots",
                "Peanut Butter Spoon", "Garlic Bread", "Cookie Dough", "Mozzarella Sticks",
                "Quesadilla", "Brownie Sundae", "Pickles", "Churros", "Mac and Cheese",
                "Hot Wings", "Kettle Chips", "Cinnamon Roll", "Popcorn", "Milkshake",
                "Grilled Burrito", "Spring Rolls", "Pretzel Bites", "Ice Cream Pint",
                "Truffle Fries", "S'mores", "Gummy Bears", "Hash Browns", "Donut Holes",
            ),
        ),
        WordPack(
            id = "imp_awkward_places",
            title = "Awkward Places to Be Stuck",
            tag = ContentTag.UNIQUE,
            items = listOf(
                "Glass Elevator", "Ski Lift", "Revolving Door", "Middle Airplane Seat",
                "Car Wash", "Ferris Wheel", "Dentist Chair", "IKEA Showroom",
                "Subway Tunnel", "DMV Waiting Room", "Escape Room", "Fitting Room",
                "Drive-Thru Lane", "Baggage Claim", "Wedding Photo Line", "Sauna",
                "Airport Customs", "Toll Booth", "Hotel Lobby", "Moving Walkway",
                "Hair Salon Wash Basin", "Silent Library", "Crowded Cable Car",
                "Jury Duty Room", "Treadmill", "Karaoke Booth", "Bumper Cars", "Boat Dock",
            ),
        ),
        WordPack(
            id = "imp_fictional_characters",
            title = "Iconic Fictional Characters",
            tag = ContentTag.UNIQUE,
            items = listOf(
                "Sherlock Holmes", "Darth Vader", "Gandalf", "Spider-Man", "Hermione Granger",
                "Shrek", "Indiana Jones", "Yoda", "Batman", "SpongeBob", "Tony Stark",
                "Pikachu", "Jack Sparrow", "Elsa", "Mario", "Gollum", "Wolverine",
                "Homer Simpson", "Zelda", "Katniss Everdeen", "Wall-E", "Scooby-Doo",
                "Walter White", "Master Chief", "Goku", "Totoro", "Geralt of Rivia",
                "Willy Wonka",
            ),
        ),
        WordPack(
            id = "imp_survival_gear",
            title = "Survival Gear",
            tag = ContentTag.UNIQUE,
            items = listOf(
                "Paracord", "Flint Striker", "Compass", "Water Filter", "Mylar Blanket",
                "Headlamp", "Multi-Tool", "Flare Gun", "Canteen", "Tarp", "Hand Crank Radio",
                "Dry Bag", "Whistle", "Carabiner", "Folding Saw", "First Aid Kit",
                "Sleeping Pad", "Camp Stove", "Duct Tape", "Matches", "Binoculars",
                "Solar Charger", "Bear Spray", "Topo Map", "Crowbar", "Poncho",
                "Fishing Line", "Signal Mirror",
            ),
        ),
        WordPack(
            id = "imp_chaotic_hobbies",
            title = "Chaotic Hobbies",
            tag = ContentTag.UNIQUE,
            items = listOf(
                "Competitive Dog Grooming", "Storm Chasing", "Extreme Ironing",
                "Lockpicking", "Geocaching", "Dumpster Diving", "Urban Exploring",
                "Amateur Rocketry", "Cheese Rolling", "Ant Farming", "Speedcubing",
                "Metal Detecting", "Sourdough Hoarding", "Miniature Painting",
                "Bird Watching", "Vinyl Digging", "Parkour", "Knife Throwing",
                "Origami", "Ham Radio", "Beekeeping", "Foraging Mushrooms",
                "Glassblowing", "Juggling", "Bonsai Sculpting", "Taxidermy",
                "Unicycling", "Slacklining",
            ),
        ),
    )

    val allPacks: List<WordPack> = classicPacks + uniquePacks
}
