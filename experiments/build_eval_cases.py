# -*- coding: utf-8 -*-
"""生成 30 组失物招领语义匹配评测集。

每组包含 1 条自然语言失物描述、5 个候选拾物（1 正 4 负）。
正样本为同一件物品的改写描述，负样本优先从同类别中抽取。
"""
import json
import random
from pathlib import Path

ITEMS = [
    {
        "key": "umbrella_black",
        "title": "黑色雨伞",
        "category": "其他",
        "query": "昨天在图书馆三楼丢了一把黑色长柄雨伞，伞柄上有一道裂痕",
        "description": "伞柄有一道裂痕，伞面纯黑，长柄",
        "location": "图书馆三楼自习区",
        "time": "2026-11-30 18:30",
    },
    {
        "key": "campus_card",
        "title": "校园一卡通",
        "category": "证件",
        "query": "在第一食堂丢了一张校园卡，学号是2021开头的，姓名张*",
        "description": "姓名张*，学号2021开头，卡面有轻微磨损",
        "location": "第一食堂二楼",
        "time": "2026-11-29 12:20",
    },
    {
        "key": "airpods_white",
        "title": "白色AirPods",
        "category": "电子产品",
        "query": "昨天在体育馆羽毛球场丢了一副白色AirPods，右耳有划痕，盒子上贴了卡通贴纸",
        "description": "右耳有轻微划痕，充电盒贴了卡通贴纸",
        "location": "体育馆羽毛球场",
        "time": "2026-11-28 19:10",
    },
    {
        "key": "math_book",
        "title": "高等数学教材",
        "category": "书籍",
        "query": "高数课本落在教学楼A302了，是同济第七版，里面写满笔记",
        "description": "同济第七版，封面写有计科2101刘，内页有笔记",
        "location": "教学楼A302",
        "time": "2026-11-27 16:00",
    },
    {
        "key": "dorm_keys",
        "title": "一串宿舍钥匙",
        "category": "钥匙",
        "query": "在第二食堂门口丢了一串宿舍钥匙，三把钥匙，挂着蓝色小熊",
        "description": "三把钥匙，挂蓝色小熊挂件",
        "location": "第二食堂门口",
        "time": "2026-11-26 21:30",
    },
    {
        "key": "red_cup",
        "title": "红色耐克水杯",
        "category": "其他",
        "query": "操场东侧看台落了一个红色耐克水杯，750毫升",
        "description": "杯身有Nike字样，750ml，红色",
        "location": "操场东侧看台",
        "time": "2026-11-25 17:40",
    },
    {
        "key": "black_backpack",
        "title": "黑色双肩包",
        "category": "其他",
        "query": "图书馆一楼大厅丢了一个黑色双肩包，里面有联想笔记本和充电器",
        "description": "内有笔记本和充电器，黑色",
        "location": "图书馆一楼大厅",
        "time": "2026-11-29 09:15",
    },
    {
        "key": "student_id",
        "title": "学生证",
        "category": "证件",
        "query": "教学楼B201丢了一本学生证，姓名李*，2022级",
        "description": "姓名李*，2022级，蓝色封皮",
        "location": "教学楼B201",
        "time": "2026-11-25 14:00",
    },
    {
        "key": "bluetooth_speaker",
        "title": "蓝牙音箱",
        "category": "电子产品",
        "query": "操场主席台丢了一个JBL灰色蓝牙音箱，小方块",
        "description": "JBL灰色小方块，带挂绳",
        "location": "操场主席台",
        "time": "2026-11-27 20:10",
    },
    {
        "key": "glasses_black",
        "title": "黑框眼镜",
        "category": "其他",
        "query": "图书馆二楼丢了一副黑框近视眼镜，度数400",
        "description": "黑框，近视400度，镜腿有磨损",
        "location": "图书馆二楼",
        "time": "2026-11-28 10:30",
    },
    {
        "key": "brown_wallet",
        "title": "棕色钱包",
        "category": "其他",
        "query": "第一食堂丢了一个棕色皮质钱包，里面有少量现金和银行卡",
        "description": "棕色皮质，内有少量现金和银行卡",
        "location": "第一食堂",
        "time": "2026-11-26 12:00",
    },
    {
        "key": "mi_band",
        "title": "小米手环8",
        "category": "电子产品",
        "query": "体育馆更衣室丢了一个黑色小米手环8",
        "description": "黑色表带，小米手环8，屏幕有划痕",
        "location": "体育馆更衣室",
        "time": "2026-11-24 18:00",
    },
    {
        "key": "power_bank",
        "title": "白色充电宝",
        "category": "电子产品",
        "query": "教学楼A101丢了一个白色罗马仕充电宝，20000毫安",
        "description": "罗马仕品牌，20000mAh，白色",
        "location": "教学楼A101",
        "time": "2026-11-30 08:50",
    },
    {
        "key": "blue_raincoat",
        "title": "蓝色雨衣",
        "category": "其他",
        "query": "南门快递站丢了一件蓝色雨衣，带帽子",
        "description": "蓝色，带帽子，均码",
        "location": "南门快递站",
        "time": "2026-11-29 17:20",
    },
    {
        "key": "gray_scarf",
        "title": "灰色围巾",
        "category": "其他",
        "query": "图书馆四楼丢了一条灰色羊毛围巾",
        "description": "灰色羊毛围巾，长款",
        "location": "图书馆四楼",
        "time": "2026-11-28 15:40",
    },
    {
        "key": "black_cap",
        "title": "黑色棒球帽",
        "category": "其他",
        "query": "操场丢了一顶黑色棒球帽，前面有白色logo",
        "description": "黑色，正面白色logo，可调节",
        "location": "操场",
        "time": "2026-11-27 18:10",
    },
    {
        "key": "laptop_silver",
        "title": "银色笔记本电脑",
        "category": "电子产品",
        "query": "教学楼B305丢了一台银色联想小新笔记本电脑",
        "description": "联想小新，银色，14英寸",
        "location": "教学楼B305",
        "time": "2026-11-26 20:00",
    },
    {
        "key": "cet4_book",
        "title": "英语四级词汇书",
        "category": "书籍",
        "query": "图书馆二楼丢了一本红色封面的英语四级词汇书",
        "description": "红色封面，书角有折痕",
        "location": "图书馆二楼",
        "time": "2026-11-25 11:20",
    },
    {
        "key": "basketball",
        "title": "篮球",
        "category": "运动器材",
        "query": "体育馆篮球场丢了一个斯伯丁篮球",
        "description": "斯伯丁，7号球，表面有磨损",
        "location": "体育馆篮球场",
        "time": "2026-11-24 16:30",
    },
    {
        "key": "badminton_racket",
        "title": "羽毛球拍",
        "category": "运动器材",
        "query": "体育馆丢了一把尤尼克斯羽毛球拍",
        "description": "尤尼克斯，黑色拍框，带拍套",
        "location": "体育馆",
        "time": "2026-11-23 19:00",
    },
    {
        "key": "phone_case",
        "title": "粉色手机壳",
        "category": "电子产品",
        "query": "第一食堂丢了一个粉色手机壳，带挂绳",
        "description": "粉色，带挂绳，适配6.1英寸手机",
        "location": "第一食堂",
        "time": "2026-11-30 12:10",
    },
    {
        "key": "canvas_shoes",
        "title": "白色帆布鞋",
        "category": "其他",
        "query": "操场丢了一双白色帆布鞋，38码",
        "description": "白色，38码，鞋边有污渍",
        "location": "操场",
        "time": "2026-11-29 16:00",
    },
    {
        "key": "black_belt",
        "title": "黑色皮带",
        "category": "其他",
        "query": "宿舍楼下丢了一条黑色皮带，金属扣",
        "description": "黑色，金属扣，长度110cm",
        "location": "宿舍楼下",
        "time": "2026-11-28 08:30",
    },
    {
        "key": "blue_folder",
        "title": "蓝色文件夹",
        "category": "书籍",
        "query": "教学楼A203丢了一个蓝色文件夹，里面有实验报告",
        "description": "蓝色，内含实验报告和几张表格",
        "location": "教学楼A203",
        "time": "2026-11-27 14:20",
    },
    {
        "key": "thermos_silver",
        "title": "银色保温杯",
        "category": "其他",
        "query": "图书馆三楼丢了一个银色保温杯，500毫升",
        "description": "银色，500ml，杯盖有磕碰",
        "location": "图书馆三楼",
        "time": "2026-11-26 09:40",
    },
    {
        "key": "key_ring",
        "title": "钥匙串",
        "category": "钥匙",
        "query": "南门丢了一串钥匙，两把钥匙，红色挂件",
        "description": "两把钥匙，红色挂件",
        "location": "南门",
        "time": "2026-11-25 18:50",
    },
    {
        "key": "wireless_mouse",
        "title": "无线鼠标",
        "category": "电子产品",
        "query": "机房B102丢了一个黑色罗技无线鼠标",
        "description": "罗技，黑色，USB接收器",
        "location": "机房B102",
        "time": "2026-11-24 15:10",
    },
    {
        "key": "id_card",
        "title": "身份证",
        "category": "证件",
        "query": "第一食堂丢了一张身份证，姓名王*",
        "description": "姓名王*，住址某省某市",
        "location": "第一食堂",
        "time": "2026-11-23 12:30",
    },
    {
        "key": "clear_umbrella",
        "title": "透明长柄雨伞",
        "category": "其他",
        "query": "教学楼A栋丢了一把透明长柄雨伞",
        "description": "透明伞面，长柄，伞骨完好",
        "location": "教学楼A栋",
        "time": "2026-11-22 17:00",
    },
    {
        "key": "sports_jacket",
        "title": "黑色运动外套",
        "category": "其他",
        "query": "体育馆看台丢了一件黑色耐克运动外套，L码",
        "description": "黑色，耐克，L码，拉链完好",
        "location": "体育馆看台",
        "time": "2026-11-21 20:30",
    },
]


# 拾物侧使用更自然的改写描述，避免正样本与失物描述完全同词，
# 让关键词/规则基线不能只靠字面重合就拿满分。
FOUND_TEXT = {
    "umbrella_black": ("深色折叠伞", "伞面深色，手柄连接处有裂痕，图书馆自习区捡到"),
    "campus_card": ("学生卡", "卡面姓名张*，学号2021开头，第一食堂二楼"),
    "airpods_white": ("无线耳机", "白色入耳式耳机，右耳有轻微划痕，充电盒贴了卡通贴纸，体育馆羽毛球场"),
    "math_book": ("数学教材", "同济第七版，封面写有计科2101刘，内页有笔记，教学楼A302"),
    "dorm_keys": ("钥匙串", "三把钥匙，挂蓝色小熊挂件，第二食堂门口"),
    "red_cup": ("运动水壶", "红色杯身，有Nike标志，750ml，操场东侧看台"),
    "black_backpack": ("背包", "黑色，内有联想笔记本和充电器，图书馆一楼大厅"),
    "student_id": ("学生身份证明", "姓名李*，2022级，蓝色封皮，教学楼B201"),
    "bluetooth_speaker": ("便携音箱", "灰色JBL小方块，带挂绳，操场主席台"),
    "glasses_black": ("近视眼镜", "黑色镜框，400度，镜腿有磨损，图书馆二楼"),
    "brown_wallet": ("皮夹", "棕色皮质，内有少量现金和银行卡，第一食堂"),
    "mi_band": ("智能腕带", "黑色表带，小米手环8，屏幕有划痕，体育馆更衣室"),
    "power_bank": ("移动电源", "罗马仕品牌，20000mAh，白色，教学楼A101"),
    "blue_raincoat": ("雨披", "蓝色，带帽子，均码，南门快递站"),
    "gray_scarf": ("脖套", "灰色羊毛材质，长款，图书馆四楼"),
    "black_cap": ("鸭舌帽", "黑色，正面白色logo，可调节，操场"),
    "laptop_silver": ("手提电脑", "联想小新，银色，14英寸，教学楼B305"),
    "cet4_book": ("CET-4单词书", "红色封面，书角有折痕，图书馆二楼"),
    "basketball": ("篮球", "斯伯丁，7号球，表面有磨损，体育馆篮球场"),
    "badminton_racket": ("球拍", "尤尼克斯，黑色拍框，带拍套，体育馆"),
    "phone_case": ("保护壳", "粉色，带挂绳，适配6.1英寸手机，第一食堂"),
    "canvas_shoes": ("休闲鞋", "白色，38码，鞋边有污渍，操场"),
    "black_belt": ("腰带", "黑色，金属扣，长度110cm，宿舍楼下"),
    "blue_folder": ("资料夹", "蓝色，内含实验报告和几张表格，教学楼A203"),
    "thermos_silver": ("水杯", "银色，500ml，杯盖有磕碰，图书馆三楼"),
    "key_ring": ("钥匙", "两把钥匙，红色挂件，南门"),
    "wireless_mouse": ("鼠标", "罗技，黑色，USB接收器，机房B102"),
    "id_card": ("身份证明", "姓名王*，住址某省某市，第一食堂"),
    "clear_umbrella": ("透明伞", "透明伞面，长柄，伞骨完好，教学楼A栋"),
    "sports_jacket": ("夹克", "黑色，耐克，L码，拉链完好，体育馆看台"),
}


STOP_CHARS = set("我的了在是有个一把只和与丢找不到昨天今帮忙请问想大概好像这里")


def meaningful_chars(text):
    return {ch for ch in (text or "") if "\u4e00" <= ch <= "\u9fff" and ch not in STOP_CHARS}


def lexical_overlap(query, text):
    q = meaningful_chars(query)
    if not q:
        return 0.0
    return len(q & meaningful_chars(text)) / len(q)


def build_cases():
    rng = random.Random(20261201)
    by_key = {item["key"]: item for item in ITEMS}

    def candidate_text(key):
        c = by_key[key]
        ft, fd = FOUND_TEXT[key]
        return f"{ft} {fd} {c['location']}"

    cases = []
    for idx, item in enumerate(ITEMS, start=1):
        # 取与失物描述字面重合度最高的 4 个其他物品作为难负样本，
        # 这样关键词基线不能只靠常见字重合轻松取胜。
        negative_pool = [x["key"] for x in ITEMS if x["key"] != item["key"]]
        negative_pool.sort(
            key=lambda k: lexical_overlap(item["query"], candidate_text(k)),
            reverse=True,
        )
        negatives = negative_pool[:4]
        keys = [item["key"]] + negatives
        rng.shuffle(keys)
        candidates = []
        for cid, key in enumerate(keys, start=1):
            c = by_key[key]
            found_title, found_desc = FOUND_TEXT[key]
            candidates.append({
                "id": cid,
                "title": found_title,
                "category": c["category"],
                "description": found_desc,
                "location": c["location"],
                "time": c["time"],
                "text": f"{found_title}，{found_desc}，{c['location']}",
                "label": 1 if key == item["key"] else 0,
            })
        cases.append({
            "id": idx,
            "query": item["query"],
            "positive_title": item["title"],
            "candidates": candidates,
        })
    return cases


if __name__ == "__main__":
    out = Path(__file__).with_name("ai_eval_cases.json")
    cases = build_cases()
    out.write_text(json.dumps(cases, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"WROTE {out} cases={len(cases)} candidates={sum(len(c['candidates']) for c in cases)}")
