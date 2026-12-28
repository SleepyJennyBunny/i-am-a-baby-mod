"""Разбирает tools/dialog.txt и tools/books.txt: тексты уходят в lang, устройство диалогов — в iamababymod_dialog.json."""
import json, pathlib, re
STOP = set('что как это ты тебя тебе меня мне мой моя она они или для про при над под the you your are and for with this that what how who why can does has have его'.split())

def stems(text):
    words = re.split(r'[^\w]+', text.lower().replace('ё', 'е'))
    return sorted({w[:5] for w in words if len(w) >= 3 and w not in STOP})

def clean(s):
    s = s.strip().replace('%name%', '%1$s').replace('%sefira%', '%2$s')
    assert '%' not in s.replace('%1$s', '').replace('%2$s', ''), s
    return s

def load(add):
    """add(ключ, 'ru | en') добавляет текст в переводы."""
    nodes, node, variant = {}, None, None
    def put(key, pair):
        r, e = pair.split(' | ')
        add(key, clean(r) + ' | ' + clean(e))
    for number, line in enumerate(pathlib.Path('tools/dialog.txt').read_text(encoding='utf-8').splitlines(), 1):
        if not line.strip() or line.startswith('# '):
            continue
        try:
            if line.startswith('== '):
                parts = [p.strip() for p in line[3:].split(';')]
                assert parts[0] not in nodes, 'повтор узла'
                node = nodes[parts[0]] = {'lines': [''], 'if': [], 'do': [], 'answers': []}
                name = parts[0]
                for p in parts[1:]:
                    word, _, rest = p.partition(' ')
                    if word == 'if': node['if'] = rest.split(',')
                    elif word == 'prio': node['prio'] = int(rest)
                    else:
                        assert word in ('rep', 'keep', 'ask', 'wake', 'open'), p
                        node[word] = True
            elif line[0] == '?':
                put(f'dlg.iamababymod.{name}.q', line[2:])
                node['q'] = True
                node['stems'] = [stems(x) for x in line[2:].split(' | ')]
            elif line[0] == '~':
                node['lines'].append('')
            elif line[0] == '>':
                r, e = (x.strip() for x in line[2:].split(' | '))
                keter, sister = r.startswith('K:'), r.startswith('S:')
                if keter or sister:
                    r = r[2:].strip()
                    e = e[2:].strip() if e.startswith(('K:', 'S:')) else e  # метка в английской половине не обязательна
                v = len(node['lines']); node['lines'][-1] += 'K' if keter else 'S' if sister else 'N'
                put(f'dlg.iamababymod.{name}.{v}.{len(node["lines"][-1])}', f'{r} | {e}')
            elif line[0] == '!':
                node['do'] += line[2:].strip().split(',')
            elif line[0] == '-':
                parts = line[2:].split(' ; ')
                answer, n = {}, len(node['answers']) + 1
                text = parts[0]
                if ' => ' in text:
                    text, reaction, recall = text.split(' => ')
                    put(f'dlg.iamababymod.{name}.a{n}.r', reaction); put(f'dlg.iamababymod.{name}.a{n}.m', recall)
                else:
                    text, to = text.split(' -> ')
                    answer['to'] = to.strip()
                put(f'dlg.iamababymod.{name}.a{n}', text)
                for p in parts[1:]:
                    word, _, rest = p.strip().partition(' ')
                    assert word in ('if', 'do'), p
                    answer[word] = rest.split(',') if word == 'if' else rest
                node['answers'].append(answer)
            else:
                raise AssertionError('непонятная строка')
        except Exception as e:
            raise SystemExit(f'dialog.txt:{number}: {e}\n{line}')
    for name, n in nodes.items():
        assert all(n['lines']), name
        for a in n['answers']:
            assert a.get('to', 'hub') in {'hub', *nodes}, (name, a)
    books, book = [], None
    for line in pathlib.Path('tools/books.txt').read_text(encoding='utf-8').splitlines():
        if line.startswith('== '):
            book = {'id': line[3:].split(' ; ')[0], 'pages': 0}; books.append(book)
            put(f'book.iamababymod.{book["id"]}', line[3:].split(' ; ')[1])
        elif line.strip():
            book['pages'] += 1; put(f'book.iamababymod.{book["id"]}.{book["pages"]}', line)
    out = pathlib.Path('src/main/resources/iamababymod_dialog.json')
    out.write_text(json.dumps({'nodes': nodes, 'books': books}, ensure_ascii=False, indent=1) + '\n', encoding='utf-8', newline='\n')
    print(len(nodes), 'диалогов,', len(books), 'книжек')
