# -*- coding: utf-8 -*-
"""按攀枝花学院毕业设计(论文)撰写规范化要求，将 论文正文.md 排版为 docx 交付稿。"""
import re, os
from docx import Document
from docx.shared import Pt, Cm, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING, WD_TAB_ALIGNMENT
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.section import WD_SECTION
from docx.oxml.ns import qn
from docx.oxml import OxmlElement

BASE = r"D:\codegitee\part-time-jobs-on-campus\docs\论文"
MD_PATH = os.path.join(BASE, "论文正文.md")
FIG_DIR = os.path.join(BASE, "figures", "png")
OUT = os.path.join(BASE, "《高校勤工助学管理系统的设计与实现》论文.docx")
LIST_CSV = os.path.join(BASE, "图表清单记录.txt")

SONG, HEI, LATIN = "宋体", "黑体", "Times New Roman"
FIG_CAP = re.compile(r"^图\s*\d+\s*[.．]\s*\d+")
TAB_CAP = re.compile(r"^表\s*\d+\s*[.．]\s*\d+")
IMG = re.compile(r"\[插图：(\S+\.png)\]")
REF = re.compile(r"^\[\d+\]")
CH_NUM = re.compile(r"^\d+\s*[　\s]")


def set_run(run, east=SONG, size=12, bold=False, latin=LATIN):
    run.font.name = latin
    rpr = run._element.get_or_add_rPr()
    rfonts = rpr.find(qn("w:rFonts"))
    if rfonts is None:
        rfonts = OxmlElement("w:rFonts")
        rpr.append(rfonts)
    rfonts.set(qn("w:ascii"), latin)
    rfonts.set(qn("w:hAnsi"), latin)
    rfonts.set(qn("w:eastAsia"), east)
    run.font.size = Pt(size)
    run.bold = bold


def set_pf(pf, line=None, first_indent=None, before=0, after=0):
    if line is not None:
        pf.line_spacing_rule = WD_LINE_SPACING.EXACTLY
        pf.line_spacing = Pt(line)
    if first_indent is not None:
        pf.first_line_indent = Pt(first_indent)
    pf.space_before = Pt(before)
    pf.space_after = Pt(after)


def add_para(doc, text, east=SONG, size=12, bold=False, align=WD_ALIGN_PARAGRAPH.JUSTIFY,
             line=20, first_indent=24, before=0, after=0):
    p = doc.add_paragraph()
    set_pf(p.paragraph_format, line=line, first_indent=first_indent, before=before, after=after)
    p.alignment = align
    for tk in re.split(r"(\*\*.+?\*\*)", text):
        if not tk:
            continue
        if tk.startswith("**") and tk.endswith("**"):
            r = p.add_run(tk[2:-2])
            set_run(r, east, size, True)
        else:
            r = p.add_run(tk)
            set_run(r, east, size, bold)
    return p


def blank(doc, n=1, size=12):
    for _ in range(n):
        add_para(doc, "", size=size, first_indent=None)


def heading(doc, text, level=1, size=16, align=WD_ALIGN_PARAGRAPH.CENTER,
            line=30, before=6, after=12):
    """用内置 Heading 样式建标题（保证自动目录能按大纲级别抓取），同时把字体覆盖为黑体/黑字。"""
    p = doc.add_paragraph()
    p.style = doc.styles["Heading %d" % level]
    set_pf(p.paragraph_format, line=line, before=before, after=after)
    p.alignment = align
    r = p.add_run(text)
    set_run(r, HEI, size, True)
    r.font.color.rgb = RGBColor(0, 0, 0)
    return p


def setup_section(s):
    s.page_width = Cm(21.0); s.page_height = Cm(29.7)
    s.left_margin = Cm(3.0); s.right_margin = Cm(3.0)
    s.top_margin = Cm(3.0); s.bottom_margin = Cm(2.5)
    s.header_distance = Cm(2.2); s.footer_distance = Cm(1.8)


def _pn_type(section):
    pg = section._sectPr.find(qn("w:pgNumType"))
    if pg is None:
        pg = OxmlElement("w:pgNumType")
        section._sectPr.append(pg)
    return pg


def add_header(section, right_text):
    header = section.header
    header.is_linked_to_previous = False
    p = header.paragraphs[0]
    p.text = ""
    set_pf(p.paragraph_format, line=14)
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    p.paragraph_format.tab_stops.add_tab_stop(Cm(15.0), WD_TAB_ALIGNMENT.RIGHT)
    r1 = p.add_run("攀枝花学院本科毕业设计（论文）")
    set_run(r1, SONG, 10.5)
    p.add_run("\t")
    r2 = p.add_run(right_text)
    set_run(r2, SONG, 10.5)


def add_footer_num(section, fmt, restart=None):
    footer = section.footer
    footer.is_linked_to_previous = False
    p = footer.paragraphs[0]
    p.text = ""
    set_pf(p.paragraph_format, line=12)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run()
    a = OxmlElement("w:fldChar"); a.set(qn("w:fldCharType"), "begin")
    b = OxmlElement("w:instrText"); b.set(qn("xml:space"), "preserve"); b.text = " PAGE "
    c = OxmlElement("w:fldChar"); c.set(qn("w:fldCharType"), "end")
    r._r.append(a); r._r.append(b); r._r.append(c)
    set_run(r, SONG, 9)
    pg = _pn_type(section)
    pg.set(qn("w:fmt"), fmt)
    if restart is not None:
        pg.set(qn("w:start"), str(restart))


def empty_header_footer(section):
    section.header.is_linked_to_previous = False
    section.header.paragraphs[0].text = ""
    section.footer.is_linked_to_previous = False
    section.footer.paragraphs[0].text = ""


def set_three_line(table):
    tblPr = table._tbl.tblPr
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "bottom"):
        el = OxmlElement("w:" + edge)
        el.set(qn("w:val"), "single"); el.set(qn("w:sz"), "12")
        el.set(qn("w:space"), "0"); el.set(qn("w:color"), "000000")
        borders.append(el)
    for edge in ("left", "right", "insideH", "insideV"):
        el = OxmlElement("w:" + edge)
        el.set(qn("w:val"), "none"); el.set(qn("w:sz"), "0"); el.set(qn("w:space"), "0")
        borders.append(el)
    tblPr.append(borders)
    if table.rows:
        for cell in table.rows[0].cells:
            tcPr = cell._tc.get_or_add_tcPr()
            tcB = OxmlElement("w:tcBorders")
            bt = OxmlElement("w:bottom")
            bt.set(qn("w:val"), "single"); bt.set(qn("w:sz"), "6")
            bt.set(qn("w:space"), "0"); bt.set(qn("w:color"), "000000")
            tcB.append(bt); tcPr.append(tcB)


def fill_table(doc, rows):
    ncols = max(len(r) for r in rows)
    t = doc.add_table(rows=len(rows), cols=ncols)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, rd in enumerate(rows):
        for j in range(ncols):
            val = rd[j] if j < len(rd) else ""
            cell = t.cell(i, j)
            p = cell.paragraphs[0]
            p.text = ""
            set_pf(p.paragraph_format, line=14)
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            r = p.add_run(val)
            set_run(r, SONG, 10.5, bold=(i == 0))
    set_three_line(t)
    return t


def insert_toc(doc):
    p = doc.add_paragraph()
    set_pf(p.paragraph_format, line=18)
    fld1 = OxmlElement("w:fldChar"); fld1.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText"); instr.set(qn("xml:space"), "preserve")
    instr.text = ' TOC \\o "1-3" \\h \\z \\u '
    fld2 = OxmlElement("w:fldChar"); fld2.set(qn("w:fldCharType"), "separate")
    t = OxmlElement("w:t"); t.text = ""
    fld3 = OxmlElement("w:fldChar"); fld3.set(qn("w:fldCharType"), "end")
    r = p.add_run()
    r._r.append(fld1); r._r.append(instr); r._r.append(fld2)
    r2 = p.add_run(); r2._r.append(t)
    r3 = p.add_run(); r3._r.append(fld3)
    set_run(r, size=10.5); set_run(r2, size=10.5); set_run(r3, size=10.5)


def insert_front_pages_before_ch1(doc, chapter_title, fig_list, tab_list):
    """在第一章前依次插入：目录、插图清单、附表清单 三个前置页（均无数字页码）。"""
    def heading(text):
        p = doc.add_paragraph()
        set_pf(p.paragraph_format, line=30, before=6, after=12)
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(text)
        set_run(r, HEI, 16, True)

    def plain(text):
        add_para(doc, text, SONG, 10.5, align=WD_ALIGN_PARAGRAPH.LEFT, first_indent=None, line=16)

    # 目录
    s = doc.add_section(WD_SECTION.NEW_PAGE)
    setup_section(s)
    add_header(s, "")
    add_footer_num(s, "lowerRoman", None)
    heading("目　　录")
    blank(doc, 1)
    insert_toc(doc)
    # 插图清单
    s = doc.add_section(WD_SECTION.NEW_PAGE)
    setup_section(s)
    add_header(s, "")
    add_footer_num(s, "lowerRoman", None)
    heading("插 图 清 单")
    blank(doc, 1)
    for f in fig_list:
        plain(f)
    # 附表清单
    s = doc.add_section(WD_SECTION.NEW_PAGE)
    setup_section(s)
    add_header(s, "")
    add_footer_num(s, "lowerRoman", None)
    heading("附 表 清 单")
    blank(doc, 1)
    for t in tab_list:
        plain(t)


def parse_blocks(md):
    blocks = []
    lines = md.split("\n")
    i = 0
    while i < len(lines):
        s = lines[i].strip()
        if not s:
            i += 1; continue
        if s.startswith("## "):
            blocks.append(("h2", s[3:].strip())); i += 1; continue
        if s.startswith("### "):
            blocks.append(("h3", s[4:].strip())); i += 1; continue
        if s.startswith("#### "):
            blocks.append(("h4", s[5:].strip())); i += 1; continue
        if s == "---":
            i += 1; continue
        if s.startswith("> "):
            m = IMG.search(s)
            if m:
                blocks.append(("img", m.group(1)))
            else:
                blocks.append(("note", s[2:].strip()))
            i += 1; continue
        if s.startswith("|"):
            rows = []
            while i < len(lines) and lines[i].strip().startswith("|"):
                rows.append([c.strip() for c in lines[i].strip().strip("|").split("|")])
                i += 1
            if len(rows) > 1 and all(re.fullmatch(r":?-+:?", c) for c in rows[1]):
                rows.pop(1)
            blocks.append(("table", rows))
            continue
        blocks.append(("para", s))
        i += 1
    return blocks


def main():
    with open(MD_PATH, encoding="utf-8") as f:
        md = f.read()
    blocks = parse_blocks(md)

    doc = Document()
    normal = doc.styles["Normal"]
    normal.font.name = LATIN
    _rpr = normal.element.get_or_add_rPr()
    _rf = _rpr.find(qn("w:rFonts"))
    if _rf is None:
        _rf = OxmlElement("w:rFonts")
        _rpr.append(_rf)
    _rf.set(qn("w:ascii"), LATIN)
    _rf.set(qn("w:hAnsi"), LATIN)
    _rf.set(qn("w:eastAsia"), SONG)
    normal.font.size = Pt(12)

    # 预扫描：收集图题与表题
    fig_list, tab_list = [], []
    for bi in range(len(blocks) - 1):
        k, d = blocks[bi]
        if k == "para" and FIG_CAP.match(d) and blocks[bi + 1][0] == "img" and d not in fig_list:
            fig_list.append(d)
        if k == "para" and TAB_CAP.match(d) and blocks[bi + 1][0] == "table" and d not in tab_list:
            tab_list.append(d)
    pending_cap = None
    toc_inserted = False

    sec = doc.sections[0]
    setup_section(sec)
    empty_header_footer(sec)
    # ---- 封面 ----
    blank(doc, 4)
    add_para(doc, "攀枝花学院本科毕业设计（论文）", east=HEI, size=16,
             align=WD_ALIGN_PARAGRAPH.CENTER, first_indent=None, line=30)
    blank(doc, 3)
    add_para(doc, "高校勤工助学管理系统的设计与实现", east=HEI, size=22,
             align=WD_ALIGN_PARAGRAPH.CENTER, first_indent=None, line=36)
    blank(doc, 4)
    add_para(doc, "学生姓名：　＿＿＿＿＿＿＿＿＿", size=14, first_indent=None, line=28)
    add_para(doc, "学生学号：　＿＿＿＿＿＿＿＿＿", size=14, first_indent=None, line=28)
    add_para(doc, "院（系）：　＿＿＿＿＿＿＿＿＿", size=14, first_indent=None, line=28)
    add_para(doc, "年级专业：　＿＿＿＿＿＿＿＿＿", size=14, first_indent=None, line=28)
    add_para(doc, "指导教师：　＿＿＿＿＿＿＿＿＿", size=14, first_indent=None, line=28)
    blank(doc, 3)
    add_para(doc, "二〇二六年　　　月", size=14, align=WD_ALIGN_PARAGRAPH.CENTER, first_indent=None, line=28)

    current_header = ""

    def new_section(header_text, fmt, restart):
        s = doc.add_section(WD_SECTION.NEW_PAGE)
        setup_section(s)
        add_header(s, header_text)
        add_footer_num(s, fmt, restart)
        return s

    def emit_chapter_heading(title):
        if CH_NUM.match(title):
            sec = new_section(title, "decimal", 1)
        else:
            sec = new_section(title, "decimal", None)
        heading(doc, title, level=1, size=16, line=30, before=6, after=12)

    i = 0
    while i < len(blocks):
        kind, data = blocks[i]

        if kind == "h2":
            title = data
            if title.startswith("摘") or title.upper().startswith("ABSTRACT"):
                sec = new_section("", "lowerRoman", None)
                disp = "摘　　要" if title.startswith("摘") else "ABSTRACT"
                heading(doc, disp, level=1, size=16, line=30, before=6, after=12)
            elif title.startswith("目") or title.startswith("图") or title.startswith("表") or title == "目录":
                sec = new_section("", "lowerRoman", None)
                heading(doc, title.replace("　", "").strip(), level=1, size=16, line=30, before=6, after=12)
            elif CH_NUM.match(title) or title.startswith("参考文献") or title.startswith("致"):
                if not toc_inserted and CH_NUM.match(title):
                    toc_inserted = True
                    insert_front_pages_before_ch1(doc, title, fig_list, tab_list)
                emit_chapter_heading(title)
            else:
                emit_chapter_heading(title)
            i += 1
            continue

        if kind == "img":
            img_path = os.path.join(FIG_DIR, data)
            p = doc.add_paragraph()
            set_pf(p.paragraph_format, before=4, after=2)
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            width = Cm(6.5) if data.startswith("screenshot_m") else Cm(14.0)
            if os.path.exists(img_path):
                run = p.add_run()
                run.add_picture(img_path, width=width)
            # 图题在图下
            if pending_cap:
                pc = doc.add_paragraph()
                set_pf(pc.paragraph_format, line=16, after=8)
                pc.alignment = WD_ALIGN_PARAGRAPH.CENTER
                rc = pc.add_run(pending_cap)
                set_run(rc, SONG, 10.5)
                pending_cap = None
            i += 1
            continue

        if kind == "h3":
            heading(doc, data, level=2, size=15, align=WD_ALIGN_PARAGRAPH.LEFT, line=24, before=6, after=6)
            i += 1
            continue

        if kind == "h4":
            heading(doc, data, level=3, size=14, align=WD_ALIGN_PARAGRAPH.LEFT, line=22, before=4, after=4)
            i += 1
            continue

        if kind == "table":
            # 表题在上
            if i > 0 and blocks[i-1][0] == "para" and TAB_CAP.match(blocks[i-1][1] or ""):
                cap = blocks[i-1][1]
                pc = doc.add_paragraph()
                set_pf(pc.paragraph_format, line=16, before=6, after=4)
                pc.alignment = WD_ALIGN_PARAGRAPH.CENTER
                rc = pc.add_run(cap)
                set_run(rc, SONG, 10.5)
            fill_table(doc, data)
            i += 1
            continue

        if kind == "para":
            text = data
            if FIG_CAP.match(text) and i + 1 < len(blocks) and blocks[i+1][0] == "img":
                pending_cap = text
                i += 1
                continue
            if REF.match(text):
                add_para(doc, text, SONG, 10.5, align=WD_ALIGN_PARAGRAPH.LEFT, first_indent=None, line=16)
                i += 1
                continue
            # 摘要/关键词行
            if text.startswith("**关键词") or text.startswith("**Keywords"):
                add_para(doc, text, SONG, 12, align=WD_ALIGN_PARAGRAPH.LEFT, first_indent=None)
                i += 1
                continue
            add_para(doc, text, SONG, 12)
            i += 1
            continue

        if kind == "note":
            i += 1
            continue
        i += 1

    _uf = OxmlElement("w:updateFields")
    _uf.set(qn("w:val"), "true")
    doc.settings.element.append(_uf)
    doc.save(OUT)
    with open(LIST_CSV, "w", encoding="utf-8") as f:
        f.write("=== 图 ===\n")
        for x in fig_list: f.write(x + "\n")
        f.write("\n=== 表 ===\n")
        for x in tab_list: f.write(x + "\n")
        f.write(f"\n图数量：{len(fig_list)}   表数量：{len(tab_list)}\n")
    print("生成完成：", OUT)
    print("图", len(fig_list), "表", len(tab_list))


if __name__ == "__main__":
    main()