"""Dimension, progression and late-game Ponder scenes for SDBF."""


def add_routes(start, put, box, shot, finish):
    c, u = (2,1,2), (2,2,2)
    left, right = (1,1,2), (3,1,2)
    terra, tf = "confluence:", "twilightforest:"
    ad, air = "ad_astra:", "pneumaticcraft:"

    start("extractinator",terra+"extractinator","向提炼机投料","Using the Extractinator")
    put(left,"chest")
    put(right,terra+"extractinator")
    shot(left,"搜寻主世界地下或深境一层的宝箱，就能找到 [提炼机]。","Search underground chests in the Overworld or Deep Realm I to find an [Extractinator].",left)
    shot(right,"放下 [提炼机]，手持 [泥沙块] [右键] 即可投料提炼。","Place the [Extractinator] and [Right-Click] it with [Silt Block] to process it.",right,icon=terra+"silt_block",click="right")
    shot(right,"[雪泥块]、[海洋沙砾] 和 [沙漠化石] 同样可以提炼，按需换料就能收获矿物等随机产物。","[Slush Block], [Ocean Gravel], and [Desert Fossil] also work—swap inputs to collect random ores and loot.",success=True)
    finish()

    start("shimmer",terra+"bottomless_shimmer_bucket","向微光湖投掷物品","Shimmer Transmutation")
    box((0,1,0,4,1,4),"deepslate")
    box((1,1,1,3,1,3),terra+"shimmer")
    shot(c,"先在主世界地下深处找到一片微光湖。","Locate a Shimmer pool deep beneath the Overworld.",(0,1,0,4,1,4))
    shot(c,"打开 JEI 确认嬗变配方后，站在岸边将原料丢进微光里。","Check the transmutation recipe in JEI, then drop your ingredient into the Shimmer from the edge.",drop=terra+"life_crystal")
    shot(c,"等待物品变化并拾取产物；部分配方要等世界进入困难模式后才会生效。","Wait for it to transform and collect the result—some recipes require world hardmode.",success=True)
    finish()

    start("hellforge",terra+"hellforge","在地狱熔炉冶炼","Smelting in a Hellforge")
    box((1,1,1,3,1,3),"nether_bricks")
    put(u,terra+"hellforge")
    shot(u,"前往下界的高塔，寻找并带回一座 [地狱熔炉]。","Explore Nether towers to find a [Hellforge].",(1,1,1,3,1,3),u)
    shot(u,"将 [粗狱石矿] 放入 [地狱熔炉]，观察冶炼进度。","Load [Raw Hellstone] into the [Hellforge] and watch it smelt.",icon=terra+"raw_hellstone",click="right")
    shot(u,"取出炼好的 [狱石矿锭]；进入困难模式后，钴、钯金、秘银与山铜也都在这里冶炼。","Collect your [Hellstone Ingot]s. Later in hardmode, cobalt, palladium, mythril, and orichalcum smelt here too.",icon=terra+"hellstone_ingot",success=True)
    finish()

    start("evil_altars",terra+"demon_altar","识别腐化与猩红洞穴","Corruption and Crimson Caves",7,.83)
    for x,ground,altar,source,cn,en in [
        (1,"ebonstone","demon_altar","shadow_orb","腐化洞穴下层分布着 [黑檀石]、[恶魔祭坛] 与 [暗影珠]。","In Corruption caves, look for [Ebonstone], [Demon Altar]s, and [Shadow Orb]s."),
        (5,"crimstone","crimson_altar","crimson_heart","猩红洞穴下层则分布着 [猩红石]、[猩红祭坛] 与 [猩红之心]。","In Crimson caves, look for [Crimstone], [Crimson Altar]s, and [Crimson Heart]s.")]:
        layer=(x-1,1,1,x+1,1,5)
        box(layer,terra+ground)
        put((x,2,2),terra+altar)
        put((x,2,4),terra+source)
        shot((x,2,2),cn,en,layer,(x,2,2),(x,2,4))
    shot((1,2,2),"对照 JEI 中的祭坛配方，依次 [右键] 放入材料即可合成召唤物。","Follow the JEI altar recipe and [Right-Click] ingredients onto the altar to craft summon items.",icon="",click="right")
    shot((5,2,4),"每打碎第 3 颗 [暗影珠] 或 [猩红之心] 都会唤出对应首领，动手前记得先清理场地。","Every third [Shadow Orb] or [Crimson Heart] summons its boss, so prepare the arena first.",turn=35)
    shot((1,2,2),"徒手或用普通工具硬拆祭坛会让你受重伤，等拿到 [神锤] 再来拆除。","Breaking an altar with ordinary tools hurts badly—wait until you obtain the [Pwnhammer].",icon=terra+"pwnhammer")
    finish()

    start("wall",terra+"guide_voodoo_doll","选择血肉墙或血肉山","Choosing a Hardmode Boss")
    box((0,1,0,4,1,4),"netherrack")
    box((1,1,1,3,1,3),"lava")
    shot(c,"先前往下界；血肉山会大范围破坏地形，半径 6 个区块内别留重要建筑或物资。","Head to the Nether first. The mountain form tears through terrain—keep builds and valuables at least 6 chunks clear.",(0,1,0,4,1,4),ticks=135)
    shot((0,1,2),"手持 [向导巫毒娃娃]，长按 [右键] 可切换召唤形态，扔出前记得再看一遍物品说明。","Hold [Right-Click] with the [Guide Voodoo Doll] to switch forms, and check its tooltip before tossing it.",icon=terra+"guide_voodoo_doll",click="right")
    shot(c,"把选定形态的娃娃丢进下界熔岩，击败任意一种都会让世界迈入困难模式。","Drop the chosen doll into Nether lava. Defeating either form unlocks world hardmode.",drop=terra+"guide_voodoo_doll")
    shot((0,1,2),"战后打开 [宝藏袋]，从中取出 [神锤]。","Open the [Treasure Bag] afterward to claim your [Pwnhammer].",icon=terra+"pwnhammer",success=True)
    finish()

    start("hardmode",terra+"pwnhammer","解锁矿物与机械首领","Hardmode Ores and Mech Bosses")
    put(left,terra+"demon_altar")
    put(right,terra+"crimson_altar")
    put((2,1,4),terra+"mythril_anvil")
    shot(left,"进入困难模式后回到深境一层，找到 [恶魔祭坛] 或 [猩红祭坛]，记得留下一座备用。","Return to Deep Realm I in hardmode and find a [Demon Altar] or [Crimson Altar]—keep at least one intact for crafting.",left,right)
    shot(right,"只用 [神锤] 敲碎祭坛，新矿物会随进度逐步显形，且解锁状态全服共享。","Smash the altar with your [Pwnhammer]. Hardmode ores unlock progressively across the whole server.",icon=terra+"pwnhammer",click="left",replace="air")
    shot(left,"在腐化或猩红洞穴收集 [暗影之魂]，在神圣之地收集 [光明之魂]。","Gather [Soul of Night] in evil caves and [Soul of Light] in the Hallow.")
    shot((2,1,4),"在 [秘银砧] 或 [山铜砧] 合成 [地震锤] 或 [“灯塔”装置]，等到夜晚带去深境二层使用。","Craft the [Earthshaker Device] or [Dual Flash Lighthouse] at a [Mythril Anvil] or [Orichalcum Anvil], then use it at night in Deep Realm II.",(2,1,4),icon=terra+"earthshaker_device",success=True)
    finish()

    # Same three layers and activation point as BASE_STRUCTURE_PATTERNS.
    rituals = [
        ("warden","kubejs:finale_sigil","暮刃守卫","Twilight Blade Warden",tf+"castle_brick","kubejs:finale_rune_core",tf+"thick_castle_brick","kubejs:finale_sigil",
         "只能在终焉城堡顶端的中央平台搭建；48 格内已有守卫时无法重复召唤。","Build only on the Final Castle's central summit platform—no second warden can spawn within 48 blocks.",
         "[城堡砖]","[终焉符文核心]","[厚重城堡砖]","[终焉符印]","[Castle Brick]","[Finale Rune Core]","[Thick Castle Brick]","[Finale Sigil]"),
        ("platinum","aether:ambrosium_block","白金地牢","Platinum Dungeon","aether:cold_aercloud","aether:ambrosium_block","aether:angelic_stone","aether_redux:golden_swet_ball",
         "挑选一处远离基地的开阔空地，给即将生成的白金地牢留出足够空间。","Pick an open spot far from your base so the generated dungeon has plenty of room.",
         "[寒风境云]","[神能晶块]","[天灵石]","[金黄史维特球]","[Cold Aercloud]","[Block of Ambrosium]","[Angelic Stone]","[Golden Swet Gel]"),
        ("samurai","undergarden:utherium_crystal","武士 X","Samurai X","soul_soil","undergarden:utherium_block","undergarden:virulent_mix","undergarden:utherium_crystal",
         "先清出一片战斗场地，并提前围好底层四角，防止 [致毒混合物] 四处流散。","Clear a fighting arena first and wall off the bottom corners so [Virulent Mix] stays contained.",
         "[灵魂土]","[御腐块]","[致毒混合物]","[御腐水晶]","[Soul Soil]","[Block of Utherium]","[Virulent Mix]","[Utherium Crystal]")]
    for key,item,cn,en,a,b,d,act,site,location,A,B,D,use,ea,eb,ed,euse in rituals:
        start("ritual_"+key,item,(cn+" " if cn[-1].isascii() else cn)+"的三层仪式",en+" Ritual",5,.86)
        layers = [[],[],[]]
        for y,pattern in enumerate([("CAC","AAA","CAC"),("A A"," B ","A A"),(" A ","AAA"," A ")],1):
            for z,row in enumerate(pattern,1):
                for x,k in enumerate(row,1):
                    if k != " ":
                        pos=(x,y,z)
                        put(pos,dict(A=a,B=b,C=d)[k])
                        layers[y-1].append(pos)
        shot((2,0,2),site,location,ticks=125)
        shot(c,f"底层 3×3：用 {A} 摆出十字，四个角填上 {D}。",f"Bottom 3×3 layer: form a cross with {ea} and fill all four corners with {ed}.",*layers[0])
        shot(u,f"中层四角放 {A}，正中央放 {B}，四条边保持留空。",f"Middle layer: place {ea} at the four corners and {eb} in the center, leaving the sides open.",*layers[1],turn=40)
        shot((2,3,2),f"顶层只用 {A} 搭出十字，四角保持留空。",f"Top layer: build a cross of {ea} and keep all four corners empty.",*layers[2])
        shot(u,"空手按住 [潜行] 并 [右键] 中层核心预览结构，先修正标出的缺漏方块。","[Sneak] + [Right-Click] the middle core empty-handed to preview and fix any highlighted blocks.",icon="",click="sneak right",turn=-40)
        shot(u,f"站近一些，手持 {use} [右键] 核心；保持结构完整 2 秒，启动后会消耗材料。",f"Stand close and [Right-Click] the core with {euse}. Keep the structure intact for 2 seconds; success consumes it.",icon=act,click="right",success=True,ticks=125)
        finish()

    start("haligtree","kubejs:corrupted_crystalotus","腐化晶莲与圣树祈愿石","Offering a Corrupted Crystalotus")
    put(c,"elder_bosses:haligtree_altar")
    shot(c,"按 JEI 配方，用 [晶核莲]、绯红材料和 [下界疣] 合成 [腐化晶莲]。","Follow JEI to combine a [Crystalotus], crimson materials, and [Nether Wart] into a [Corrupted Crystalotus].",icon="midnight:crystalotus")
    shot(c,"找到 [圣树祈愿石]，确认周围留有充足的战斗空间。","Locate a [Haligtree Altar] and ensure there is plenty of room to fight.",c)
    shot(c,"准备就绪后，主手持 [腐化晶莲]，按住 [潜行] 并 [右键] [圣树祈愿石]，即可召唤马莲妮娅。","When ready, [Sneak] + [Right-Click] the [Haligtree Altar] with the [Corrupted Crystalotus] in your main hand to summon Malenia.",icon="kubejs:corrupted_crystalotus",click="sneak right",success=True)
    finish()


    start("twilight_pool","diamond","暮色花池与城堡落点","Entering the Twilight Forest",6,.91)
    box((0,1,0,5,1,5),"grass_block")
    box((2,1,2,3,1,3),"water")
    flowers=[]
    for x in range(1,5):
        for z in range(1,5):
            if x in (1,4) or z in (1,4):
                p=(x,2,z)
                flowers.append(p)
                put(p,"poppy" if (x+z)%2 else "dandelion")
    shot(c,"挖出一个 2×2 的浅水池，四格都灌满静止水源。","Dig a 2×2 shallow pool and fill all four blocks with water sources.",(0,1,0,5,1,5),icon="water_bucket")
    shot((2,2,1),"沿着池边种满一整圈鲜花，四个角落也别漏掉。","Surround the pool completely with flowers, including all four corners.",*flowers)
    shot(c,"往水池里丢入一颗 [钻石]，等传送门成型后再跳进去。","Toss a [Diamond] into the pool and wait for the portal to form before jumping in.",drop="diamond",success=True)
    shot((3,1,3),"传送后会落在最近的终焉城堡内；先集齐四色符文碎片、拿到 [余烬之灯] 再出城探索。","You arrive inside the nearest Final Castle. Collect all four rune shards and claim the [Lamp of Cinders] before leaving.")
    finish()

    start("castle_doors","kubejs:castle_rune_shard_violet","主厅四色路线示意","Castle Routes by Door Color",7,.78)
    box((1,1,1,5,1,5),tf+"castle_brick")
    box((0,1,2,0,3,4),tf+"castle_brick")
    box((6,1,1,6,4,1),tf+"castle_brick")
    shot((3,1,3),"以主厅一层为参照；模型压缩了实际距离，重点记下门的颜色与所在楼层。","Use the main hall's ground floor as a reference—distances are compressed here, so focus on door colors and floors.",(1,1,1,5,1,5),(0,1,2,0,3,4),(6,1,1,6,4,1))
    for pos,color,cn,en in [
        ((5,2,3),"yellow","一层东墙的 [黄色城堡门] 通往其中一座迷宫塔。","Ground floor, east wall: the [Yellow Castle Door] leads to a maze tower."),
        ((0,4,3),"blue","二层西墙的 [蓝色城堡门] 通往另一座迷宫塔。","Upper floor, west wall: the [Blue Castle Door] leads to the other maze tower."),
        ((3,2,3),"pink","一层中央的 [品红色城堡门] 向下穿过地牢，直通锻造间。","Ground floor center: the [Magenta Castle Door] descends through the dungeon to the forge."),
        ((6,5,1),"violet","角楼顶部的 [紫色城堡门] 通往主厅屋顶；每条路尽头都要留意钥匙守卫和宝箱。","Corner tower top: the [Violet Castle Door] reaches the roof. Watch for key guards and chests at each end.")]:
        put(pos,tf+color+"_castle_door")
        shot(pos,cn,en,pos,icon="kubejs:castle_rune_shard_"+color)
    finish()

    start("cinders",tf+"lamp_of_cinders","用余烬之灯离开城堡","Leaving the Castle with the Lamp")
    box((0,1,2,4,2,2),tf+"brown_thorns")
    shot(c,"在终焉城堡顶端举行仪式并击败暮刃守卫，就能拾取 [余烬之灯]。","Complete the summit ritual and defeat the Twilight Blade Warden to obtain the [Lamp of Cinders].",(0,1,2,4,2,2),icon=tf+"lamp_of_cinders")
    shot(u,"手持 [余烬之灯] [右键] [棕色荆棘]，烧出一条通路。","[Right-Click] [Brown Thorns] with the [Lamp of Cinders] to burn a path through.",icon=tf+"lamp_of_cinders",click="right",replace=tf+"burnt_thorns")
    shot(c,"敲掉 [烧焦荆棘] 即可通行；随身带着这盏灯后，荆棘高地的酸雨也不会再伤到你。","Clear the [Burnt Thorns] to pass. Carrying the lamp also protects you from the highland acid rain.",hide=(2,1,2,2,2,2),success=True)
    finish()

    start("magic_beans",tf+"magic_beans","从肥沃泥土登云","Growing a Giant Beanstalk",5,.72)
    put(c,tf+"uberous_soil")
    box((1,6,1,3,6,3),"white_wool")
    box((2,2,2,2,5,2),tf+"huge_stalk")
    shot((2,6,2),"击败巨魔或翻找洞穴宝箱可获得 [魔豆]；上方白色层示意云岛，先找准云的位置。","Obtain [Magic Beans] from trolls or cave chests. The white layer marks the cloud overhead—spot it first.",(1,6,1,3,6,3))
    shot(c,"在云岛下方找到 [肥沃泥土]，确认正上方畅通无阻，再手持 [魔豆] [右键] 种下。","Find [Uberous Soil] beneath the cloud, make sure the path straight up is clear, and [Right-Click] it with [Magic Beans].",c,icon=tf+"magic_beans",click="right")
    shot((2,4,2),"沿着长出的 [巨型豆茎] 一路爬上云中楼阁，去寻找巨人矿工。","Climb the [Huge Stalk] up to the cloud cottage to find the Giant Miner.",(2,2,2,2,5,2),success=True)
    finish()

    def frame(key,item,cn,en,material,tool,place,location,action,activate,last,result):
        start(key,item,cn,en,6,.81)
        feet=(1,1,2,4,1,2)
        sides=[(1,2,2,1,4,2),(4,2,2,4,4,2),(1,5,2,4,5,2)]
        for part in [feet,*sides]:
            box(part,material)
        shot(c,place,location,feet)
        shot((1,3,2),"搭起两侧门柱并封顶；示例外框宽 4 高 5，内部留出 2×3 空间。","Build both pillars and cap the top; this 4×5 frame leaves a 2×3 interior opening.",*sides)
        shot(c,action,activate,icon=tool,click="right")
        shot(u,last,result,success=True)
        finish()

    frame("aether_gate","aether:cold_aercloud","萤石门通往天境","Building an Aether Portal","glowstone","water_bucket",
          "用 [萤石] 铺出底边，整圈门框都使用 [萤石]。","Lay a base of [Glowstone]—the entire portal frame is built from it.",
          "手持 [水桶] [右键] 门框内侧倒水。","[Right-Click] inside the frame with a [Water Bucket].",
          "等传送门面亮起后再穿过去，记得记下另一端的坐标。","Step through once the portal activates, and mark the far side.")
    frame("garden_gate","undergarden:catalyst","石砖与深园催化石","Building an Undergarden Portal","stone_bricks","undergarden:catalyst",
          "在主世界用普通 [石砖] 铺好门框底边。","Start in the Overworld with a base of ordinary [Stone Bricks].",
          "手持 [深园催化石]，[右键] 底边朝向门内的顶面。","[Right-Click] the top face of the bottom rail with the [Catalyst].",
          "传送门成型后即可踏入深园；若没点亮，先检查门内是否有方块阻挡。","Step into the Undergarden once it lights; if nothing happens, check for blocks inside the frame.")

    start("crack_bedrock","kubejs:bedrock_breaker","基岩破坏者与下界","Breaking Bedrock to the Nether")
    box((0,1,0,4,1,4),"bedrock")
    shot(c,"前往月球或暮色森林，在基岩层中选定一块 [基岩]。","Go to the Moon or the Twilight Forest and pick one block of [Bedrock].",(0,1,0,4,1,4))
    shot(c,"手持 [基岩破坏者] [右键] 这块 [基岩] 一次，留意出现的裂纹。","[Right-Click] the [Bedrock] once with the [Bedrock Breaker] and watch for cracks.",icon="kubejs:bedrock_breaker",click="right")
    shot(c,"每次点击间隔至少 8 刻，连续 [右键] 同一格；超过 60 刻未操作会重置进度。","Wait at least 8 ticks between clicks on the same block—pausing over 60 ticks resets progress.",icon="kubejs:bedrock_breaker",click="right")
    shot(c,"第 3 次命中后会打开通往下界的通路，动身前先备好回程物资。","The third strike opens the passage to the Nether. Pack return supplies before jumping in.",icon="kubejs:bedrock_breaker",click="right",success=True)
    finish()

    start("deep_two","aether:sentry_stone","岗哨平台前往深境二层","Portal to Deep Realm II")
    box((1,1,1,3,1,3),"aether:sentry_stone")
    put(u,"aether_redux:sentry_base")
    shot(c,"先在主世界备齐 9 块 [岗哨石]、1 块 [岗哨基石] 和一张 [变量卡]。","In the Overworld, gather 9 [Sentry Stone]s, 1 [Sentry Base], and a [Variable Card].",icon="integrateddynamics:variable")
    shot(c,"铺满 3×3 的 [岗哨石]，注意正中央也要铺上。","Lay a solid 3×3 platform of [Sentry Stone], including the center.",(1,1,1,3,1,3))
    shot(u,"把 [岗哨基石] 叠放在正中央的上方。","Place the [Sentry Base] directly on top of the center block.",u,turn=35)
    shot(u,"先空手按住 [潜行] 并 [右键] 预览；确认无误后站近些，手持 [变量卡] [右键] [岗哨基石]。","[Sneak] + [Right-Click] empty-handed to preview; once confirmed, stand close and [Right-Click] the [Sentry Base] with the [Variable Card].",icon="integrateddynamics:variable",click="right",success=True)
    finish()

    start("rift","midnight:rift_placer","开启深境三层裂隙","Opening a Deep Realm III Rift")
    put(c,"stone")
    shot(c,"拿到普通 [裂隙放置器] 后，先按 JEI 中的激活配方对它进行加工。","After obtaining a regular [Rift Placer], process it with the activation recipe in JEI.",c,icon="midnight:rift_placer")
    shot(c,"确认已是激活版本后，手持它对准任意方块 [右键] 开启裂隙。","Verify that it is activated, then [Right-Click] a block with it to open a rift.",icon="midnight:rift_placer",click="right")
    shot(c,"穿过裂隙即可进入深境三层；每次使用后约有 10 秒冷却。","Step through into Deep Realm III. Allow about 10 seconds of cooldown before reusing it.",success=True)
    finish()

    start("end_gate","slashblade_sendims:blessing_petals","深境一层的末地要塞","Deep Realm I End Stronghold",7,.84)
    rim=[]
    for x in range(2,5):
        for p,face in [((x,1,1),"south"),((x,1,5),"north"),((1,1,x),"east"),((5,1,x),"west")]:
            put(p,"end_portal_frame",facing=face,eye="false" if p==(3,1,1) else "true")
            rim.append(p)
    shot((3,1,1),"在深境一层掷出 [末影之眼] 追踪要塞，找到末地传送门房间。","Throw [Eye of Ender] in Deep Realm I to track down the stronghold portal room.",*rim,icon="ender_eye")
    shot((3,1,1),"动身前先将 [祝福之花] 佩戴到饰品栏，仅放在背包里无法穿过传送门。","Equip [Blessing Petals] in a Curios slot first—simply carrying it in your inventory will not let you enter.",icon="slashblade_sendims:blessing_petals")
    shot((3,1,1),"把 [末影之眼] 填入空余的 [末地传送门框架]，待门面亮起后即可进入末地。","Insert [Eye of Ender] into the empty [End Portal Frame]s, then step in once the portal lights.",icon="ender_eye",click="right",success=True)
    finish()

    start("bee_gate","slashblade_sendims:the_nectar_quest","从蜂巢进入黄蜂领域","Entering the Bumblezone")
    box((2,1,3,2,3,3),"oak_log")
    put(u,"bee_nest",facing="north")
    shot(u,"先在饰品栏戴好 [流金滴萃]，再去寻找自然生成的 [蜂巢]。","Equip [The Nectar Quest] in a Curios slot first, then find a [Bee Nest].",(2,1,3,2,3,3),u,icon="slashblade_sendims:the_nectar_quest")
    shot(u,"整备好补给后，朝 [蜂巢] 掷出一颗 [末影珍珠] 即可传送进入。","Stock up on supplies and throw an [Ender Pearl] at the [Bee Nest] to enter.",icon="ender_pearl",click="right")
    shot(u,"进入后先确认回程方式；永恒圣所的战斗难度较高，建议装备成型后再挑战。","Check your exit route first. Sanctum encounters are tough, so save them until your gear is ready.",success=True)
    finish()

    start("flower_nest","bee_nest","在花旁催熟树苗","Growing Trees with Bee Nests",5,.8)
    box((0,1,0,4,1,4),"grass_block")
    put((1,2,2),"dandelion")
    put(u,"oak_sapling")
    box((2,3,2,2,4,2),"oak_log")
    box((1,5,1,3,5,3),"oak_leaves",persistent="true")
    put((2,3,1),"bee_nest")
    shot(u,"在鲜花两格内种下 [橡树树苗]、[白桦树苗] 或 [樱花树苗]。","Plant an [Oak Sapling], [Birch Sapling], or [Cherry Sapling] next to a flower.",(0,1,0,4,1,4),(1,2,2),u)
    shot(u,"确认树苗上方空间充足，手持 [骨粉] [右键] 催熟。","Leave plenty of headroom above and [Right-Click] it with [Bone Meal].",icon="bone_meal",click="right")
    shot(u,"树苗会迅速长成完整的树木。","The sapling grows into a full tree.",(2,3,2,2,4,2),(1,5,1,3,5,3),replace="oak_log",ticks=50)
    shot((2,3,1),"树干旁有几率顺带生成 [蜂巢]；如果这次没出，再多种几棵试试。","A [Bee Nest] has a chance to generate on the trunk—if none appears, try growing another tree.",(2,3,1),success=True)
    finish()


    start("electric_steel",ad+"coal_generator","燃煤发电与电力高炉","Generating Power for Steel")
    put(c,ad+"coal_generator")
    put(right,ad+"etrionic_blast_furnace")
    shot(c,"放下 [燃煤发电机]，把 [煤炭] 或 [木炭] 放入燃料槽开始发电。","Place a [Coal Generator] and load [Coal] or [Charcoal] into its fuel slot.",c,icon="charcoal",click="right")
    shot(c,"需要充电的物品可以放进充电槽，这里以 [扫描器] 为例。","Rechargeable items—such as a [Scanner]—go into the charging slot.",icon="scannable:scanner")
    shot(right,"把 [电力高炉] 接上电源，确认高炉的能量条已经开始充能。","Connect the [Etrionic Blast Furnace] to power and verify that its energy bar is filling.",right,turn=30)
    shot(right,"在输入区一边放入 [铁锭]，另一格放入 [煤炭] 或 [木炭]。","Place an [Iron Ingot] in one input slot and [Coal] or [Charcoal] in the other.",icon="iron_ingot",click="right")
    shot(right,"等待冶炼进度走完，就能取出 [钢锭]。","Wait for smelting to finish, then collect your [Steel Ingot].",icon="thermal:steel_ingot",success=True)
    finish()

    start("carbon_dust","kubejs:high_carbon_iron_dust","锤碎、混合与烧制","Crushing and Smelting Steel")
    put(left,"tetra:basic_workbench")
    put(c,"crafting_table")
    put(right,"blast_furnace")
    shot(left,"在 [Tetra 加工台] 用石级或更高的 [Tetra 锤]，分别将 [铁锭] 和 [木炭] 锤碎。","At a [Tetra Workbench], crush [Iron Ingot] and [Charcoal] separately using a stone-tier or better [Tetra Hammer].",left,icon="iron_ingot",click="right")
    shot(c,"将 1 份 [铁粉] 与 2 份 [木炭粉] 无序合成，制得 [高碳铁粉]。","Combine 1 [Iron Dust] with 2 [Charcoal Dust] shapelessly to make [High Carbon Iron Dust].",c,icon="nuclearcraft:charcoal_dust")
    shot(right,"把 [高碳铁粉] 放进普通 [高炉]，加入燃料直接烧制。","Place the [High Carbon Iron Dust] and fuel into a vanilla [Blast Furnace].",right,icon="kubejs:high_carbon_iron_dust",click="right")
    shot(right,"烧好后取出 [钢锭]；这条路线完全不需要供电。","Collect the [Steel Ingot]—this route requires no electricity at all.",icon="thermal:steel_ingot",success=True)
    finish()

    for key,machine,cn,en,liquid,in_cn,in_en,out,out_cn,out_en,tip,note in [
        ("refine_fuel","fuel_refinery","燃油精炼","Refining Rocket Fuel","ad_astra:oil_bucket","备好 3 桶 [石油桶]，刚好足够一次火箭发射。","Prepare 3 [Oil Bucket]s—enough fuel for one launch.","ad_astra:fuel_bucket","在输出侧用 [铁桶] 取走 [燃油桶]，再给火箭加满油。","Draw [Fuel Bucket]s from the output side with an empty [Bucket], then fuel your rocket.","发射前别忘了核对火箭油量，并提前做好返程规划。","Check your rocket's fuel gauge and plan your return trip before liftoff."),
        ("load_oxygen","oxygen_loader","装填氧气罐","Filling Oxygen Cans","water_bucket","从输入端放入 [水桶]，机器会自动把水电解为氧气。","Feed [Water Bucket]s into the input slot so the machine converts water into oxygen.","ad_astra_giselle_addon:oxygen_can","将 [氧气罐] 放进氧气输出槽，等完全充满再取回。","Place an [Oxygen Can] in the oxygen output slot and wait until it is full.","戴好附有「太空呼吸」的头盔，出发前再次核对氧量；去金星还需准备耐火。","Wear a \"Space Breathing\" helmet and double-check your oxygen—and bring fire resistance for Venus.")]:
        start(key,ad+machine,cn,en)
        put(c,ad+machine)
        put(left,ad+"coal_generator")
        put(right,"iron_block")
        shot(c,"先放下机器并接通电源，确认能量条已有电量。","Place the machine, connect power, and confirm its energy bar is charged.",c,left)
        shot(c,in_cn,in_en,icon=liquid,click="right")
        shot(right,"[铁块] 示意外部储罐位置；需在机器界面把相邻面设为自动抽入，从外部强推无法输入。","The [Block of Iron] marks an external tank—set that face to auto-pull inside the machine, as external pushing will not work.",right,turn=35)
        shot(c,out_cn,out_en,icon=out)
        shot(c,tip,note,success=True)
        finish()

    start("meteorite","confluence:meteorite_ingot","在月面开采陨石矿","Mining Lunar Meteorites")
    box((0,1,0,4,2,4),ad+"moon_stone")
    box((1,2,1,3,2,3),"air")
    box((1,1,1,3,1,3),terra+"meteorite_ore")
    put((4,3,2),"furnace")
    shot((0,2,2),"在月球地表寻找陨石坑，探索前先确认随身氧气充足。","Search the Moon's surface for craters, and check your oxygen reserves first.",(0,1,0,4,2,4))
    shot((1,1,2),"千万别直接踩在 [陨石矿] 上，会被灼伤着火；站在坑沿安全开采。","Don't step on [Meteorite Ore]—it sets you on fire. Mine it safely from the rim.",icon="",click="left",drop=terra+"raw_meteorite")
    shot((4,3,2),"将采到的 [粗陨铁] 放进 [熔炉]，烧制成 [陨铁锭]。","Smelt [Raw Meteorite] in a [Furnace] to produce [Meteorite Ingot]s.",(4,3,2),icon=terra+"meteorite_ingot",success=True)
    finish()

    start("wormhole","wormhole:portal_stabilizer","虫洞门框与目标坐标","Wormhole Frame and Targets",6,.8)
    frame_parts=[(1,2,2,1,4,2),(4,2,2,4,4,2),(2,5,2,3,5,2)]
    for part in frame_parts:
        box(part,"wormhole:portal_frame")
    put(c,"wormhole:portal_stabilizer")
    put(right,"wormhole:basic_target_cell")
    put((2,1,3),ad+"coal_generator")
    shot(c,"在门框底边放下 [传送门稳定器]，旁边紧接 [基础目标单元] 或 [高级目标单元]。","Place a [Portal Stabilizer] along the bottom edge with a [Basic Target Cell] or [Advanced Target Cell] beside it.",c,right)
    shot((1,3,2),"用 [传送门框架] 围出两侧与顶部；四个角可以留空，门框尺寸也能按需调整。","Enclose the sides and top with [Portal Frame]—corners are optional and the size is flexible.",*frame_parts)
    shot(c,"空手 [右键] [传送门稳定器]，即可激活整座门框。","[Right-Click] the [Portal Stabilizer] empty-handed to activate the frame.",icon="",click="right")
    shot(right,"前往目的地，手持 [目标定位仪] [右键] 保存当前位置，回到门前核对坐标。","At your destination, [Right-Click] a [Target Device] to save the position, then return and check the coordinates.",icon="wormhole:target_device",click="right")
    shot(c,"手持已记录坐标的 [目标定位仪] [右键] [传送门稳定器]，将目标写入门框。","[Right-Click] the [Portal Stabilizer] with the programmed [Target Device] to transfer the target.",icon="wormhole:target_device",click="right")
    shot(c,"核对维度和坐标无误后，接通电源即可开启虫洞传送门。","Verify the dimension and coordinates, then supply power to open the wormhole portal.",(2,1,3),success=True)
    finish()

    sg="sgjourney:"
    start("milky_way",sg+"sandstone_cartouche","王名圈、DHD 与手动拨号","Cartouche, DHD, and Dialing",9,.66)
    stone,gate,dhd,power=(1,1,2),(4,1,4),(6,1,1),(7,1,3)
    put(stone,sg+"sandstone_cartouche")
    put(gate,sg+"milky_way_stargate")
    put(dhd,sg+"milky_way_dhd")
    put(power,sg+"naquadah_generator_mark_i")
    ring=[]
    for x,y in [(3,1),(5,1),(2,2),(6,2),(1,3),(7,3),(1,4),(7,4),(1,5),(7,5),(2,6),(6,6),(3,7),(4,7),(5,7)]:
        put((x,y,4),sg+"milky_way_ring")
        ring.append((x,y,4))
    shot(stone,"在主世界地表下方几格寻找掩埋的 [银河系星门]，按顺序抄下附近 [砂岩王名圈] 上刻的阿比多斯地址。","Find a buried [Milky Way Stargate] just below the Overworld surface and record the Abydos address from the nearby [Sandstone Cartouche] in order.",stone,ticks=125)
    shot(gate,"将整座 [银河系星门] 和 [银河系 DHD] 搬到空旷场地；此处仅示意相对摆位，门前保持畅通。","Move the full [Milky Way Stargate] and [Milky Way DHD] to open ground—this shows relative layout; keep the gate clear.",gate,*ring,dhd)
    shot(power,"用发电机为星门与 [银河系 DHD] 供电，分别核对两者的电量。","Supply power to both the stargate and the [Milky Way DHD], and check both energy levels.",power)
    shot(dhd,"在 [银河系 DHD] 上依次点选地址符号，最后追加符号 0 并按下中央红色按钮。","On the [Milky Way DHD], dial the address symbols in order, append symbol 0, and press the red center button.",icon="",click="right")
    shot(gate,"若没有 DHD，可用红石信号驱动转环：强度 1～7 顺时针旋转，8～14 逆时针旋转。","Without a DHD, rotate the ring with redstone: signal 1–7 turns clockwise, and 8–14 turns counterclockwise.",icon="redstone",turn=30)
    shot((4,7,4),"对准目标符号后给 15 强度信号，再断电归 0 完成锁定；逐个锁完后最后再选符号 0——断电归 0 与符号 0 是两码事。","Line up each symbol, pulse signal 15, then drop to 0 to lock. Dial symbol 0 last—dropping power is not the same as dialing 0.",ticks=145,success=True)
    finish()

    start("aggregation","dustandash:integrated_block","聚合框架与投料顺序","Assembly Frames and Input Order",7,.82)
    core=(3,3,3)
    put(core,"dustandash:integrated_block")
    put((3,1,3),"beacon")
    shot(core,"[聚合方块] 会严格按吸入顺序匹配配方；可先供红石信号暂停吸入，对照 JEI 排好材料。","The [Integrated Block] matches recipes by exact intake order. Pause it with redstone first and sort materials using JEI.",core,icon="redstone")
    for tier,offsets,cn,en in [
        (1,[(1,0),(-1,0),(0,1),(0,-1)],"[一级聚合框架] 紧贴中心 [聚合方块] 的东南西北四面。","Place [Tier 1 Assembly Frame] directly against all four cardinal sides of the center."),
        (2,[(1,1),(1,-1),(-1,1),(-1,-1)],"保持一级不变，用 [二级聚合框架] 补齐四个斜角。","Keep Tier 1 in place and fill all four diagonal corners with [Tier 2 Assembly Frame]."),
        (3,[(2,0),(-2,0),(0,2),(0,-2)],"[三级聚合框架] 放在四个正方向外侧两格；三层必须同高，且低级框架缺一不可。","Place [Tier 3 Assembly Frame] two blocks out along each cardinal axis—all tiers stay level, and lower tiers must be complete.")]:
        parts=[(3+x,3,3+z) for x,z in offsets]
        for p in parts:
            put(p,f"dustandash:integrated_frame_{tier}")
        shot(parts[0],cn,en,*parts)
    shot((3,1,3),"在中心正下方第二格放一座 [信标]（中间留空一格），每次合成即可额外多产出一份。","Place a [Beacon] two blocks below the center (leaving a 1-block gap) to gain one bonus output per craft.",(3,1,3),turn=60)
    shot(core,"撤去红石信号，按配方顺序逐件扔入材料——等前一件被吸入后再扔下一件，最后从顶部收取成品。","Remove the redstone signal and toss items in recipe order—wait for each to absorb before dropping the next, then collect above.",success=True,ticks=120)
    finish()

    start("dust_fall","dustandash:dust_source","让灰尘落在木板上","Catching Dust on Planks")
    put(c,"oak_planks")
    put((2,4,2),"dustandash:dust_source")
    put(u,"dustandash:dust")
    shot(c,"先铺一层 [木板] 等表面粗糙的方块作为落点。","Place a rough-surfaced block such as [Planks] below to catch the dust.",c)
    shot((2,4,2),"将 [灰尘源] 对准 [木板] 正上方摆放，中间保持留空。","Position the [Dust Source] directly above the [Planks] with open air between them.",(2,4,2))
    shot(u,"稍等片刻，[灰尘] 就会在表面堆积；若没有生成，检查落点材质及中间有无遮挡。","Wait for [Dust] to settle on the surface. If none forms, check the landing block and clear any obstructions.",u,success=True)
    finish()


    start("compression",air+"ingot_iron_compressed","从首批压缩铁到压力室","First Compressed Iron & Chamber",5,.87)
    box((1,1,1,3,3,3),air+"pressure_chamber_wall")
    put(u,"air")
    put((1,2,2),air+"pressure_chamber_interface",facing="east")
    put((3,2,2),air+"pressure_chamber_interface",facing="east")
    put((2,2,1),air+"pressure_chamber_valve",facing="north")
    put((2,2,3),air+"pressure_chamber_glass")
    shot((2,0,2),"首批需通过 JEI 中 [土星环合金锭] 的爆炸合成获取，会有 20% 的损耗率。","Start with the JEI explosion recipe using [Saturn Ring Alloy Ingot]—expect about a 20% loss rate.",icon="kubejs:saturn_ring_alloy_ingot")
    shot(c,"用首批材料制作压力室组件；以中空 3×3×3 为例，先铺满底面。","Craft pressure chamber parts from your first batch, then lay the floor of a hollow 3×3×3 casing.",(1,1,1,3,1,3))
    shot((1,2,2),"两侧面中央装上 [压力室接口]，一进一出分别朝内与朝外；其余棱角用 [压力室墙壁] 或 [压力室玻璃] 补齐。","Mount [Pressure Chamber Interface]s in opposite face centers (one facing in, one out), and build the edges with [Pressure Chamber Wall] or [Pressure Chamber Glass].",(1,2,1,3,2,3),ticks=125)
    shot((2,2,1),"在面中央放好 [压力室气阀] 对外接气源，封顶后确认多方块已成型。","Place a [Pressure Chamber Valve] facing outward to supply air, seal the roof, and verify formation.",(1,3,1,3,3,3),turn=50)
    shot((1,2,2),"从输入接口送入 [钢锭]，并保持室内压力至少达到 2.0 bar。","Feed [Steel Ingot]s through the input interface at 2.0 bar pressure or higher.",icon="thermal:steel_ingot")
    shot((3,2,2),"加工完成后，从输出接口收取 [压缩铁锭]。","Collect [Compressed Iron Ingot]s from the output interface.",icon=air+"ingot_iron_compressed",success=True)
    finish()

    start("plastic",air+"plastic","从液化石油气到塑料片","From LPG to Plastic Sheets")
    put(left,air+"thermopneumatic_processing_plant")
    put(right,air+"fluid_mixer")
    put((2,1,4),"chest")
    shot(left,"在 [热气动加工机] 加入 [碳化硅粉] 与 1,000 mB 液化石油气，温度不低于 373 K 即可产出 500 mB 液态塑料。","In a [Thermopneumatic Processing Plant], combine [Silicon Carbide Dust] and 1,000 mB LPG at 373 K+ for 500 mB liquid plastic.",left,icon=air+"lpg_bucket",ticks=125)
    shot(right,"另一路线是使用 [流体混合器]：50 mB 生物柴油加 50 mB 液化石油气、2.0 bar 压力，可产出 200 mB 液态塑料与 [灰烬]。","Or use a [Fluid Mixer]: 50 mB biodiesel plus 50 mB LPG at 2.0 bar yields 200 mB liquid plastic and [Ash].",right,ticks=135)
    shot((2,1,4),"把 [导热框架] 装在 [箱子] 上，放入 [熔融塑料桶]，并给成品留出空位。","Attach a [Heat Frame] to a [Chest], place a [Bucket of Molten Plastic] inside, and leave room for output.",(2,1,4),icon=air+"heat_frame",click="right")
    shot((2,1,4),"将温度冷却至 273 K 或以下，即可在箱内收取 [塑料片]。","Cool it down to 273 K or below, then collect the solidified [Plastic Sheet].",icon=air+"plastic",success=True)
    finish()

    start("astral_body","deeprealm_4th:base_container","把宝石制成填充物","Crafting Astral Fillers",6,.89)
    box((1,1,0,4,1,4),"purple_concrete")
    shot((2,1,2),"紫色格子示意 [星界躯体] 的 4×5 盘面；装填前先在背包里加工宝石。","The purple grid represents the 4×5 board of an [Astral Body]. Process your gems in your inventory first.",(1,1,0,4,1,4))
    shot((2,1,2),"在背包用鼠标拿起 [宝石加工剂]，[右键] 点击宝石，成功后先查看词缀。","Pick up a [Gem Processing Agent] on your cursor and [Right-Click] a gem, then inspect its affixes on success.",icon="kubejs:astral_gem_agent_low",click="right")
    shot((2,1,2),"接着拿起 [纸] 并 [右键] 加工好的宝石，即可制成填充物。","Next, pick up [Paper] and [Right-Click] the processed gem to turn it into a filler.",icon="paper",click="right")
    shot((2,1,2),"打开 [星界躯体]，把填充物放进空位中；亮格仅用于示意占位。","Open the [Astral Body] and drop the filler into an empty cell—the lit square marks an example spot.",replace="sea_lantern",success=True)
    finish()

    for kind,title,eng,cn,en,layout,summary,description in [
        ("rune","星界卢恩","Astral Rune","再补入 [卢恩残片] 和 8 块 [紫水晶块]，","Add a [Rune Fragment] and 8 [Block of Amethyst], then ",["XXXXXX"]*6,"6×6 满格盘面，亮格代表四邻齐全的内部格。","A full 6×6 grid—bright cells mark inner slots with all four neighbors."),
        ("frame","星界框架","Astral Frame","再补入 4 个 [投影框架]、4 片 [透星片] 和 16 块 [冰晶合金锭]，","Add 4 [Projection Frame]s, 4 [Astral Lens]es, and 16 [Cryo Alloy Ingot]s, then ",
         ["....XX...."]*2+["XXXXXXXXXX"]+["...XXXX..."]*2+["XXXXXXXXXX"]+["....XX...."]*2,
         "10×8 轮廓盘面，亮格为两条十格长轴并在中央交汇；灰色区域无法放置。","A 10×8 outline where two bright 10-cell axes cross a central hub; gray gaps stay closed.")]:
        width=len(layout[0])
        pad=(width//2,1,0)
        start("astral_"+kind,"kubejs:astral_"+kind,title+"的盘面与迁移",eng+" Board and Transfer",width+2,.72 if width==10 else .85)
        put(pad,"deeprealm_4th:forging_pad")
        dim,bright=[],[]
        for z,row in enumerate(layout):
            for x,mark in enumerate(row):
                if mark!="X":
                    continue
                accent=(z in (2,5)) if kind=="frame" else (0<x<5 and 0<z<5)
                p=(x+1,1,z+2)
                put(p,"sea_lantern" if accent else "purple_concrete")
                (bright if accent else dim).append(p)
        shot(pad,"升级锻造会消耗原有的 [星界躯体]，先确认成品盘面形状再决定是否升级。","Forging consumes your [Astral Body], so inspect the new board shape before upgrading.",pad,icon="deeprealm_4th:base_container")
        shot(bright[0],summary,description,*dim,*bright)
        shot(pad,"在 [锻造皮革垫] 上放入 [星界躯体]、2 个 [神门残片]、4 份 [固相星浆] 与 1 颗 [耀魂结晶]。","On the [Forging Leather Pad], place the [Astral Body], 2 [Gate Fragment]s, 4 [Stabilized Star Slurry], and 1 [Proudsoul Crystal].",icon="elder_bosses:gate_fragment",ticks=125)
        shot(pad,cn+"对照 JEI 核对无误后备好 30 级经验，完成 6 次锻造即可。",en+"check JEI, prepare 30 XP levels, and complete 6 forging clicks.",icon="",click="right",ticks=125)
        shot(bright[0],"原有填充物会随盘面自动迁移：落入关闭格的会改放空位，溢出的在腾出空间后自动取回。","Existing fillers transfer automatically—those on closed cells shift to free slots, and any overflow returns once space opens.",success=True,ticks=125)
        finish()

    mah="riichi_mahjong_forge:"
    start("mahjong",mah+"mahjong_altar","麻将祭坛的番数与产物","Mahjong Altar Payouts",7,.83)
    altar,tile,table,gen=(3,1,3),(3,2,3),(1,1,3),(5,1,3)
    put(altar,mah+"mahjong_altar")
    put(tile,mah+"tile_dragon_white")
    put(table,mah+"mahjong_table_new")
    put(gen,mah+"yaku_generator_tier_1")
    shot(altar,"先放下 [麻将祭坛]，并确保顶部留有空位。","Place a [Mahjong Altar] with open space above it.",altar)
    shot(tile,"把 [白板] 摆放在 [麻将祭坛] 的正上方。","Set a [White Dragon] tile directly on top of the [Mahjong Altar].",tile,icon=mah+"tile_dragon_white",click="right")
    shot(table,"接着在祭坛旁用 [麻将桌] 或 [役种发电机] 完成和牌。","Win a hand nearby using a [Mahjong Table] or [Yaku Generator].",table,gen)
    shot(gen,"[一级役种发电机] 搭配一组对子可计 1 番，祭坛会产出 [红中]。","A pair in a [Tier 1 Yaku Generator] scores 1 han and yields a [Red Dragon] tile.",icon=mah+"tile_dragon_red")
    shot(altar,"补回 [白板] 再试一次：达到 2 番或更高时，就能产出 [红中之魂]。","Replace the [White Dragon] tile and try again—2 han or higher yields a [Mahjong Red Dragon Soul].",icon=mah+"mahjong_red_dragon_soul",success=True)
    finish()

    start("map_teleport","kubejs:map_teleport_powder","地图传送仪式","Map Teleportation Ritual")
    base = (1,1,1,3,1,3)
    box(base,"stone_bricks")
    put(u,"chiseled_stone_bricks")
    shot(c,"目标超过 3000 格时，需要用仪式传送。先用 9 块 [石砖] 铺满 3×3 的底座。",
         "Beyond 3,000 blocks, travel by ritual. Lay nine [Stone Bricks] in a solid 3×3 square.",
         base,icon="stone_bricks",ticks=110)
    shot(u,"在正中央的石砖上再放 1 块 [雕纹石砖]，下方的石砖要保留。",
         "Place one [Chiseled Stone Bricks] block on top of the middle brick. Keep the brick underneath.",
         u,icon="chiseled_stone_bricks",click="right",turn=45)
    shot(u,"进入地图所标记的维度，主手拿 [结构羽毛笔] 生成的 [地图]。普通地图没有传送目标。",
         "In the target dimension, hold the [Map] made by the [Structure Quill] in your main hand. Ordinary maps have no destination.",
         icon="filled_map",ticks=115)
    shot(u,"副手拿 [地图传送粉]。用末影珍珠、耀魂碎片、荧石粉和红石粉各 1 份无序合成。",
         "Hold [Map Teleport Powder] in your offhand. Craft it in any order with an Ender Pearl, a Proud Soul, Glowstone Dust and Redstone Dust.",
         icon="kubejs:map_teleport_powder",ticks=135)
    shot(u,"站直并 [右键] 顶部的 [雕纹石砖] 启动仪式。潜行右键只会预览。",
         "Stand upright and [Right-Click] the [Chiseled Stone Bricks] to start. Sneak-clicking only shows a preview.",
         icon="filled_map",click="right",turn=-45,ticks=105)
    shot(u,"蓄能约 2 秒，保持双手物品不变，留在核心 6 格内。成功后消耗 1 份粉，地图和祭坛都能再用。",
         "Stay within 6 blocks and keep both items in hand for about 2 seconds. A successful trip uses one powder. Reuse the map and altar.",
         success=True,ticks=135)
    finish()
