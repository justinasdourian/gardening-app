import json
n={}
def s(k,x,y,w,fill,text): n[k]={'x':x,'y':y,'w':w,'size':'m','fill':fill,'text':text}
s('how',-560,0,480,'orange',"""Harvest celebrations: ideas to react to

Each phone is the working prototype with a different celebration after Save. Press Play on a board, then use the buttons under the phone. You can also tap a planting and log a harvest yourself. The boards rest on a still from the middle of the animation.

Compare "First harvest" with "20th of the year". The first is easy to make fun. The twentieth is the real test, because she may be standing in the garden with full hands and three more plantings to log.

True in every version:
- The harvest is saved before anything moves.
- "Harvest logged." and Undo stay on top and work the whole time.
- A tap anywhere skips it. The card has a Close button.
- Editing or deleting a harvest never plays one.
- There's no sound. A light tap of vibration as crops land would suit it.""")
s('ask',-560,830,480,'blue',"""Two calls for you

1. When does the big one play?
I'd play it on the first harvest from each planting. That's about a dozen times a year, spread over the season. The other options are the first harvest of each crop per year, or every harvest.

2. Does it need an off switch?
I'd leave it out. The big one is rare, the small one takes under a second and a half, and a tap skips either. Phones with animations turned off would see only the message.""")
s('main',0,1040,390,'green',"""My round 1 pick: 1 and 2 together

The first harvest from a planting fills the screen, about 3 seconds. Every harvest after that hops into the basket, about 1.4 seconds.

It keeps the moment she loved in the trailer and ties it to the day she waited months for. Because it's rare, it stays special.

Garlic comes up once, so "Harvest and clear" gets the big one too.""")
s('fill',560,1040,390,'gray',"""Fill the screen

About 6 in 10 are the crop she logged. The rest are whatever else she has picked this year, so it starts as all one crop in June and gets more mixed by August.

Good: closest to the trailer.
Weak: play it every time and it's in her way by the second week of tomatoes.

Only 16 crops have drawings. The others would show as letter seals, so they'd lean more on the mix.""")
s('hop',1040,1040,390,'gray',"""Into the basket

One crop hops off its planting into the harvest basket, the same basket that marks the planting on the map.

Good: quick, and it never covers the garden. It holds up on the twentieth.
Weak: too small to carry a first harvest by itself.""")
s('season',1520,1040,390,'gray',"""Her basket for the year

Everything she has logged this year is in the basket, and the new crop lands on top.

Good: the only idea that gets better with every harvest. The twentieth beats the first.
Weak: nearly 3 seconds, every time. A single tomato looks lonely in June, and a heavy logger needs a cap on the pile.

If you like it, I'd rather have it as a year-end moment in History than after every harvest.""")
s('card',2000,1040,390,'gray',"""A card for the first harvest

It appears once per planting and tells her something she can use: how long it took, and how that compares with last time. The twentieth shows only the message.

Good: worth a screenshot to send to a friend.
Weak: it's one more thing to close, and she has just closed a sheet. It's the least like the moment she loved.""")
for v in n.values(): v['page']='r1'
def r(k,x,y,w,fill,text): s(k,x,y,w,fill,text); n[k]['page']='r2'
r('heard',-560,0,480,'orange',"""Round 2: between "a lot" and "small"

What we heard
- Filling the whole screen is a lot.
- One tomato going into the basket feels small.
- She kind of liked the basket being fuller by the 20th.
- Seeing it over and over might change her mind.

So these three use a handful instead of one crop, keep most of the garden in view, and two of them build up over the year.

To try the "over and over" part, press Play on a board, then press "Next harvest" again and again. It steps through a pretend season of 20 harvests from different beds.""")
r('ask2',-560,640,480,'blue',"""Worth asking her

1. After ten taps of "Next harvest", which one would she still want to see?
2. Does the full basket tipping over feel like fun, or like losing what she picked?
3. Would she want to open the basket and see what's in it?""")
r('n5',0,1040,390,'green',"""My pick

A handful of the crop jumps into this year's basket. Everything she picked before is still in it, so it's fuller each time. The tenth harvest fills it. The basket flips, the vegetables spill off the screen, and a new basket starts.

Good: most days it's about 2 seconds and stays in the lower half of the garden. The big moment is one she fills up to, and it comes once every ten harvests.
Weak: after a spill the basket looks empty again. If she'd rather keep it, it can stay full and never tip.

Ten is my guess. It could be more for someone who logs every day.""")
r('n6',480,1040,390,'gray',"""A handful pops out of the bed

About a dozen of the crop jump out of the planting and fall away. No basket.

Good: the closest thing to the trailer at a calmer size.
Weak: the 20th looks just like the first, so it's the one she'd tire of soonest.""")
r('n7',960,1040,390,'gray',"""A basket that stays in the garden

A small basket sits at the top of the garden all year. The handful flies up into it, and she can see how full it is every time she opens the app. Tapping it could open the year's harvests.

Good: the reward lasts after the animation ends.
Weak: it takes space at the top of the garden, and at the largest font it covers part of the bed count. It's also a bigger feature than an animation.""")
r('n8',1440,1040,390,'green',"""5 and 6 together

Ten harvests fill the basket and it tips over. For the next 5 to 15 harvests, usually, the crop pops out of its bed instead. Then a new basket starts.

The number of pops is drawn once per basket, like adding two dice. It can be as few as 1 or as many as 20, but about three times in four it lands between 5 and 15. A full round averages about 20 harvests. Every harvest gets one or the other.

The label under the phone says where you are in the round. The number changes each time you press "First" or "10th".""")
r("crops",-560,0,480,"orange","""439 crop drawings

Subtypes and varieties now have their own picture: 23 tomatoes, 25 peppers, 8 carrots and so on, plus less common crops such as ginger, hops, grains, nuts and fruit trees.

Try a crop and variety: type any name to see the picture it would get, or tap one of the examples.

How the app picks one:
1. The crop picks the family, such as Tomato.
2. The variety picks the subtype. Sungold gets orange cherry tomatoes.
3. If the variety isn't one we know but has a color in it, the crop gets that color where we have it. Purple Elite gets a purple carrot.
4. Otherwise it's the plain crop.

A misspelled crop finds the closest name, so Nostursum gets nasturtium. A crop with no drawing still shows its letter.""")
n['crops']['page']='crops'
json.dump(n,open('notes.json','w'),indent=1,ensure_ascii=False)
