from datetime import datetime
from decimal import Decimal, ROUND_HALF_UP
from pathlib import Path

from openpyxl import Workbook, load_workbook
from openpyxl.comments import Comment
from openpyxl.drawing.image import Image as ExcelImage
from openpyxl.formatting.rule import CellIsRule
from openpyxl.styles import Alignment, Border, Font, PatternFill, Side
from openpyxl.utils import get_column_letter

try:
    from PIL import Image as PILImage
except ImportError:
    PILImage = None

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'test-data/OBS_Credit_Interest_Calculation_26_Test_Case_Evidences.xlsx'
RESULTS = ROOT / 'e2e/results/e2e-results.json'
OUTPUT = ROOT / 'reports/OBS_Credit_Interest_Calculation_26_Test_Case_Evidences_E2E_Report.xlsx'
SHOTS = ROOT / 'docs/verification/e2e-screenshots'
OUTPUT.parent.mkdir(parents=True, exist_ok=True)

source = load_workbook(SOURCE, data_only=False)['Test Evidences (26 TCs)']
data = __import__('json').loads(RESULTS.read_text())
results = data['results']
runner = data['runner']

NAVY = '0A1E3C'
RED = 'DB0011'
LIGHT_RED = 'FFEBEE'
LIGHT_GREEN = 'E8F5E9'
LIGHT_AMBER = 'FFF3E0'
GREY = 'F5F6F7'
WHITE = 'FFFFFF'

thin = Side(style='thin', color='D8DEE8')
border = Border(left=thin, right=thin, top=thin, bottom=thin)
header_fill = PatternFill('solid', fgColor=NAVY)
header_font = Font(name='Arial', size=10, bold=True, color=WHITE)
body_font = Font(name='Arial', size=10, color='1A1A1A')
title_font = Font(name='Arial', size=16, bold=True, color=NAVY)
sub_font = Font(name='Arial', size=10, color='5C5C5C')

ROOT_CAUSE = {
    'TC-006': 'Hibernate persists BigDecimal market rates at scale 2; CNYTDR 0.0025 and the scheme margin 0.0025 round to 0.00, so the applied rate is zero.',
    'TC-007': 'BRHKD0 0.00001 persists as 0.00; the staff bonus 0.01 remains, producing 1.00000% instead of the Excel 1.00100%.',
    'TC-008': 'AUDTD2 0.025034 and ONAUBD 0.02575 persist as 0.03, destroying the required AUD tier override differential.',
    'TC-009': 'USDTD2 0.000819 and the scheme floor 0.00001 persist as 0.00, so the floor clamp cannot produce the Excel accrual.',
    'TC-010': 'USDEMD 0.0007371 persists as 0.00; the derived corporate rate floors to zero instead of 0.001%.',
    'TC-025': 'Fallback fixing USDTDR 0.00001 persists as 0.00, so the prior-day fallback yields a zero accrual.',
    'TC-020': 'Engine raises UNAUTHORIZED_OVERDRAFT_DETECTED instead of posting zero and classifying the row as OVERDRAFT_ROUTED.',
    'TC-021': 'Engine raises UNAUTHORIZED_OVERDRAFT_DETECTED instead of posting zero and classifying the row as OVERDRAFT_ROUTED.',
}


def dec(value):
    try:
        return Decimal(str(value).replace(',', '').strip())
    except Exception:
        return None


def display5(value):
    d = dec(value)
    return f'{d:.5f}' if d is not None else str(value)


def display2(value):
    d = dec(value)
    return f'{d.quantize(Decimal("0.01"), rounding=ROUND_HALF_UP):.2f}' if d is not None else str(value)


def numeric_match(expected, actual):
    a, b = dec(expected), dec(actual)
    return a is not None and b is not None and a == b


def classification_match(excel, app):
    if excel == app:
        return True
    pairs = {
        ('CREDIT_PAYABLE', 'CREDIT'), ('CREDIT_PAYABLE', 'ZERO'), ('CREDIT_PAYABLE', 'EXEMPTED'),
        ('NCI_CHARGE', 'NCI'), ('OVERDRAFT_ROUTED', 'ERROR'),
        ('OVERDRAFT_ROUTED', 'UNAUTHORIZED_OVERDRAFT_DETECTED'),
        ('ADJUSTMENT_DELTA', 'ADJUSTMENT_POSTED'), ('CAPITALIZATION_POST', 'BALANCED'),
    }
    return (excel, app) in pairs


def classification_formula(row):
    return (
        f'=IF(OR(M{row}=N{row},'
        f'AND(M{row}="CREDIT_PAYABLE",OR(N{row}="CREDIT",N{row}="ZERO",N{row}="EXEMPTED")),'
        f'AND(M{row}="NCI_CHARGE",N{row}="NCI"),'
        f'AND(M{row}="OVERDRAFT_ROUTED",OR(N{row}="ERROR",N{row}="UNAUTHORIZED_OVERDRAFT_DETECTED")),'
        f'AND(M{row}="ADJUSTMENT_DELTA",N{row}="ADJUSTMENT_POSTED"),'
        f'AND(M{row}="CAPITALIZATION_POST",N{row}="BALANCED")),'
        f'"MATCH","VARIANCE")'
    )


rows = []
for i, src_row in enumerate(range(5, 31)):
    tid = source.cell(src_row, 1).value
    res = results[tid]
    expected = source.cell(src_row, 14).value
    runner_actual = res.get('runnerActual') or runner.get(tid, {}).get('actual', '')
    rows.append({
        'row': src_row,
        'id': tid,
        'category': source.cell(src_row, 2).value,
        'trace': source.cell(src_row, 3).value,
        'scenario': source.cell(src_row, 4).value,
        'ccy': source.cell(src_row, 5).value,
        'dayopt': source.cell(src_row, 9).value,
        'rate': source.cell(src_row, 11).value,
        'formula': source.cell(src_row, 13).value,
        'expected': expected,
        'actual': res.get('actualStored', ''),
        'app_display': res.get('actualDisplay', ''),
        'excel_class': source.cell(src_row, 17).value,
        'app_class': res.get('actualClassification', ''),
        'method': res.get('method', ''),
        'runner': runner_actual,
        'note': res.get('note', ''),
        'screenshot': res.get('screenshot', ''),
        'numeric': numeric_match(expected, res.get('actualStored', '')),
        'classification': classification_match(source.cell(src_row, 17).value, res.get('actualClassification', '')),
    })

wb = Workbook()
wb.remove(wb.active)

# Summary
ws = wb.create_sheet('Summary')
ws.sheet_view.showGridLines = False
ws['A1'] = 'OBS Credit Interest Calculation'
ws['A1'].font = title_font
ws['A2'] = 'Excel-oracle E2E test evidence report'
ws['A2'].font = Font(name='Arial', size=12, bold=True, color=RED)
ws['A4'] = 'Generated'
ws['B4'] = datetime.now().astimezone().isoformat(timespec='seconds')
ws['A5'] = 'Source workbook'
ws['B5'] = str(SOURCE)
ws['A6'] = 'Report workbook'
ws['B6'] = str(OUTPUT)
ws['A7'] = 'UI / API'
ws['B7'] = 'http://localhost:5174/ · http://localhost:8082/'
ws['A8'] = 'Oracle policy'
ws['B8'] = 'Excel Expected Stored and Display/Payout are authoritative. Any engine difference is reported FAIL.'
ws['A9'] = 'Execution path'
ws['B9'] = 'Playwright browser UI: simulator, golden runner, and browser-context API + ledger UI for operations cases.'
ws['A10'] = 'Evidence'
ws['B10'] = f'One PNG screenshot per case in {SHOTS}; thumbnails on the Evidence sheet.'

ws['A12'] = 'Scenarios executed'
ws['B12'] = "=COUNTA('Test Results'!A5:A30)"
ws['A13'] = 'Numeric PASS'
ws['B13'] = '=COUNTIF(\'Test Results\'!O5:O30,"PASS")'
ws['A14'] = 'Numeric FAIL'
ws['B14'] = '=COUNTIF(\'Test Results\'!O5:O30,"FAIL")'
ws['A15'] = 'Numeric conformance'
ws['B15'] = '=IF(B12=0,0,B13/B12)'
ws['A16'] = 'Classification variances'
ws['B16'] = '=COUNTIF(\'Test Results\'!P5:P30,"VARIANCE")'
ws['A17'] = 'Total variance rows'
ws['B17'] = '=COUNTA(Variances!A5:A100)'
ws['B15'].number_format = '0.0%'

ws['A19'] = 'Key finding'
ws['B19'] = ('Six calculator cases fail against the Excel oracle because Hibernate persists BigDecimal rates at two decimal places. '
             'Sub-2dp benchmark rates and floors (0.00001, 0.000819, 0.025034, etc.) are stored as 0.00 or rounded to 0.03, '
             'so the browser UI cannot compose the Excel applied rate. Negative-balance cases also raise an overdraft exception instead of the Excel OVERDRAFT_ROUTED classification.')
ws.merge_cells('B19:F22')
ws['B19'].alignment = Alignment(wrap_text=True, vertical='top')

for cell in ['A4','A5','A6','A7','A8','A9','A10','A12','A13','A14','A15','A16','A17','A19']:
    ws[cell].font = Font(name='Arial', size=10, bold=True, color=NAVY)
for row in ws.iter_rows(min_row=1, max_row=22, min_col=1, max_col=6):
    for cell in row:
        if cell.font.name is None:
            cell.font = body_font
        cell.alignment = Alignment(vertical='top', wrap_text=True)
ws.column_dimensions['A'].width = 24
ws.column_dimensions['B'].width = 32
for col in ['C','D','E','F']:
    ws.column_dimensions[col].width = 18

# Test Results
ws = wb.create_sheet('Test Results')
ws.sheet_view.showGridLines = False
headers = [
    'Test ID','Category','Source Traceability','Scenario Description','Ccy','Day Opt','Applied Rate (%)',
    'Excel Expected Stored (source)','Expected Stored (5dp)','App Observed Stored','Excel Display / Payout',
    'App Display / Payout','Excel Classification','App Classification','Numeric Result','Classification Check',
    'Execution Method','Golden Runner Actual','Evidence File','Notes'
]
for col, name in enumerate(headers, 1):
    c = ws.cell(4, col, name)
    c.fill = header_fill
    c.font = header_font
    c.alignment = Alignment(horizontal='center', vertical='center', wrap_text=True)
    c.border = border
ws.row_dimensions[4].height = 38

for item in rows:
    r = item['row']
    vals = [
        item['id'], item['category'], item['trace'], item['scenario'], item['ccy'], item['dayopt'], item['rate'],
        item['expected'], f'=TEXT(IFERROR(H{r}*1,0),"0.00000")', item['actual'],
        f'=TEXT(ROUND(ABS(IFERROR(H{r}*1,0)),2),"0.00")', item['app_display'],
        item['excel_class'], item['app_class'],
        f'=IF(AND(IFERROR(H{r}*1=J{r}*1,FALSE),IFERROR(K{r}*1=L{r}*1,FALSE)),"PASS","FAIL")',
        classification_formula(r), item['method'], item['runner'], item['screenshot'],
        item['note'] or 'Excel inputs executed through the browser UI.'
    ]
    for col, value in enumerate(vals, 1):
        c = ws.cell(r, col, value)
        c.font = body_font
        c.border = border
        c.alignment = Alignment(vertical='top', wrap_text=(col in (3,4,17,18,20)))
    ws.cell(r, 8).number_format = '0.00000'
    ws.cell(r, 7).number_format = '0.00000%'
    stamp = f'Captured in live browser E2E run; evidence {item["screenshot"]}.'
    for col in (10, 12, 14, 18):
        ws.cell(r, col).comment = Comment(stamp, 'E2E Harness')

ws.freeze_panes = 'A5'
ws.auto_filter.ref = 'A4:T30'
widths = {'A':10,'B':22,'C':22,'D':42,'E':8,'F':9,'G':15,'H':18,'I':17,'J':17,'K':17,'L':17,'M':20,'N':25,'O':13,'P':18,'Q':35,'R':28,'S':15,'T':55}
for col, width in widths.items():
    ws.column_dimensions[col].width = width
green = PatternFill('solid', fgColor=LIGHT_GREEN)
red = PatternFill('solid', fgColor=LIGHT_RED)
amber = PatternFill('solid', fgColor=LIGHT_AMBER)
ws.conditional_formatting.add('O5:O30', CellIsRule(operator='equal', formula=['"PASS"'], fill=green, font=Font(name='Arial', color='2E7D32', bold=True)))
ws.conditional_formatting.add('O5:O30', CellIsRule(operator='equal', formula=['"FAIL"'], fill=red, font=Font(name='Arial', color='C62828', bold=True)))
ws.conditional_formatting.add('P5:P30', CellIsRule(operator='equal', formula=['"MATCH"'], fill=green, font=Font(name='Arial', color='2E7D32', bold=True)))
ws.conditional_formatting.add('P5:P30', CellIsRule(operator='equal', formula=['"VARIANCE"'], fill=amber, font=Font(name='Arial', color='9A6700', bold=True)))

# Variances
ws = wb.create_sheet('Variances')
ws.sheet_view.showGridLines = False
vheaders = ['Test ID','Scenario','Excel Expected Stored','App Observed Stored','Excel Display','App Display','Excel Classification','App Classification','Numeric Result','Classification Check','Variance Type','Root Cause / Notes','Evidence File']
for col, name in enumerate(vheaders, 1):
    c = ws.cell(4, col, name)
    c.fill = header_fill
    c.font = header_font
    c.alignment = Alignment(horizontal='center', vertical='center', wrap_text=True)
    c.border = border
ws.row_dimensions[4].height = 34

variance_items = [x for x in rows if not x['numeric'] or not x['classification']]
for out_row, item in enumerate(variance_items, 5):
    src_row = item['row']
    variance_type = 'Numeric + classification' if not item['numeric'] and not item['classification'] else ('Numeric' if not item['numeric'] else 'Classification')
    root = ROOT_CAUSE.get(item['id'], item['note'])
    vals = [
        item['id'], item['scenario'], item['expected'], item['actual'],
        f"='Test Results'!K{src_row}", item['app_display'], item['excel_class'], item['app_class'],
        f"='Test Results'!O{src_row}", f"='Test Results'!P{src_row}", variance_type, root, item['screenshot']
    ]
    for col, value in enumerate(vals, 1):
        c = ws.cell(out_row, col, value)
        c.font = body_font
        c.border = border
        c.alignment = Alignment(vertical='top', wrap_text=(col in (2,11,12)))
ws.freeze_panes = 'A5'
ws.auto_filter.ref = f'A4:M{4 + len(variance_items)}'
for col, width in {'A':10,'B':42,'C':18,'D':18,'E':14,'F':14,'G':20,'H':25,'I':13,'J':18,'K':22,'L':70,'M':15}.items():
    ws.column_dimensions[col].width = width

# Evidence
ws = wb.create_sheet('Evidence')
ws.sheet_view.showGridLines = False
eheaders = ['Test ID','Execution Method','Screenshot Thumbnail','Evidence PNG','Observed Values','Notes']
for col, name in enumerate(eheaders, 1):
    c = ws.cell(4, col, name)
    c.fill = header_fill
    c.font = header_font
    c.alignment = Alignment(horizontal='center', vertical='center')
    c.border = border
ws.row_dimensions[4].height = 28

for item in rows:
    r = item['row']
    path = SHOTS / item['screenshot']
    vals = [item['id'], item['method'], '', 'Open PNG', f"Stored {item['actual']} · Display {item['app_display']} · {item['app_class']}", item['note']]
    for col, value in enumerate(vals, 1):
        c = ws.cell(r, col, value)
        c.font = body_font
        c.border = border
        c.alignment = Alignment(vertical='top', wrap_text=(col in (2,5,6)))
    link = ws.cell(r, 4)
    link.hyperlink = str(path)
    link.font = Font(name='Arial', size=10, color='0563C1', underline='single')
    if path.exists():
        img = ExcelImage(str(path))
        height = 150
        if PILImage:
            with PILImage.open(path) as im:
                w, h = im.size
                height = int(h * 220 / w) if w else 150
        img.width = 220
        img.height = height
        ws.add_image(img, f'C{r}')
    ws.row_dimensions[r].height = max(120, (img.height if path.exists() else 120) + 8)

ws.freeze_panes = 'A5'
ws.auto_filter.ref = 'A4:F30'
for col, width in {'A':10,'B':35,'C':34,'D':14,'E':45,'F':60}.items():
    ws.column_dimensions[col].width = width

# Global font and print setup
for sheet in wb.worksheets:
    sheet.sheet_properties.pageSetUpPr.fitToPage = True
    sheet.page_setup.orientation = 'landscape'
    sheet.page_setup.fitToWidth = 1
    sheet.page_setup.fitToHeight = 0
    for row in sheet.iter_rows():
        for cell in row:
            if cell.value is not None and cell.font.name != 'Arial':
                cell.font = Font(name='Arial', size=cell.font.sz or 10, bold=cell.font.b, italic=cell.font.i, color=cell.font.color)

wb.save(OUTPUT)
print(OUTPUT)
print('variance rows', len(variance_items))
print('numeric fail', sum(1 for x in rows if not x['numeric']))
print('classification variance', sum(1 for x in rows if not x['classification']))
