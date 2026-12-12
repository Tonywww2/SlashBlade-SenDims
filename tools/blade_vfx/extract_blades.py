# 用法：python extract_blades.py（在设备上，整合包实例挂在 ~/mnt/minecraft）
# 读全部模组 JAR 与 kubejs/data 的具名刀定义、zh_cn 名称和 kubejs 配方脚本，输出整合包 docs/archive/blade_vfx_table.tsv：
# ID、名称、来源、首次出现阶段、所在脚本、默认附魔数、附魔、SA、SE、召唤剑颜色、模型、贴图、基础攻击。
import json, os, re, zipfile, glob, sys
MC = os.path.expanduser('~/mnt/minecraft')
blades = {}   # id -> dict(src, json)
lang = {}
def load_lang(text):
    try:
        d = json.loads(text)
        lang.update({k: v for k, v in d.items() if isinstance(v, str)})
    except Exception as e:
        pass
for jar in glob.glob(MC + '/mods/*.jar'):
    try:
        z = zipfile.ZipFile(jar)
    except Exception:
        continue
    for n in z.namelist():
        m = re.match(r'data/([^/]+)/slashblade/named_blades/(.+)\.json$', n)
        if m:
            try:
                blades.setdefault(m.group(1) + ':' + m.group(2), {})['jar'] = json.loads(z.read(n).decode('utf-8', 'ignore'))
            except Exception:
                pass
        if re.match(r'assets/[^/]+/lang/zh_cn\.json$', n):
            load_lang(z.read(n).decode('utf-8', 'ignore'))
for f in glob.glob(MC + '/kubejs/assets/*/lang/zh_cn.json'):
    load_lang(open(f, encoding='utf-8').read())
for f in glob.glob(MC + '/kubejs/data/*/slashblade/named_blades/*.json'):
    ns = f.split('/kubejs/data/')[1].split('/')[0]
    bid = ns + ':' + os.path.basename(f)[:-5]
    try:
        blades.setdefault(bid, {})['kjs'] = json.load(open(f, encoding='utf-8'))
    except Exception as e:
        print('ERR', f, e, file=sys.stderr)
# stage from recipe scripts
order = []
rdir = MC + '/kubejs/server_scripts/recipes/'
for f in sorted(os.listdir(rdir)):
    if f.endswith('.js'):
        order.append(f)
stage_of = {}
pri = {'s1': 1, 's2': 2, 's3': 3, 's4': 4, 's5': 5}
texts = {f: open(rdir + f, encoding='utf-8').read() for f in order}
for bid in blades:
    best = None
    for f, t in texts.items():
        if re.search(re.escape(bid) + r'(?![a-z0-9_])', t):
            p = pri.get(f[:2], 9)
            if best is None or p < best[0]:
                best = (p, f)
    stage_of[bid] = best
out = []
for bid in sorted(blades):
    d = blades[bid].get('kjs') or blades[bid].get('jar')
    props = d.get('properties', {})
    render = d.get('render', {})
    ench = [e.get('id', '') + '*' + str(e.get('lvl', '')) for e in d.get('enchantments', [])]
    ns, path = bid.split(':')
    name = lang.get('item.%s.%s' % (ns, path), '')
    st = stage_of.get(bid)
    out.append('\t'.join([bid, name, 'kjs' if 'kjs' in blades[bid] else 'jar', str(st[0]) if st else '-', st[1] if st else '-',
        str(len(ench)), ','.join(ench), props.get('slash_art', ''), ','.join(props.get('special_effects', [])),
        str(render.get('summon_sword_color', render.get('color', ''))), render.get('model', ''), render.get('texture', ''),
        str(props.get('attack_base', ''))]))
os.makedirs(MC + '/docs/archive', exist_ok=True)
open(MC + '/docs/archive/blade_vfx_table.tsv', 'w', encoding='utf-8').write('\n'.join(out))
print(len(out))
