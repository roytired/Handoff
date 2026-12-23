package com.handoff.app.core.data.banks

import com.handoff.app.core.data.ContentTag
import com.handoff.app.core.data.RapidFireCategory

object RapidFireBank {
    val classicCategories: List<RapidFireCategory> = listOf(
        RapidFireCategory("rf_foods", "Foods", ContentTag.CLASSIC),
        RapidFireCategory("rf_movies", "Movies", ContentTag.CLASSIC),
        RapidFireCategory("rf_tv_shows", "TV Shows", ContentTag.CLASSIC),
        RapidFireCategory("rf_brands", "Brands", ContentTag.CLASSIC),
        RapidFireCategory("rf_countries", "Countries", ContentTag.CLASSIC),
        RapidFireCategory("rf_cities", "Cities", ContentTag.CLASSIC),
        RapidFireCategory("rf_animals", "Animals", ContentTag.CLASSIC),
        RapidFireCategory("rf_sports", "Sports", ContentTag.CLASSIC),
        RapidFireCategory("rf_music_artists", "Music Artists", ContentTag.CLASSIC),
        RapidFireCategory("rf_video_games", "Video Games", ContentTag.CLASSIC),
        RapidFireCategory("rf_superheroes", "Superheroes", ContentTag.CLASSIC),
        RapidFireCategory("rf_kitchen", "Things in a Kitchen", ContentTag.CLASSIC),
        RapidFireCategory("rf_jobs", "Jobs", ContentTag.CLASSIC),
        RapidFireCategory("rf_celebrities", "Celebrities", ContentTag.CLASSIC),
        RapidFireCategory("rf_fruits_veggies", "Fruits & Vegetables", ContentTag.CLASSIC),
        RapidFireCategory("rf_car_makes", "Car Makes", ContentTag.CLASSIC),
    )

    val uniqueCategories: List<RapidFireCategory> = listOf(
        RapidFireCategory("rf_junk_drawer", "Things in a Junk Drawer", ContentTag.UNIQUE),
        RapidFireCategory("rf_late_excuses", "Excuses for Being Late", ContentTag.UNIQUE),
        RapidFireCategory("rf_first_date_red_flags", "Red Flags on a First Date", ContentTag.UNIQUE),
        RapidFireCategory("rf_sticky", "Things That Are Sticky", ContentTag.UNIQUE),
        RapidFireCategory("rf_whisper", "Things You Whisper", ContentTag.UNIQUE),
        RapidFireCategory("rf_airport", "Things Found at an Airport", ContentTag.UNIQUE),
        RapidFireCategory("rf_worst_gifts", "Worst Birthday Gifts", ContentTag.UNIQUE),
        RapidFireCategory("rf_guilty_pleasures", "Guilty Pleasures", ContentTag.UNIQUE),
        RapidFireCategory("rf_break_easily", "Things That Break Easily", ContentTag.UNIQUE),
        RapidFireCategory("rf_karaoke", "Karaoke Classics", ContentTag.UNIQUE),
        RapidFireCategory("rf_2am", "Things You Only Do at 2 AM", ContentTag.UNIQUE),
        RapidFireCategory("rf_fictional_weapons", "Fictional Weapons & Items", ContentTag.UNIQUE),
        RapidFireCategory("rf_street_foods", "Street Foods", ContentTag.UNIQUE),
        RapidFireCategory("rf_pilot_quotes", "Things You Never Want to Hear from a Pilot", ContentTag.UNIQUE),
        RapidFireCategory("rf_smaller_coin", "Things Smaller Than a Coin", ContentTag.UNIQUE),
        RapidFireCategory("rf_weird_phobias", "Weird Phobias", ContentTag.UNIQUE),
        RapidFireCategory("rf_smell_amazing", "Things That Smell Amazing", ContentTag.UNIQUE),
        RapidFireCategory("rf_parent_lies", "Lies Parents Tell Kids", ContentTag.UNIQUE),
        RapidFireCategory("rf_pretend_like", "Things People Pretend to Like", ContentTag.UNIQUE),
        RapidFireCategory("rf_instantly_mad", "Things That Make You Instantly Mad", ContentTag.UNIQUE),
    )

    val allBuiltIn: List<RapidFireCategory> = classicCategories + uniqueCategories
}
