"""Convertit les SVG cburnett en ImageVector Compose (fichier Kotlin généré)."""
import sys, xml.etree.ElementTree as ET, os

SRC, OUT = sys.argv[1], sys.argv[2]
NAMES = {'K': 'King', 'Q': 'Queen', 'R': 'Rook', 'B': 'Bishop', 'N': 'Knight', 'P': 'Pawn'}
ORDER = ['wK', 'wQ', 'wR', 'wB', 'wN', 'wP', 'bK', 'bQ', 'bR', 'bB', 'bN', 'bP']

def color(v):
    if v is None or v == 'none':
        return None
    v = v.lstrip('#')
    if len(v) == 3:
        v = ''.join(c * 2 for c in v)
    return '0xFF' + v.upper()

def fmt(x):
    s = ('%.3f' % x).rstrip('0').rstrip('.')
    return s

def walk(el, inherited, out):
    style = dict(inherited)
    for k in ('fill', 'stroke', 'stroke-width', 'stroke-linecap', 'stroke-linejoin', 'fill-rule'):
        if k in el.attrib:
            style[k] = el.attrib[k]
    tag = el.tag.split('}')[-1]
    if tag == 'path':
        out.append((el.attrib['d'], style))
    elif tag == 'circle':
        cx, cy, r = (float(el.attrib[k]) for k in ('cx', 'cy', 'r'))
        d = f"M{fmt(cx - r)} {fmt(cy)}a{fmt(r)} {fmt(r)} 0 1 0 {fmt(2 * r)} 0a{fmt(r)} {fmt(r)} 0 1 0 {fmt(-2 * r)} 0z"
        out.append((d, style))
    for child in el:
        walk(child, style, out)

CAP = {'round': 'StrokeCap.Round', 'butt': 'StrokeCap.Butt', 'square': 'StrokeCap.Square'}
JOIN = {'round': 'StrokeJoin.Round', 'miter': 'StrokeJoin.Miter', 'bevel': 'StrokeJoin.Bevel'}

lines = []
lines.append('// Fichier généré par tools/pieces2kt.py à partir des pièces « cburnett »')
lines.append('// de Colin M.L. Burnett (CC BY-SA 3.0). Ne pas modifier à la main.')
lines.append('package app.chesscoach.ui.board')
lines.append('')
lines.append('import androidx.compose.ui.graphics.Color')
lines.append('import androidx.compose.ui.graphics.PathFillType')
lines.append('import androidx.compose.ui.graphics.SolidColor')
lines.append('import androidx.compose.ui.graphics.StrokeCap')
lines.append('import androidx.compose.ui.graphics.StrokeJoin')
lines.append('import androidx.compose.ui.graphics.vector.ImageVector')
lines.append('import androidx.compose.ui.graphics.vector.addPathNodes')
lines.append('import androidx.compose.ui.unit.dp')
lines.append('')
lines.append('internal object PieceVectors {')
for code in ORDER:
    root = ET.parse(os.path.join(SRC, code + '.svg')).getroot()
    items = []
    # Valeurs SVG par défaut : remplissage noir, pas de contour.
    walk(root, {'fill': '#000', 'stroke': 'none', 'stroke-width': '1', 'stroke-linecap': 'butt',
                'stroke-linejoin': 'miter', 'fill-rule': 'nonzero'}, items)
    side = 'White' if code[0] == 'w' else 'Black'
    lines.append(f'    val {side}{NAMES[code[1]]}: ImageVector by lazy {{')
    lines.append(f'        piece("{code}") {{')
    for d, st in items:
        args = [f'"{d}"']
        f = color(st['fill']); s = color(st['stroke'])
        args.append(f'fill = {"Color(" + f + ")" if f else "null"}')
        args.append(f'stroke = {"Color(" + s + ")" if s else "null"}')
        if s:
            w = float(st['stroke-width'])
            if w != 1.5:
                args.append(f'width = {fmt(w)}f')
            if st['stroke-linecap'] != 'round':
                args.append(f'cap = {CAP[st["stroke-linecap"]]}')
            if st['stroke-linejoin'] != 'round':
                args.append(f'join = {JOIN[st["stroke-linejoin"]]}')
        if st['fill-rule'] == 'evenodd':
            args.append('evenOdd = true')
        lines.append('            p(' + ', '.join(args) + ')')
    lines.append('        }')
    lines.append('    }')
    lines.append('')
lines.append('''    private inline fun piece(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 45.dp,
            defaultHeight = 45.dp,
            viewportWidth = 45f,
            viewportHeight = 45f,
        ).apply(block).build()

    private fun ImageVector.Builder.p(
        d: String,
        fill: Color?,
        stroke: Color?,
        width: Float = 1.5f,
        cap: StrokeCap = StrokeCap.Round,
        join: StrokeJoin = StrokeJoin.Round,
        evenOdd: Boolean = false,
    ) {
        addPath(
            pathData = addPathNodes(d),
            pathFillType = if (evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
            fill = fill?.let { SolidColor(it) },
            stroke = stroke?.let { SolidColor(it) },
            strokeLineWidth = if (stroke != null) width else 0f,
            strokeLineCap = cap,
            strokeLineJoin = join,
            strokeLineMiter = 4f,
        )
    }
}''')
open(OUT, 'w').write('\n'.join(lines) + '\n')
print('ok', OUT)
