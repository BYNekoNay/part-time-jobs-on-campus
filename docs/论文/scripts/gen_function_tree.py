# -*- coding: utf-8 -*-
"""
生成《高校勤工助学管理系统的设计与实现》系统功能结构图（严格四层）

层级定义：
  L1 标题  = 高校勤工助学管理系统
  L2 角色  = 学生 / 雇佣单位 / 学校管理员
  L3 大功能 = 功能模块（竖排文字窄框）
  L4 小功能 = 具体功能点（同为竖排文字窄框，横向成排挂在父模块下方）

输出 4 个 SVG 到 ../figures/：
  fig_4_1_function_tree.svg            总图（只画前三层）
  fig_4_1_function_tree_student.svg    学生（四层展开）
  fig_4_1_function_tree_employer.svg   雇佣单位（四层展开）
  fig_4_1_function_tree_admin.svg      学校管理员（四层展开）

风格：白底、直角矩形、实线连接、无箭头、无渐变（对齐参考图与已提交图表规范）
"""
import os

ROOT_NAME = "高校勤工助学管理系统"
FONT = "'Microsoft YaHei','SimHei',sans-serif"
LINE = "#94a3b8"
TEXT = "#1e293b"
ROOT_BG = "#1a365d"

ROLES = [
    dict(
        key="student", name="学生", color="#2b6cb0", light="#f2f7fd",
        modules=[
            ("注册登录", ["账号注册", "登录认证", "密码修改"]),
            ("个人中心", ["档案维护", "简历上传", "推荐偏好"]),
            ("岗位浏览", ["岗位搜索", "多条件筛选", "岗位详情", "收藏订阅"]),
            ("岗位报名", ["提交报名", "撤销报名", "报名申诉"]),
            ("录用雇佣", ["录用确认", "雇佣记录", "退出申请"]),
            ("考勤工时", ["签到签退", "请假申请", "工时查看", "工时申诉"]),
            ("工资结算", ["结算查看", "工资确认", "工资申诉"]),
            ("信誉纠纷", ["单位评价", "信誉查看", "仲裁申请", "纠纷申请"]),
            ("消息通知", ["公告查看", "站内消息"]),
        ],
    ),
    dict(
        key="employer", name="雇佣单位", color="#16a34a", light="#f1faf4",
        modules=[
            ("注册审核", ["单位注册", "资质上传", "审核进度", "驳回重提"]),
            ("岗位管理", ["发布岗位", "修改下架", "保证金缴纳", "岗位取消"]),
            ("报名审核", ["报名查看", "单条审核", "批量审核"]),
            ("录用名额", ["录用名单", "名额管理", "退出审核"]),
            ("考勤管理", ["考勤查看", "异常修正", "请假审核"]),
            ("工时工资", ["工时确认", "结算生成", "发放凭证", "工资导出"]),
            ("评价纠纷", ["学生评价", "信誉查看", "仲裁申请", "纠纷配合"]),
            ("统计通知", ["单位统计", "通知发布"]),
        ],
    ),
    dict(
        key="admin", name="学校管理员", color="#d97706", light="#fef8ee",
        modules=[
            ("用户管理", ["学生信息", "单位信息", "管理员信息", "批量导入"]),
            ("审核管理", ["单位审核", "岗位审核", "批量审核", "时效监管"]),
            ("业务监管", ["报名信息", "雇佣记录", "考勤统计", "工资审核"]),
            ("保证金管理", ["比例配置", "收支流水", "冻结解冻", "扣除退还"]),
            ("纠纷仲裁", ["纠纷受理", "调解处理", "凭证生成", "仲裁审核"]),
            ("信誉治理", ["评价审核", "信誉调整", "黑名单", "账号冻结"]),
            ("统计分析", ["全局看板", "岗位分布", "工资趋势", "信誉分布"]),
            ("通知公告", ["发布公告", "修改下架"]),
            ("系统管理", ["账号管理", "参数配置", "数据字典", "操作日志"]),
        ],
    ),
]

OUT_DIR = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "figures"))


def esc(s):
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


class Svg:
    def __init__(self, w, h):
        self.w, self.h, self.p = w, h, []

    def rect(self, x, y, w, h, fill="#ffffff", stroke=None, sw=1.1, rx=0):
        s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
        r = f' rx="{rx}"' if rx else ""
        self.p.append(
            f'<rect x="{x:.1f}" y="{y:.1f}" width="{w:.1f}" height="{h:.1f}"{r} fill="{fill}"{s}/>'
        )

    def line(self, x1, y1, x2, y2, color=LINE, sw=1.2):
        self.p.append(
            f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="{color}" stroke-width="{sw}"/>'
        )

    def text(self, x, y, s, size=12.5, fill=TEXT, weight="normal", anchor="middle"):
        w = f' font-weight="{weight}"' if weight != "normal" else ""
        self.p.append(
            f'<text x="{x:.1f}" y="{y:.1f}" text-anchor="{anchor}" font-size="{size}"{w} fill="{fill}">{esc(s)}</text>'
        )

    def vtext(self, cx, cy, s, size=13, lh=15.5, fill=TEXT, weight="normal"):
        """竖排文字，整体在 cy 处垂直居中"""
        start = cy - (len(s) - 1) * lh / 2.0
        for i, ch in enumerate(s):
            self.text(cx, start + i * lh + size * 0.36, ch, size=size, fill=fill, weight=weight)

    def head(self):
        return (
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {self.w} {self.h}" '
            f'width="{self.w}" height="{self.h}" font-family="{FONT}">\n'
            f'  <rect x="0" y="0" width="{self.w}" height="{self.h}" fill="#ffffff"/>\n'
        )

    def save(self, path):
        with open(path, "w", encoding="utf-8") as f:
            f.write(self.head())
            f.write("  " + "\n  ".join(self.p) + "\n")
            f.write("</svg>\n")
        print(f"OK  {os.path.basename(path)}  ({self.w}x{self.h})")


# ---------------------------------------------------------------- 总图（前三层）
def build_overall():
    pitch, box_w, box_h, gap = 44.0, 36.0, 142.0, 8.0
    col_gap, margin = 74.0, 40.0

    cols, widths = [], []
    for r in ROLES:
        n = len(r["modules"])
        cols.append(n)
        widths.append(n * box_w + (n - 1) * gap)

    W = margin * 2 + sum(widths) + col_gap * (len(ROLES) - 1)

    root_y, root_h, root_w = 30.0, 46.0, 360.0
    bus1_y, role_y, role_h = 118.0, 132.0, 46.0
    bus2_y, mod_y = 202.0, 216.0
    H = mod_y + box_h + 26

    s = Svg(W, H)
    s.rect(W / 2 - root_w / 2, root_y, root_w, root_h, fill=ROOT_BG, rx=6)
    s.text(W / 2, root_y + 29, ROOT_NAME, size=15, fill="#ffffff", weight="bold")

    col_x, role_cx = [], []
    x = margin
    for i, w in enumerate(widths):
        col_x.append(x)
        role_cx.append(x + w / 2)
        x += w + col_gap

    # root -> bus1 -> roles
    s.line(W / 2, root_y + root_h, W / 2, bus1_y)
    s.line(min(role_cx), bus1_y, max(role_cx), bus1_y)
    for cx in role_cx:
        s.line(cx, bus1_y, cx, role_y)

    for i, r in enumerate(ROLES):
        w = widths[i]
        s.rect(col_x[i], role_y, w, role_h, fill=r["color"], rx=6)
        s.text(role_cx[i], role_y + 29, r["name"], size=14.5, fill="#ffffff", weight="bold")

        centers = [col_x[i] + j * pitch + box_w / 2 for j in range(cols[i])]
        s.line(role_cx[i], role_y + role_h, role_cx[i], bus2_y)
        s.line(min(centers), bus2_y, max(centers), bus2_y)
        for cx in centers:
            s.line(cx, bus2_y, cx, mod_y)

        for j, (name, _) in enumerate(r["modules"]):
            bx = col_x[i] + j * pitch
            s.rect(bx, mod_y, box_w, box_h, fill=r["light"], stroke=r["color"])
            s.vtext(bx + box_w / 2, mod_y + box_h / 2, name, size=12.5)

    s.save(os.path.join(OUT_DIR, "fig_4_1_function_tree.svg"))


# ------------------------------------------------------- 分角色图（四层全展开）
def build_role(role):
    margin, col_gap = 40.0, 18.0
    mod_w, mod_h = 36.0, 100.0          # L3 竖排窄框
    l4_w, l4_h, l4_gap = 34.0, 92.0, 6.0  # L4 竖排窄框（与 L3 同风格）

    modules = role["modules"]
    n = len(modules)
    row_w = [len(m[1]) * l4_w + (len(m[1]) - 1) * l4_gap for m in modules]
    col_w = [max(mod_w, w) for w in row_w]

    # 逐列累加定位，父模块中心 = 其子功能行中心
    col_x, cx = [], []
    x = margin
    for i in range(n):
        col_x.append(x)
        cx.append(x + col_w[i] / 2)
        x += col_w[i] + col_gap
    W = x - col_gap + margin
    mid = (cx[0] + cx[-1]) / 2

    root_y, root_h, root_w = 26.0, 44.0, 320.0
    role_y, role_h, role_w = 100.0, 44.0, 200.0
    bus2_y, mod_y = 158.0, 172.0
    bus_l4_y, l4_y0 = mod_y + mod_h + 20, mod_y + mod_h + 34
    H = l4_y0 + l4_h + 26

    s = Svg(W, H)
    s.rect(mid - root_w / 2, root_y, root_w, root_h, fill=ROOT_BG, rx=6)
    s.text(mid, root_y + 28, ROOT_NAME, size=14, fill="#ffffff", weight="bold")

    s.line(mid, root_y + root_h, mid, role_y)
    s.rect(mid - role_w / 2, role_y, role_w, role_h, fill=role["color"], rx=6)
    s.text(mid, role_y + 28, role["name"], size=14.5, fill="#ffffff", weight="bold")

    # 角色 -> 各大功能
    s.line(mid, role_y + role_h, mid, bus2_y)
    s.line(cx[0], bus2_y, cx[-1], bus2_y)
    for x0 in cx:
        s.line(x0, bus2_y, x0, mod_y)

    for i, (name, subs) in enumerate(modules):
        # L3 大功能
        s.rect(cx[i] - mod_w / 2, mod_y, mod_w, mod_h, fill=role["light"], stroke=role["color"])
        s.vtext(cx[i], mod_y + mod_h / 2, name, size=12.5)

        # L3 -> L4 子功能行
        k = len(subs)
        sub_cx = [cx[i] - row_w[i] / 2 + l4_w / 2 + j * (l4_w + l4_gap) for j in range(k)]
        s.line(cx[i], mod_y + mod_h, cx[i], bus_l4_y)
        s.line(sub_cx[0], bus_l4_y, sub_cx[-1], bus_l4_y)
        for x0 in sub_cx:
            s.line(x0, bus_l4_y, x0, l4_y0)

        for j, sub in enumerate(subs):
            s.rect(sub_cx[j] - l4_w / 2, l4_y0, l4_w, l4_h, fill="#ffffff", stroke=role["color"], sw=1.0)
            s.vtext(sub_cx[j], l4_y0 + l4_h / 2, sub, size=12, lh=15)

    s.save(os.path.join(OUT_DIR, f"fig_4_1_function_tree_{role['key']}.svg"))


if __name__ == "__main__":
    os.makedirs(OUT_DIR, exist_ok=True)
    build_overall()
    for r in ROLES:
        build_role(r)
    print("DONE ->", OUT_DIR)
