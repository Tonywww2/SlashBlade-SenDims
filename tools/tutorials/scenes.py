"""Ponder templates and bilingual storyboards. Requires nbtlib."""
import gzip
import io
import json
import sys
from pathlib import Path
from nbtlib import Byte, Compound, File, Int, List, String

sys.dont_write_bytecode = True
from routes import add_routes

here = Path(__file__).resolve().parent
assets = here.parents[1] / "src/main/resources/assets/sdbf_guide"
pack = assets
scenes = []
zh, en = {}, {}

def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.parent.name == "lang" and path.exists():
        # Native guide strings and key bindings share the same language file.
        data = {**json.loads(path.read_text(encoding="utf8")), **data}
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf8")

def full(name):
    return name if not name or ":" in name else "minecraft:" + name

def structure(path, blocks, n):
    palette, entries = [], []
    for (x,y,z), (name, props, data) in sorted(blocks.items(), key=lambda b: b[0][1]):
        state = Compound(Name=String(full(name)))
        if props:
            state["Properties"] = Compound({k: String(v) for k,v in props.items()})
        if state not in palette:
            palette.append(state)
        block = Compound(pos=List[Int]([x,y,z]), state=Int(palette.index(state)))
        if data:
            block["nbt"] = data
        entries.append(block)
    nbt = File({"DataVersion":Int(3465), "size":List[Int]([n,max(p[1] for p in blocks)+1,n]),
                "palette":List[Compound](palette), "blocks":List[Compound](entries), "entities":List[Compound]()})
    buf = io.BytesIO()
    nbt.write(buf)
    path.parent.mkdir(exist_ok=True, parents=True)
    path.write_bytes(gzip.compress(buf.getvalue(),mtime=0))

def box(bounds, name, data=None, **props):
    x,y,z,X,Y,Z = bounds
    for a in range(x,X+1):
        for b in range(y,Y+1):
            for c in range(z,Z+1):
                blocks[a,b,c] = (name,props,data)

def put(p, name, data=None, **props):
    box((*p,*p),name,data,**props)

def start(key, item, title, english, n=5, scale=1.0):
    global blocks, prefix, shots
    blocks, shots = {}, []
    box((0,0,0,n-1,0,n-1),"smooth_stone")
    prefix = "sdbf_guide.ponder." + key + "."
    zh[prefix+"header"], en[prefix+"header"] = title, english
    scenes.append(dict(id=key,item=full(item),title=english,size=n,scale=scale,shots=shots))

def shot(at, cn, english, *show, icon=None, click="", ticks=100, **kw):
    if icon is not None:
        kw["icon"] = full(icon)
    for key in ("mob","drop","replace"):
        if key in kw and kw[key] != "stand":
            kw[key] = full(kw[key])
    shots.append(dict(at=at, text=english, show=show, click=click, ticks=ticks, **kw))
    k = prefix + "text_" + str(len(shots))
    zh[k], en[k] = cn.replace("%", "%%"), english.replace("%", "%%")

def finish():
    scene = scenes[-1]
    structure(assets / "ponder" / (scene["id"] + ".nbt"), blocks, scene["size"])

# The original storyboard points at (2,1,2). The service pattern is AAA/AAA/AAA at y=-1.
for key, floor, core in [("portal_ritual","tofucraft:blocktofugrilled","moss_block"),
                         ("return_ritual","obsidian","crying_obsidian")]:
    blocks = {}
    box((0,0,0,4,0,4),"smooth_stone")
    box((1,0,1,3,0,3),floor)
    put((2,1,2),core)
    structure(pack / "ponder" / (key+".nbt"), blocks, 5)
for lang, a, b in [
    ("zh_cn","在主世界铺出 3×3 的 [烤豆腐块]（共 9 块），再把 [苔藓块] 放在正中央上方。",
     "抵达目标维度后，找到 3×3 的 [黑曜石] 平台，正中央上方放着一块 [哭泣的黑曜石]。"),
    ("en_us","Lay a solid 3×3 floor of [Grilled Tofu Block] in the Overworld, then place a [Moss Block] above the center.",
     "At your destination, find the 3×3 [Obsidian] platform with [Crying Obsidian] sitting above the center.")]:
    write(pack / "lang" / (lang+".json"), {"sdbf_guide.ponder.portal_ritual.text_1":a,
                                          "sdbf_guide.ponder.return_ritual.text_1":b})

c,u=(2,1,2),(2,2,2)
start("bonsai","bonsaitrees3:bonsaipot","让盆栽自动伐木","Automating a Bonsai Pot")
put(c,"chest",facing="south")
put(u,"bonsaitrees3:bonsaipot")
shot(c,"先放好一个留有空位的 [箱子]，上方记得空出一格。","Start with a [Chest] that has free slots, and leave space above it.",c)
shot(u,"把 [盆栽盆] 直接放在 [箱子] 上方，再放入合适的土壤和树苗。","Place the [Bonsai Pot] directly on top of the [Chest], then add soil and a matching sapling.",u,icon="oak_sapling",click="right")
shot(u,"将一把 [斧] 放进盆内的工具槽，耐久耗尽后记得及时更换。","Put an [Axe] into the pot's tool slot, and replace it once it breaks.",icon="stone_axe")
shot(u,"把 [漏斗] 装进盆内的输出槽即可，不用在盆和 [箱子] 之间额外放 [漏斗]。","Place a [Hopper] inside the pot's output upgrade slot—no extra [Hopper] is needed between the pot and the [Chest].",icon="hopper")
shot(c,"等一轮生长结束后，打开下方 [箱子] 检查木材；若没有产出，先核对 [斧] 耐久和箱内空位。","After a growth cycle, check the [Chest] for logs. If nothing arrives, check your [Axe] and available space.",icon="oak_log",success=True)
finish()

start("villagers","easy_villagers:villager","收纳村民与选择职业","Moving Villagers and Picking Jobs")
put((1,1,2),"fletching_table")
put((3,1,2),"lectern",facing="south")
shot((2,0,2),"空手按住 [潜行] 并 [右键] 村民，就能把他收进背包随身携带。","With an empty hand, [Sneak] + [Right-Click] a villager to pick them up into your inventory.",mob="villager",icon="",click="sneak right")
shot((1,1,2),"让未锁定职业的村民靠近 [制箭台]，就能刷出用 [木棍] 换 [绿宝石] 的交易。","Pair an unlocked villager with a [Fletching Table] to look for a [Stick]-to-[Emerald] trade.",(1,1,2),icon="stick")
shot((3,1,2),"想刷 [附魔书] 可以改用 [讲台]；记得先挑好交易再成交，一旦交易就会锁定职业。","Use a [Lectern] for [Enchanted Book] offers instead. Always check the trades first, as one trade locks the job.",(3,1,2),icon="enchanted_book")
finish()

start("trader","easy_villagers:trader","配置村民交易所","Setting Up a Trader")
put(c,"easy_villagers:trader",facing="south")
shot(c,"先放好 [村民交易所]，并准备一名可就业的村民和对应的工作站。","Place a [Trader], and prepare an employable villager along with a workstation.",c)
shot(c,"先将村民放入 [村民交易所]，再把工作站装进去。","Insert the villager into the [Trader] first, then add the workstation.",icon="easy_villagers:villager",click="right")
shot(c,"以 [讲台] 为例，打开交易界面；首次成交前先看清 [附魔书] 种类和价格。","With a [Lectern] installed, open the trade screen and review the [Enchanted Book] and price before trading.",icon="lectern",click="right",success=True)
finish()

start("breeder","easy_villagers:breeder","使用村民繁殖所","Running a Villager Breeder")
put(c,"easy_villagers:breeder",facing="south")
shot(c,"放下 [繁殖所]，先准备好两名成年村民。","Place a [Breeder] and bring two adult villagers.",c,icon="easy_villagers:villager")
shot(c,"把两名村民装入 [繁殖所]，再打开界面放入 [面包] 等食物。","Insert both adults into the [Breeder], then open it and supply food such as [Bread].",icon="bread",click="right")
shot(c,"记得给输出槽留出空位，等繁殖完成后就能取出幼年村民。","Keep the output slots clear so you can collect the baby villager once breeding finishes.",icon="easy_villagers:villager",success=True)
finish()

start("tofu_press","tofucraft:blocktofuishi","豆腐的两段锻打","Two-Stage Tofu Forging")
a,b,d=(1,1,2),(2,1,2),(3,1,2)
put(a,"tofucraft:blocktofukinu")
put(b,"tetra:basic_workbench")
put(d,"tofucraft:blocktofuishi")
shot(a,"先准备 [嫩豆腐块] 或 [豆腐块]；如果手头已有 [石豆腐块]，直接做第二段锻打即可。","Start with [Kinu Tofu Block] or [Momen Tofu Block]—or jump to the second stage if you already have [Ishi Tofu Block].",a)
shot(b,"打开 [Tetra 加工台]，把豆腐块放入中央并选择锻打，需要至少 2 级的 [Tetra 锤]。","Open a [Tetra Workbench], place the tofu block in the center, and hammer it using a tier 2 or better [Tetra Hammer].",b,icon="tofucraft:blocktofukinu",click="right")
shot(d,"第一段锻打会得到 [石豆腐块]，先确认产物再继续下一步。","The first pass yields an [Ishi Tofu Block]. Verify the result before moving on.",d,icon="tofucraft:blocktofuishi")
shot(b,"把 [石豆腐块] 再放回中央锻打一次，就能获得 [钢豆腐]。","Hammer the [Ishi Tofu Block] a second time to forge [Metal Tofu].",icon="tofucraft:tofumetal",success=True)
finish()

start("deep_gate","biomemakeover:cracked_bricks","前往深境一层","Entering Deep Realm I")
box((1,1,1,3,1,3),"biomemakeover:cracked_bricks")
put(u,"bricks")
shot(c,"在主世界铺满 3×3 的 [裂纹砖块]，注意正中央也要铺上。","In the Overworld, lay a solid 3×3 base of [Cracked Bricks], including the center.",(1,1,1,3,1,3))
shot(u,"在正中央上方再放一块 [红砖块]，整个结构共需 10 个方块。","Place a single [Bricks] block on top of the center—10 blocks in total.",u,turn=45)
shot(u,"空手按住 [潜行] 并 [右键] [红砖块]，可预览结构并排查缺漏的方块。","[Sneak] + [Right-Click] the [Bricks] empty-handed to preview the pattern and spot missing blocks.",icon="",click="sneak right")
shot(u,"起身并手持 [深境证章] [右键] [红砖块]，即可前往深境一层；别忘了带 [木棍] 留作返程。","Stand up and [Right-Click] the [Bricks] with your [Deep Realm Certificate] to travel. Bring a [Stick] for the return trip.",icon="slashblade_sendims:deeprealm_certificate",click="right",success=True)
finish()

start("platform","industrial_platform:industrial_platform","预览与展开工业平台","Previewing an Industrial Platform",7,.78)
p=(3,1,3)
box((1,1,1,5,1,5),"deepslate_tiles")
for x in range(1,6):
    for z in range(1,6):
        put((x,1,z),"light_gray_concrete" if (x+z)%2 else "white_concrete")
box((1,2,1,5,3,5),"stone")
put(p,"industrial_platform:industrial_platform",type="checkerboard_light")
shot(p,"先把 [工业平台] 放在目标地面高度，此处用缩小局部示意展开范围。","Place the [Industrial Platform] at your target floor level; this scene shows a scaled-down cutaway.",p)
shot(p,"站立状态下手持 [填充调节器] 或扳手 [右键] 它，可以切换样式并查看边界范围。","While standing, [Right-Click] it with a [Fill Adjuster] or wrench to cycle styles and inspect the boundary.",icon="industrial_platform:fill_adjuster",click="right")
shot(p,"空手按住 [潜行] 并 [右键] 打开搭建界面，仔细核对平台尺寸与上下填充层数。","[Sneak] + [Right-Click] empty-handed to open the build menu and verify the dimensions and fill layers.",icon="",click="sneak right")
shot(p,"展开前先搬走范围内的设备和 [箱子]，随后放入材料点「搭建」，或用合规石料直接 [右键] 展开。","Clear nearby machines and [Chest]s first, then supply materials and click \"Build\"—or [Right-Click] with a valid stone.",icon="stone",click="right",ticks=130)
shot(p,"不设额外填充时，棋盘格只会铺出与 [工业平台] 同高的一层地面。","With no extra fill, the checkerboard generates as a single layer flush with the [Industrial Platform].",(1,1,1,2,1,5),(4,1,1,5,1,5),(3,1,1,3,1,2),(3,1,4,3,1,5),replace="white_concrete")
shot((2,3,2),"此处对比向上填充 2 格后的占用体积；铺设前务必检查上下方空间，完工后记得补光。","Here is the space taken by two upper fill layers. Check clearance above and below before building, and light it up afterward.",(1,2,1,5,3,5),turn=45,success=True)
finish()

start("logic_storage","integratedterminals:part_terminal_storage","把箱子接入存储终端","Linking Storage to a Terminal")
put((1,1,1),"chest",facing="south")
put((3,1,1),"barrel",facing="up")
for index, v in enumerate((a,b,d,(3,1,3))):
    tag = Compound(realCable=Byte(1))
    if v != b:
        terminal = v == (3,1,3)
        part = Compound(__side=String("south" if terminal else "north"),
                        __partType=String("integratedterminals:terminal_storage" if terminal else "integratedtunnels:interface_item"),
                        id=Int(index + 1))
        tag["partContainer"] = Compound(parts=List[Compound]([part]))
    put(v,"integrateddynamics:cable",tag)
shot((1,1,1),"先准备两个容器，并在左侧 [箱子] 里放一根 [木棍]，方便稍后验收。","Set down two containers and leave a [Stick] in the left [Chest] for testing.",(1,1,1),(3,1,1),icon="stick")
shot(a,"把 [物品接口] 贴在 [箱子] 外侧，确保接口朝向 [箱子]。","Attach an [Item Interface] to the [Chest], facing inward toward it.",a,icon="integratedtunnels:part_interface_item",click="right")
shot(d,"右侧的 [木桶] 同样需要独立的 [物品接口]，只接 [逻辑线缆] 无法读取里面的物品。","Mount a second [Item Interface] on the [Barrel]—a [Logic Cable] alone cannot read its contents.",d,icon="integratedtunnels:part_interface_item",click="right")
shot(b,"用 [逻辑线缆] 将两个 [物品接口] 连在同一条网络上。","Connect both [Item Interface]s into one network using [Logic Cable].",b,icon="integrateddynamics:cable")
shot((3,1,3),"在空闲的线缆面上装好 [存储终端]，打开搜索 [木棍]；如果漏了某个容器，回头检查对应接口。","Install the [Storage Terminal] on a free cable face and search for the [Stick]. If a container is missing, check its interface.",(3,1,3),icon="integratedterminals:part_terminal_storage",click="right",success=True)
finish()

start("ae_basics","ae2:storage_bus","搭建最小 ME 仓储网络","Building a Minimal ME Network")
put(a,"barrel",facing="up")
put(d,"ae2:crystal_resonance_generator")
put(b,"ae2:cable_bus",Compound(cable=Compound(id=String("ae2:fluix_glass_cable")),
                              west=Compound(id=String("ae2:storage_bus")),
                              south=Compound(id=String("ae2:terminal"))))
shot(d,"先放下 [水晶共振发电机]（同一 ME 网络仅能放一台）；需要更多供电时，用 [能源接收器] 接入 FE。","Place a [Crystal Resonance Generator] (limit one per ME network). Use an [Energy Acceptor] when you need external FE.",d)
shot(a,"与发电机间隔一格放好 [木桶]，并在里面留一根 [木棍]。","Place a [Barrel] one block away from the generator and drop a [Stick] inside.",a,icon="stick")
shot(b,"把 [ME 存储总线] 贴在 [木桶] 朝向发电机的一面，接口紧贴容器。","Attach an [ME Storage Bus] to the side of the [Barrel] facing the generator.",b,icon="ae2:storage_bus",click="right")
shot(b,"用 [福鲁伊克斯玻璃线缆] 连接总线和电源；注意 [石英纤维] 只传能量，不能代替数据线。","Link the bus and generator with [Fluix ME Glass Cable]. [Quartz Fiber] carries power only and cannot transmit data.",icon="ae2:fluix_glass_cable",turn=-35)
shot(b,"在线缆空闲面上装好 [ME 终端]，打开搜索并取出 [木棍]，即可确认网络正常工作。","Mount an [ME Terminal] on a free face, open it, search for the [Stick], and pull it out to verify the link.",icon="ae2:terminal",click="right",success=True)
finish()

for mode, token, item, label, eng, eitem in [
    ("sa","slashblade:proudsoul_sphere","[耀魂宝珠]","主动剑技","active art","[Proudsoul Sphere]"),
    ("se","slashblade:proudsoul_crystal","[耀魂结晶]","可复制的被动效果","copyable effect","[Proudsoul Crystal]")]:
    start("copy_"+mode,token,"在刀挂台复制 "+mode.upper(),"Copying "+mode.upper()+" on a Blade Stand")
    put(c,"polished_blackstone")
    shot(c,"先放好 [刀挂台]，把带有目标"+label+"的 [拔刀剑] 摆上去。","Place a [Blade Stand] and set a [SlashBlade] with the desired "+eng+" onto it.",c,mob="stand",icon="slashblade:bladestand_1")
    shot(c,"准备附有魔咒的 "+item+"，并确保刀上拥有相同附魔且达到原版上限等级。","Prepare an enchanted "+eitem+" matching an enchantment on the blade at its vanilla max level.",icon=token)
    shot(c,"手持 "+item+" [左键] 点击 [刀挂台]，完成后查看产物上的 "+mode.upper()+"。","[Left-Click] the [Blade Stand] with the "+eitem+" and inspect the resulting "+mode.upper()+".",icon=token,click="left")
    if mode=="se":
        shot(c,"多数 SE 并不支持复制，更换 [耀魂结晶] 前记得先确认该效果是否可复制。","Most SEs cannot be copied—verify that the effect is copyable before spending another [Proudsoul Crystal].",icon=token)
    else:
        shot(c,"复制 SA 必须使用 [耀魂宝珠]，[耀魂铁锭] 无法替代。","Copying an SA requires a [Proudsoul Sphere]; a [Proudsoul Ingot] will not work.",icon=token,success=True)
    finish()

start("gem_dust","apotheosis:gem_dust","用铁砧砸取宝石粉","Crushing Gems for Gem Dust",5,.84)
put((1,3,2),"anvil",facing="east")
put(d,"apotheosis:salvaging_table")
shot((1,0,2),"挑一颗用不上的神化 [宝石]，先把它丢在坚固地面上。","Drop a spare Apotheosis [Gem] onto solid ground.",drop="apotheosis:gem")
shot((1,1,2),"让 [铁砧] 从正上方落下，直接砸中地上的 [宝石]。","Drop an [Anvil] straight down onto the [Gem].",(1,3,2),fall=True,icon="anvil")
shot((1,1,2),"拾取生成的 [宝石粉]；注意原 [宝石] 会在砸碎后被消耗。","Pick up the [Gem Dust]. Crushing consumes the original [Gem].",icon="apotheosis:gem_dust",success=True)
shot(d,"如果需要批量处理，改用 [回收台] 更省事；回收前先核对产出预览。","For larger batches, use a [Salvaging Table] instead and check the output preview before salvaging.",d,click="right",icon="apotheosis:gem")
finish()

start("spawner","spawner","采集与改造刷怪笼","Collecting and Modifying Spawners")
put(c,"spawner")
shot(c,"用附有「精准采集」的工具挖取 [刷怪笼]，再搬回准备好的刷怪区放下。","Harvest a [Spawner] with a \"Silk Touch\" tool and place it in your prepared mob area.",c,icon="diamond_pickaxe")
shot(c,"用附有「捕捉」的装备击败目标生物，就有几率掉落对应的 [刷怪蛋]。","Defeat your target mob with \"Capturing\" gear for a chance to drop its [Spawn Egg].",icon="zombie_spawn_egg")
shot(c,"以 [僵尸刷怪蛋] 为例，手持它 [右键] [刷怪笼]，并确认笼内模型已切换。","Using a [Zombie Spawn Egg] as an example, [Right-Click] the [Spawner] and check the mob inside.",icon="zombie_spawn_egg",click="right")
shot(c,"使用 [糖] 可缩短最小刷怪延迟；其他改造材料的效果与上限，请查阅任务书中的材料节点。","Apply [Sugar] to lower the minimum spawn delay. Check the quest book's modifier entries for other materials and caps.",icon="sugar",click="right",success=True)
finish()

start("housing","confluence:guide_spawn_egg","为城镇 NPC 搭建空房","Building a Home for Town NPCs",8,.68)
box((1,1,1,6,1,6),"oak_planks")
box((1,2,1,6,4,1),"oak_planks")
for x in (1,6): box((x,2,2,x,4,6),"oak_planks")
box((2,2,6,5,4,6),"oak_planks")
put((3,2,6),"oak_door",half="lower",facing="south")
put((3,3,6),"oak_door",half="upper",facing="south")
box((1,5,1,6,5,6),"oak_slab",type="bottom")
put((2,2,2),"crafting_table")
put((5,2,2),"red_bed",part="head",facing="north")
put((5,2,3),"red_bed",part="foot",facing="north")
put((2,2,5),"torch")
shot((3,1,3),"先铺出 6×6 的地板，室内长宽各留至少 4 格。","Lay a 6×6 floor, leaving at least a 4×4 interior.",(1,1,1,6,1,6))
shot((3,3,1),"立起三面 3 格高的墙，正面先敞开方便摆放家具。","Build three walls three blocks high, leaving the front open while placing furniture.",(1,2,1,6,4,1),(1,2,2,1,4,6),(6,2,2,6,4,6))
shot((2,2,2),"在屋内摆一张桌子或 [工作台]，再配一把椅子或一张 [床]。","Place a table or [Crafting Table] inside, along with a chair or [Bed].",(2,2,2),(5,2,2,5,2,3))
shot((2,2,5),"放置 [火把] 等自身亮度至少为 10 的光源，并在家具旁留出可站立的空地。","Place a [Torch] or another light source with an emission level of at least 10. Keep standing space by the furniture.",(2,2,5))
shot((3,2,6),"最后补齐 [门]、正面墙与屋顶；每位待入住的 NPC 都需要独立空房，并满足各自条件。","Finish the [Door], front wall, and roof. Each incoming NPC needs their own vacant room and specific unlock condition.",(2,2,6,5,4,6),(1,5,1,6,5,6),success=True)
finish()

start("silver_pedestal","umapyoi:silver_uma_pedestal","银色基座与支援相册","Silver Pedestal and Support Album")
put(c,"umapyoi:silver_uma_pedestal")
shot(c,"放下 [银色马娘召唤基座]，准备好 [萝卜宝石] 或适用的抽取券。","Place a [Silver Umamusume Pedestal] and prepare [Carat] or compatible summon tickets.",c,icon="umapyoi:jewel")
shot(c,"向基座 [右键] 投料，即可抽取普通或金色稀有度的 [褪色马娘之魂]。","[Right-Click] the pedestal with the cost to draw common or gold [Faded Umamusume Soul]s.",icon="umapyoi:jewel",click="right")
shot(c,"如果想抽支援卡，手持 [书] [右键] 它，即可转换为 [银色支援相册基座]。","To draw support cards instead, [Right-Click] it with a [Book] to convert it into a [Silver Support Album Pedestal].",icon="book",click="right",replace="umapyoi:silver_support_album_pedestal")
finish()

start("goddess","umapyoi:three_goddess","激活马娘之魂与继承","Activating Souls and Inheritance")
put(c,"umapyoi:three_goddess",facing="south")
put(u,"umapyoi:three_goddess_upper")
shot(c,"确保上方留出一格空位，再放下 [三女神像]。","Leave one block of headroom above, then place the [Three Goddesses Statue].",c,u)
shot(c,"想要继承因子时，先挑好两份 [马娘的意志] 放进两侧槽位。","For factor inheritance, choose two [Umamusume Spirit]s and place them in the side slots first.",icon="umapyoi:uma_factor_item",click="right")
shot(u,"核对好两侧因子后，再把 [褪色马娘之魂] 放入顶部槽位。","Review the side factors carefully, then place a [Faded Umamusume Soul] into the top slot.",icon="umapyoi:blank_uma_soul")
shot(c,"等待仪式结束，取出激活的 [马娘之魂]，确认因子后再开始训练。","Wait for activation to finish, take out the [Umamusume Soul], and inspect its factors before training.",icon="umapyoi:uma_soul",success=True)
finish()

add_routes(start, put, box, shot, finish)
write(assets / "scenes.json", scenes)
write(assets / "lang/zh_cn.json", zh)
write(assets / "lang/en_us.json", en)
print(len(scenes), "scenes,", sum(len(s["shots"]) for s in scenes), "shots")
