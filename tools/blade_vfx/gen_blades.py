# 用法：python gen_blades.py <整合包 docs/archive/blade_vfx_table.tsv> <src/main/resources/assets/slashblade_sendims/blade_vfx/blades.json>
# 表由同目录 extract_blades.py 在整合包上生成。
"""Generate assets/slashblade_sendims/blade_vfx/blades.json from the instance blade table.

All registered NamedBlades get a style, including early and unenchanted blades.
New IDs without a deliberate choice are reported before writing the output.

Usage: python3 gen_blades.py <blade_vfx_table.tsv> <out blades.json> [blade_shapes.tsv]
The optional shapes file (from measure_shapes.py) adds each blade's trail shape: edge (where the cutting edge
starts along the blade, from the hilt end) and trail (how much of the edge the trail covers, from the tip).
"""
import json, sys
rows = [l.rstrip('\n').split('\t') for l in open(sys.argv[1], encoding='utf-8')]

# style, primary, secondary (None = style default / blade summon colour)
S = {
 # Early recipes and loot. Pair the warm edge with the material/flower colour.
 'pseudoedge_break_dawn:kumasakura': ('sakura', 'FFD1DA', 'C74465'),
 'slashblade:tofu_diamond_plus': ('frost', 'F0FFF6', '42CEC8'),
 # Last Smith
 'last_smith:bamboo_top': ('wind', 'DDEF9E', '808C3F'),
 'last_smith:eievui': ('life', 'FFE1A6', 'A26039'),
 'last_smith:kusabimaru': ('steel', 'E1E7EB', '834431'),
 'last_smith:nagasada': ('sakura', 'FFABCB', '81284D'),
 'last_smith:slashblade': ('steel', 'C5D6EF', '445278'),
 'last_smith:sweapon': ('steel', 'E6D0AA', '695048'),
 # Rodai materials and moonlit Yasha
 'sjap_adder:rodai_cold': ('frost', 'BDFAFF', '4F93C0'),
 'sjap_adder:rodai_fire': ('flame', 'FFB77C', 'DA3618'),
 'sjap_adder:rodai_glaze': ('prism', '69DCFF', '464ACA'),
 'sjap_adder:rodai_green': ('life', 'A6F6AE', '14694F'),
 'sjap_adder:rodai_metal_wood': ('jade', 'D5F5BE', '547455'),
 'sjap_adder:rodai_steel': ('steel', 'B6DBEF', '323943'),
 'sjap_adder:sliver_yasha': ('moon', 'E1EDF8', '777AB6'),
 'sjap_adder:sliver_yasha_true': ('moon', 'EEE2FF', '6241AD'),
 'slashblade:rodai_wooden': ('wind', 'ECD198', '886140'),
 'slashblade:rodai_stone': ('steel', 'C4C7BA', '575F65'),
 'slashblade:rodai_iron': ('steel', 'E0F2FC', '6B8199'),
 'slashblade:rodai_diamond': ('frost', '93FFEF', '1699BA'),
 'slashblade:rodai_netherite': ('shadow', 'E8C4CB', '422B3E'),
 # Agito, from rust to the unsealed blade
 'slashblade:agito_rust': ('steel', 'D9A47E', '684336'),
 'slashblade:agito': ('steel', 'FFCC91', '8A3728'),
 'slashblade:orotiagito_rust': ('shadow', 'DC9E77', '502A27'),
 'slashblade:orotiagito_sealed': ('shadow', 'EEB6AA', '571936'),
 'slashblade:orotiagito': ('cursed', 'FF7158', '55101B'),
 'slashblade:sabigatana': ('steel', 'D6AB88', '7F4F33'),
 'slashblade:diamond_sword': ('prism', '9BFFF5', '1AA3C6'),
 'slashblade:doutanuki': ('steel', 'DFEAF2', '384763'),
 'slashblade:muramasa': ('blood', 'FF6278', '640D32'),
 'slashblade:nameless_faded': ('shadow', 'B7C6D2', '495265'),
 'slashblade:robin': ('moon', 'E2BEFF', '804DC3'),
 'slashblade:ruby': ('blood', 'FF4869', '820C36'),
 'slashblade:witch_broom': ('void', 'CC99FF', '613480'),
 'slashblade:yasha': ('shadow', 'D6ABED', '412453'),
 'slashblade:yasha_true': ('cursed', 'FF67A5', '430D42'),
 'slashblade:yiran': ('sakura', 'FFD4EA', 'CD649A'),
 'slashblade_addon:frost_wolf': ('frost', 'DCF8FF', '639BF0'),
 'slashblade_addon:katana': ('steel', 'C9E8F2', '4F6886'),
 'slashblade_addon:tachi': ('steel', 'F9E5B5', '996027'),
 'slashblade_addon:toyako': ('wind', 'F6DDA5', '9E6A3D'),
 # 1.x
 'blades_derby:uma_black': ('shadow', None, None), 'blades_derby:uma_hishi': ('steel', '6FB8FF', None),
 'blades_derby:uma_odachi_halo': ('holy', None, None), 'blades_derby:uma_odachi_haru': ('sakura', None, None),
 'cialloblade:ciallo': ('sakura', 'FF9EC7', None), 'last_smith:evil_kataware': ('cursed', None, None),
 'last_smith:exorcism_ginkgo': ('sakura', 'FFD84A', 'C98A00'), 'last_smith:exorcism_sakura': ('sakura', None, None),
 'last_smith:exorcism_yuki': ('frost', None, None), 'pseudoedge_break_dawn:blackpixie': ('void', None, None),
 'pseudoedge_break_dawn:kingblade': ('blood', None, None), 'pseudoedge_break_dawn:latent': ('moon', '8FB8FF', '1A2340'),
 'pseudoedge_break_dawn:magicblade': ('void', None, None), 'pseudoedge_break_dawn:pseudosword': ('shadow', None, None),
 'pseudoedge_break_dawn:purplesblade': ('void', '9501FF', None), 'pseudoedge_break_dawn:vitex': ('void', '9501FF', None),
 'pseudoedge_break_dawn:xblades': ('blood', None, None), 'sjap_adder:agito_ex': ('cursed', 'FFC24A', '6A0A00'),
 'sjap_adder:break_moon': ('void', '1FD8C8', '0B2A33'), 'sjap_adder:frostbane_moonveil': ('frost', None, None),
 'slashblade:egg_lan': ('fox', 'EA67DD', None), 'slashblade:fox_black': ('fox', 'B07CFF', '2A1050'),
 'slashblade:fox_white': ('fox', 'FFFFFF', 'B48CFF'), 'slashblade:nameless_lone': ('wind', '9FD8A0', None),
 'slashblade:ruined_sword': ('void', 'DC7CE5', None), 'slashblade:tagayasan': ('steel', 'E8C48A', '7A4A1C'),
 'slashblade:yuzukitukumo': ('moon', None, None), 'slashblade_addon:aquablaze': ('water', None, None),
 'slashblade_addon:kirisaya': ('shadow', None, None), 'slashblade_addon:murakumo': ('wind', 'DDEBFF', '5C7DB8'),
 'slashblade_addon:nihil': ('blood', None, None), 'slashblade_addon:nihilex': ('blood', None, None),
 'slashblade_addon:tboen': ('moon', '9FE7FF', None), 'slashblade_addon:wanderer': ('wind', None, None),
 'slashblade_addon:wanderer_hf': ('tech', '5CFFD8', None), 'slashblade_addon:yukari': ('moon', None, None),
 # no recipe, has enchantments
 'last_smith:bamboo_hermit': ('wind', 'B8F08A', None), 'last_smith:sagequoia': ('life', 'D8B070', None),
 'last_smith:sakuragiri': ('sakura', None, None), 'last_smith:uma_cafe': ('shadow', None, None),
 'last_smith:uma_digital': ('sakura', None, None), 'last_smith:uma_rice_shower': ('void', '6A7BFF', None),
 'sjap_adder:rainbow_slash': ('prism', None, None), 'sjap_adder:white_sword': ('holy', 'FFFFFF', None),
 'slashblade:light_sword': ('tech', 'FF3B2E', None), 'slashblade:monster_muramasa': ('cursed', '2D98B1', '08202A'),
 'slashblade:winchester': ('flame', None, None), 'slashblade_addon:fluorescent_bar': ('tech', '7CFF6B', None),
 'slashblade_addon:laemmle': ('void', 'C08CFF', None),
 # 2.x+
 'energyblade:hf_blade': ('tech', None, None), 'foxextra:foxex_black': ('fox', '6A7BFF', '1A1040'),
 'foxextra:foxex_white': ('fox', None, None), 'foxextra:foxexfinal': ('fox', None, None),
 'last_smith:amagumo_kaze': ('wind', None, None), 'last_smith:amagumo_kumo': ('wind', 'C8D8E8', '50607A'),
 'last_smith:amagumo_munin': ('cursed', None, None), 'last_smith:bunshi': ('sakura', None, None),
 'last_smith:evil_shura': ('blood', None, None), 'last_smith:fushigiri': ('cursed', 'FF2A2A', None),
 'last_smith:goldenbamboo': ('holy', 'FFD84A', None), 'last_smith:hakurouken': ('moon', 'F2F2F2', None),
 'last_smith:hakurouken_nether': ('shadow', 'F2F2F2', '2A1A22'), 'last_smith:muramasa_kagura': ('cursed', 'C070FF', None),
 'last_smith:nameless_odachi': ('steel', None, None), 'last_smith:oboro_muramasa': ('void', 'B8A0FF', None),
 'last_smith:roukanken': ('sakura', None, None), 'last_smith:roukanken_nether': ('sakura', 'FF8FB0', '3A0A1A'),
 'last_smith:silverbamboo_blood': ('blood', None, None), 'last_smith:silverbamboo_top': ('steel', 'E8EEF5', None),
 'last_smith:uma_tachyon': ('void', 'E8F07A', '1A1A10'), 'last_smith:yamato_neo': ('void', '6E8BFF', None),
 'pseudoedge_break_dawn:blade_wood': ('steel', 'C8A26B', '5A3A18'), 'pseudoedge_break_dawn:blade_stone': ('steel', 'B0B0B0', '404040'),
 'pseudoedge_break_dawn:blade_iron': ('steel', 'E8E8E8', None), 'pseudoedge_break_dawn:blade_gold': ('holy', 'FFD84A', None),
 'pseudoedge_break_dawn:blade_diamond': ('steel', '6FF1E6', None), 'pseudoedge_break_dawn:blade_netherite': ('shadow', '8A7A8E', None),
 'pseudoedge_break_dawn:dimension': ('void', 'D800FF', None), 'pseudoedge_break_dawn:dragonblade': ('flame', 'FF2A1A', None),
 'pseudoedge_break_dawn:whitesword': ('holy', 'FFFFFF', None), 'redtassel:redtassel_slashblade': ('sakura', 'FF2B3A', '5A0010'),
 'sjap_adder:agito_true_ex': ('cursed', 'FF2A2A', None), 'sjap_adder:black_soul': ('shadow', 'FFFFFF', None),
 'sjap_adder:blue_dream': ('thunder', '3A6BFF', None), 'sjap_adder:crimsoncherryex': ('sakura', 'FF2B4E', '4A0010'),
 'sjap_adder:dragon_bone_fire': ('flame', None, None), 'sjap_adder:dragon_bone_ice': ('frost', None, None),
 'sjap_adder:dragon_bone_lightning': ('thunder', None, None), 'sjap_adder:dragon_steel_fire': ('flame', None, None),
 'sjap_adder:dragon_steel_ice': ('frost', None, None), 'sjap_adder:dragon_steel_lightning': ('thunder', None, None),
 'sjap_adder:kamuy_dark': ('void', None, None), 'sjap_adder:kamuy_death': ('shadow', None, None),
 'sjap_adder:kamuy_life': ('life', None, None), 'sjap_adder:kamuyex_dark': ('void', None, None),
 'sjap_adder:kamuyex_death': ('shadow', None, None), 'sjap_adder:kamuyex_fire': ('flame', None, None),
 'sjap_adder:kamuyex_life': ('life', None, None), 'sjap_adder:kamuyex_ligghtning': ('thunder', None, None),
 'sjap_adder:kamuyex_water': ('water', None, None), 'sjap_adder:nihil_soul': ('blood', None, None),
 'sjap_adder:nihilbxex': ('cursed', None, None), 'sjap_adder:nihilulex': ('cursed', None, None),
 'sjap_adder:toyoko': ('sakura', None, None), 'slashblade:air_sword': ('wind', '8FE8A0', None),
 'slashblade:bizen_osafune_nagamitsu': ('steel', None, None), 'slashblade:clothesline': ('steel', None, None),
 'slashblade:dissociator': ('tech', None, None), 'slashblade:dojikiri_yasutsuna': ('moon', None, None),
 'slashblade:greatsword_of_damnation': ('madflame', None, None), 'slashblade:greatsword_of_damnation_full': ('madflame', None, None),
 'slashblade:greatsword_of_damnation_plus': ('madflame', None, None), 'slashblade:hand_of_malenia': ('sakura', 'FF6A3D', '6A1408'),
 'slashblade:kanze_masamune': ('water', None, None), 'slashblade:koseki': ('shadow', None, None),
 'slashblade:mahakala_black': ('shadow', 'D8C890', '0E0E10'), 'slashblade:mahakala_fortune': ('holy', None, None),
 'slashblade:moonveil': ('moon', None, None), 'slashblade:nameless_judgement': ('holy', None, None),
 'slashblade:nameless_king': ('thunder', None, None), 'slashblade:nameless_thunder': ('thunder', None, None),
 'slashblade:red_blade_black_soul': ('cursed', 'FF3030', None), 'slashblade:red_blade_raye': ('blood', None, None),
 'slashblade:rivers_of_blood': ('blood', None, None), 'slashblade:rodai_golden': ('holy', 'FFD84A', None),
 'slashblade:sange': ('sakura', 'FFF0F5', None), 'slashblade:ssa_hayate': ('wind', None, None),
 'slashblade:ssa_kagari': ('flame', None, None), 'slashblade:ssa_raye': ('blood', None, None),
 'slashblade:ssa_roze': ('frost', None, None), 'slashblade:wakizashi': ('steel', None, None),
 'slashblade:yamato': ('void', '6E8BFF', None), 'slashblade_addon:blue': ('moon', '7FA8FF', None),
 'slashblade_addon:crimsoncherry': ('sakura', 'FF3A5A', None), 'slashblade_addon:dark_raven': ('shadow', None, None),
 'slashblade_addon:frosty_cherry': ('frost', None, None), 'slashblade_addon:green_mist': ('life', None, None),
 'slashblade_addon:hf_murasama': ('tech', None, None), 'slashblade_addon:kamuy_fire': ('flame', None, None),
 'slashblade_addon:kamuy_lightning': ('thunder', None, None), 'slashblade_addon:kamuy_none': ('steel', None, None),
 'slashblade_addon:kamuy_water': ('water', None, None), 'slashblade_addon:moonlight_cherry': ('sakura', 'FFE0EC', '7A6AB8'),
 'slashblade_addon:nihilbx': ('cursed', None, None), 'slashblade_addon:nihilul': ('blood', None, None),
 'slashblade_addon:snow_crow': ('frost', None, None), 'slashblade_addon:terra_blade': ('life', None, None),
 'slashblade_sendims:caliburn': ('holy', None, None), 'slashblade_sendims:excalibur': ('holy', None, None),
 'slashblade_sendims:greatsword_of_damnation_final': ('madflame', None, None), 'slashblade_sendims:mizushi': ('cursed', None, None),
 'slashblade_sendims:zenith_false_black_crown': ('void', None, None), 'slashblade_sendims:zenith_false_dark_curse': ('cursed', None, None),
 'slashblade_sendims:zenith_false_divine_might': ('water', None, None), 'slashblade_sendims:zenith_false_kingship': ('holy', None, None),
 'slashblade_sendims:zenith_final': ('void', None, None),
}
YAKU = {'ryuuiisou': ('jade', '3FCF7A', '0E4A2A'), 'daisangen': ('jade', None, 'B8222A')}

# Confluence follows its own loot and crafting progression. Keep its original
# effect tiers and palettes even when a blade is also referenced by later recipes.
CONFLUENCE = {
    'slashblade_sendims:cf_bee_keeper': ('life', 1),
    'slashblade_sendims:cf_blade_of_grass': ('life', 1),
    'slashblade_sendims:cf_blood_butcherer': ('blood', 1),
    'slashblade_sendims:cf_breaker_blade': ('steel', 1),
    'slashblade_sendims:cf_excalibur': ('holy', 2),
    'slashblade_sendims:cf_lights_bane': ('shadow', 1),
    'slashblade_sendims:cf_muramasa': ('water', 1),
    'slashblade_sendims:cf_nights_edge': ('shadow', 1),
    'slashblade_sendims:cf_phaseblade': ('tech', 1),
    'slashblade_sendims:cf_phasesaber': ('prism', 2),
    'slashblade_sendims:cf_starfury': ('holy', 1),
    'slashblade_sendims:cf_terra_blade': ('jade', 2),
    'slashblade_sendims:cf_true_excalibur': ('holy', 2),
    'slashblade_sendims:cf_true_nights_edge': ('cursed', 2),
    'slashblade_sendims:cf_volcano': ('flame', 1),
}

# Broken definitions use the original blade's translation key in SlashBlade.
ALIASES = {
    'slashblade:sabigatana_broken': 'slashblade:sabigatana',
    'slashblade:yamato_broken': 'slashblade:yamato',
}

def col(v):
    try:
        c = int(v) & 0xFFFFFF
    except ValueError:
        return None
    return None if v == '' else '%06X' % c

shapes = {}
if len(sys.argv) > 3:
    for line in open(sys.argv[3], encoding='utf-8'):
        if line.startswith('#') or not line.strip():
            continue
        f = line.rstrip('\n').split('\t')
        for b in f[7].split(','):
            shapes[b] = (float(f[2]), float(f[6]))

out, missing = {}, []
for r in rows:
    bid = r[0]
    if bid in ALIASES:
        continue
    if bid in CONFLUENCE:
        style_id, stage = CONFLUENCE[bid]
        e = {'style': style_id, 'stage': stage}
        if bid == 'slashblade_sendims:cf_starfury':
            e.update(primary='#F2C14E', secondary='#F266A6')
        if bid in shapes:
            e['edge'], e['trail'] = shapes[bid]
        out[bid] = e
        continue
    if bid.startswith('slashblade_sendims:yakuman_'):
        style = YAKU.get(bid.split('yakuman_')[1], ('jade', None, None))
    elif bid in S:
        style = S[bid]
    else:
        missing.append(bid); continue
    st = r[3]
    e = {'style': style[0], 'stage': 5 if st == '9' else 2 if st == '-' else int(st)}
    p = style[1]
    if p is None:
        c = col(r[9])
        # keep the blade's own summon colour unless it is black/white/default
        if c and c not in ('000000', 'FFFFFF', '3333FF'):
            p = c
    if p: e['primary'] = '#' + p
    if style[2]: e['secondary'] = '#' + style[2]
    if bid in shapes:
        e['edge'], e['trail'] = shapes[bid]
    out[bid] = e
if missing:
    print('MISSING', missing); sys.exit(1)
for bid, canonical in ALIASES.items():
    if any(r[0] == bid for r in rows):
        out[bid] = out[canonical].copy()
json.dump({'_comment': 'Blade VFX styles. Blades not listed keep SlashBlade\'s original slash and hit effects.',
           'blades': dict(sorted(out.items()))}, open(sys.argv[2], 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
from collections import Counter
print(len(out), Counter(v['style'] for v in out.values()))
