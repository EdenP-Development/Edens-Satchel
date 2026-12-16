package com.playereden.edensatchel

import com.playereden.edensatchel.core.*

/** Original short comedy draft, not final release content. Keep revision one unchanged once saved. */
internal object BuiltInAdventures {
    val lanternKey=AdventureKey.of(PreviewAdventure.definition)
    val breakfast=ValidatedAdventure.validate(AdventureDefinition(
        "breakfast-war",1,"The Breakfast War","square",
        listOf(AdventureItem("token","Breakfast token")),listOf("heard-waffles","heard-pancakes"),
        listOf(
            AdventureScene("square","The Breakfast Square","The kingdom has split over breakfast. The waffle guild demands crisp corners; the pancake council insists that roundness is the foundation of peace. You have been appointed temporary breakfast ambassador.",false,listOf(
                AdventureChoice("waffles","Hear the waffle guild","waffles"),
                AdventureChoice("pancakes","Hear the pancake council","pancakes"),
                AdventureChoice("leave","Decline the appointment","quiet"))),
            AdventureScene("waffles","The Iron Griddle","The guildmaster explains that syrup must be held securely in individual squares. He gives you a breakfast token for listening.",false,listOf(
                AdventureChoice("listen","Accept the token and hear the council","pancakes",effects=listOf(AdventureEffect.AdjustItem("token",1),AdventureEffect.SetFlag("heard-waffles",true))),
                AdventureChoice("support","Endorse waffles","waffle-end"))),
            AdventureScene("pancakes","The Round Table","The council argues that every pancake deserves an equal share of syrup, regardless of its shape.",false,listOf(
                AdventureChoice("negotiate","Propose a shared breakfast","feast",conditions=listOf(AdventureCondition.FlagEquals("heard-waffles",true),AdventureCondition.HasItem("token",1)),effects=listOf(AdventureEffect.AdjustItem("token",-1),AdventureEffect.SetFlag("heard-pancakes",true))),
                AdventureChoice("support","Endorse pancakes","pancake-end"),
                AdventureChoice("leave","Retire from breakfast politics","quiet"))),
            AdventureScene("feast","The Great Brunch","You spend your token on a communal jar of syrup. Both factions discover that breakfast is large enough for everyone. The kingdom declares a national brunch holiday.",true),
            AdventureScene("waffle-end","The Square Kingdom","Waffles become the official breakfast. The pancake council files a very round petition.",true),
            AdventureScene("pancake-end","The Round Kingdom","Pancakes become the official breakfast. The waffle guild opens a surprisingly successful lunch restaurant.",true),
            AdventureScene("quiet","A Quiet Morning","You eat toast at home. The kingdom continues its very important debate without you.",true)
        ))).definition!!
    val definitions=listOf(PreviewAdventure.definition,breakfast)
    fun definition(key:AdventureKey):ValidatedAdventure=definitions.first { AdventureKey.of(it)==key }
}
