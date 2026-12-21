# 用法：python extract_blades.py <minecraft> [blade_vfx_table.tsv]
# 读全部模组 JAR 与 kubejs/data 的具名刀定义、zh_cn 名称和 kubejs 配方脚本，输出整合包 docs/archive/blade_vfx_table.tsv：
# ID、名称、来源、首次出现阶段、所在脚本、默认附魔数、附魔、SA、SE、召唤剑颜色、模型、贴图、基础攻击。
import json, os, re, zipfile, glob, sys
from pathlib import Path
MC = Path(sys.argv[1] if len(sys.argv) > 1 else '~/mnt/minecraft').expanduser().resolve().as_posix()
OUTPUT = Path(sys.argv[2]) if len(sys.argv) > 2 else Path(MC) / 'docs/archive/blade_vfx_table.tsv'
blades = {}   # id -> dict(src, json)
lang = {}
def load_lang(text):
    try:
        d = json.loads(text)
        lang.update({k: v for k, v in d.items() if isinstance(v, str)})
    except Exception as e:
        pass
for jar in sorted(glob.glob(MC + '/mods/*.jar')):
    try:
        z = zipfile.ZipFile(jar)
    except zipfile.BadZipFile as error:
        raise ValueError(f'Invalid mod JAR: {jar}') from error
    for n in z.namelist():
        m = re.match(r'data/([^/]+)/slashblade/named_blades/(.+)\.json$', n)
        if m:
            blades.setdefault(m.group(1) + ':' + m.group(2), {})['jar'] = json.loads(z.read(n).decode('utf-8-sig'))
        if re.match(r'assets/[^/]+/lang/zh_cn\.json$', n):
            load_lang(z.read(n).decode('utf-8', 'ignore'))
    z.close()
for f in glob.glob(MC + '/kubejs/assets/*/lang/zh_cn.json'):
    load_lang(open(f, encoding='utf-8').read())
data = Path(MC) / 'kubejs/data'
for f in data.glob('*/slashblade/named_blades/**/*.json'):
    rel = f.relative_to(data)
    bid = rel.parts[0] + ':' + Path(*rel.parts[3:]).with_suffix('').as_posix()
    blades.setdefault(bid, {})['kjs'] = json.loads(f.read_text(encoding='utf-8-sig'))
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
    name = lang.get('item.' + d.get('name', bid).replace(':', '.'), '')
    st = stage_of.get(bid)
    out.append('\t'.join([bid, name, 'kjs' if 'kjs' in blades[bid] else 'jar', str(st[0]) if st else '-', st[1] if st else '-',
        str(len(ench)), ','.join(ench), props.get('slash_art', ''), ','.join(props.get('special_effects', [])),
        str(render.get('summon_sword_color', render.get('color', ''))), render.get('model', ''), render.get('texture', ''),
        str(props.get('attack_base', ''))]))
OUTPUT.parent.mkdir(parents=True, exist_ok=True)
OUTPUT.write_bytes(('\n'.join(out) + '\n').encode('utf-8'))
print(len(out))
