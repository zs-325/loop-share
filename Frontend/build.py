from pathlib import Path
import json
root=Path(__file__).resolve().parent
pages=[(root/'pages'/f'page{i}.html').read_text(encoding='utf-8') for i in range(4)]
(root/'pages.js').write_text('const embeddedSources='+json.dumps(pages,ensure_ascii=False)+';\n',encoding='utf-8')
